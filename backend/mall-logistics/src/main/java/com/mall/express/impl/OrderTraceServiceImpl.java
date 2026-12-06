package com.mall.express.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.ExpressCompany;
import com.mall.common.enums.TraceState;
import com.mall.dto.order.OrderShipment;
import com.mall.dto.order.OrderTraceListVO;
import com.mall.dto.order.OrderTraceVO;
import com.mall.entity.order.OrderTrace;
import com.mall.express.ExpressProvider;
import com.mall.express.ExpressProperties;
import com.mall.express.ExpressQuota;
import com.mall.express.ExpressQueryResult;
import com.mall.express.ExpressTraceNode;
import com.mall.express.OrderTraceService;
import com.mall.mapper.order.OrderTraceMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 轨迹按需回源：详情页每次打开先看缓存，命中就不打第三方。
 * 缓存判定用「拉取时间」而不是「节点时间」——节点可能几天没更新，不代表刚查过。
 * 本类只碰 order_traces 一张表，订单信息全部来自入参 {@link OrderShipment}。
 */
@Service
@RequiredArgsConstructor
public class OrderTraceServiceImpl implements OrderTraceService {

    private static final Logger log = LoggerFactory.getLogger(OrderTraceServiceImpl.class);
    /** 单订单最多保留的节点数，防止第三方返回超长历史把页面撑爆 */
    private static final int MAX_NODES = 40;

    private final OrderTraceMapper orderTraceMapper;
    private final ExpressProvider expressProvider;
    private final ExpressQuota expressQuota;
    private final ExpressProperties expressProperties;

    /**
     * 查过但没查到节点的订单（例如免费版不支持的快递）不会落库，光看 order_traces 无法判断"刚查过"，
     * 否则用户每次刷新详情都会打一次第三方、把每天 500 次额度耗光。
     * shortcut: 进程内记录，重启或多实例会各算各的；额度本身也是进程内计数，量上来一起换 Redis。
     */
    private final Map<Long, LocalDateTime> fetchedAt = new ConcurrentHashMap<>();

    @Override
    public OrderTraceListVO list(OrderShipment shipment) {
        return load(shipment, false);
    }

    @Override
    public OrderTraceListVO cached(OrderShipment shipment) {
        List<OrderTrace> cached = list(shipment.orderId());
        return toVO(cached, true, shipment.shipped() ? null : "订单尚未发货");
    }

    @Override
    public OrderTraceListVO refresh(OrderShipment shipment) {
        if (!shipment.shipped()) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL, "该订单还没有物流单号");
        }
        if (!expressProvider.configured()) {
            throw new BusinessException(ErrorCode.EXPRESS_NOT_CONFIGURED);
        }
        return load(shipment, true);
    }

    private OrderTraceListVO load(OrderShipment shipment, boolean force) {
        List<OrderTrace> cached = list(shipment.orderId());
        if (!shipment.shipped()) {
            return toVO(cached, true, "订单尚未发货");
        }
        if (!force) {
            // 已签收就冻结：继续查既没有新数据，也白花一次配额
            if (signed(cached)) {
                return toVO(cached, true, null);
            }
            if (fresh(cached)) {
                return toVO(cached, true, null);
            }
            if (recentlyQueried(shipment.orderId())) {
                return toVO(cached, true, cached.isEmpty() ? "物流信息更新中，暂无轨迹" : null);
            }
        }
        ExpressCompany company = ExpressCompany.ofName(shipment.company());
        if (company == null) {
            return toVO(cached, false, "该物流公司暂不支持轨迹查询，可复制单号自行查询");
        }
        if (!expressProvider.configured()) {
            return toVO(cached, false, "物流轨迹服务尚未配置，可复制单号自行查询");
        }
        if (!expressQuota.tryAcquire()) {
            return toVO(cached, false, "今日物流查询额度已用完，请明天再试");
        }
        ExpressQueryResult result = expressProvider.query(company.getCode(), shipment.trackingNo());
        markQueried(shipment.orderId());
        save(shipment, result.nodes());
        if (result.nodes().isEmpty()) {
            String message = result.message() != null ? result.message()
                    : (cached.isEmpty() ? "物流信息更新中，暂无轨迹" : null);
            return toVO(cached, true, message);
        }
        return toVO(list(shipment.orderId()), true, null);
    }

    private boolean recentlyQueried(Long orderId) {
        LocalDateTime at = fetchedAt.get(orderId);
        return at != null && at.isAfter(LocalDateTime.now().minusMinutes(expressProperties.getCacheMinutes()));
    }

    private void markQueried(Long orderId) {
        LocalDateTime expireBefore = LocalDateTime.now().minusMinutes(expressProperties.getCacheMinutes());
        // 顺手清掉过期记录，避免长期运行后 map 无界增长
        fetchedAt.entrySet().removeIf(e -> e.getValue().isBefore(expireBefore));
        fetchedAt.put(orderId, LocalDateTime.now());
    }

    private List<OrderTrace> list(Long orderId) {
        return orderTraceMapper.selectList(new LambdaQueryWrapper<OrderTrace>()
                .eq(OrderTrace::getOrderId, orderId)
                .orderByDesc(OrderTrace::getTraceTime)
                .orderByDesc(OrderTrace::getId));
    }

    private boolean signed(List<OrderTrace> traces) {
        return traces.stream().anyMatch(t -> TraceState.SIGNED.getCode().equals(t.getState()));
    }

    private boolean fresh(List<OrderTrace> traces) {
        if (traces.isEmpty()) {
            return false;
        }
        LocalDateTime fetchedAt = traces.get(0).getCreateTime();
        if (fetchedAt == null) {
            fetchedAt = traces.get(0).getTraceTime();
        }
        return fetchedAt != null
                && fetchedAt.isAfter(LocalDateTime.now().minusMinutes(expressProperties.getCacheMinutes()));
    }

    /** 逐条插入：唯一键冲突说明这个节点已经落过库，直接跳过 */
    private void save(OrderShipment shipment, List<ExpressTraceNode> nodes) {
        int inserted = 0;
        for (ExpressTraceNode node : nodes.stream().limit(MAX_NODES).toList()) {
            OrderTrace trace = new OrderTrace();
            trace.setOrderId(shipment.orderId());
            trace.setOrderNo(shipment.orderNo());
            trace.setTrackingNo(shipment.trackingNo());
            trace.setState(node.state());
            trace.setContext(node.context());
            trace.setTraceTime(node.traceTime());
            trace.setDeleted(0);
            try {
                orderTraceMapper.insert(trace);
                inserted++;
            } catch (DuplicateKeyException e) {
                // 同一节点重复拉取，跳过即可
            }
        }
        if (inserted > 0) {
            log.info("订单 {} 新增物流轨迹 {} 条", shipment.orderNo(), inserted);
        }
    }

    private OrderTraceListVO toVO(List<OrderTrace> traces, boolean supported, String message) {
        OrderTraceListVO vo = new OrderTraceListVO();
        vo.setList(traces.stream().map(t -> {
            OrderTraceVO item = new OrderTraceVO();
            item.setState(t.getState());
            item.setStateText(TraceState.descOf(t.getState()));
            item.setContext(t.getContext());
            item.setTraceTime(t.getTraceTime());
            return item;
        }).toList());
        vo.setSupported(supported);
        vo.setMessage(message);
        return vo;
    }
}