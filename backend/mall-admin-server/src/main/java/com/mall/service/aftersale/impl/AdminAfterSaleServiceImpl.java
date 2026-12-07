package com.mall.service.aftersale.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.AfterSaleStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.common.PageResult;
import com.mall.dto.order.AdminAfterSaleVO;
import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.mapper.order.AfterSaleMapper;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.service.aftersale.AdminAfterSaleService;
import com.mall.service.refund.RefundSettlementService;
import com.mall.support.ExcelColumn;
import com.mall.support.ExcelExporter;
import com.mall.wechat.WxPayClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminAfterSaleServiceImpl implements AdminAfterSaleService {


    private final AfterSaleMapper afterSaleMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final GoodsMapper goodsMapper;
    private final RefundSettlementService refundSettlementService;
    private final WxPayClient wxPayClient;


    public PageResult<AdminAfterSaleVO> page(int page, int size, String status, String keyword) {
        Page<AfterSale> result = afterSaleMapper.selectPage(new Page<>(page, size), filter(status, keyword));
        List<AdminAfterSaleVO> list = result.getRecords().stream().map(this::toVOWithOrder).toList();
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), list);
    }

    /** 导出与列表同一套筛选，取前 ExcelExporter.MAX_ROWS 条，订单与订单行按 id 批量取，避免逐行查库 */
    public byte[] exportExcel(String status, String keyword) {
        List<AfterSale> records = afterSaleMapper.selectPage(new Page<>(1, ExcelExporter.MAX_ROWS),
                filter(status, keyword)).getRecords();
        Map<Long, Order> orders = loadOrders(records);
        Map<Long, OrderItem> items = loadItems(records);

        List<ExcelColumn<AfterSale>> columns = List.of(
                ExcelColumn.of("售后单号", AfterSale::getAfterSaleNo),
                ExcelColumn.of("订单号", afterSale -> valueOf(orderOf(afterSale, orders), Order::getOrderNo)),
                ExcelColumn.of("类型", afterSale -> typeText(afterSale.getType())),
                ExcelColumn.of("状态", afterSale -> statusText(afterSale.getStatus())),
                ExcelColumn.of("收货人", afterSale -> valueOf(orderOf(afterSale, orders), Order::getReceiverName)),
                ExcelColumn.of("收货电话", afterSale -> valueOf(orderOf(afterSale, orders), Order::getReceiverPhone)),
                ExcelColumn.of("商品", afterSale -> valueOf(itemOf(afterSale, items), OrderItem::getGoodsName)),
                ExcelColumn.of("规格", afterSale -> valueOf(itemOf(afterSale, items), OrderItem::getSkuSpec)),
                ExcelColumn.of("数量", afterSale -> valueOf(itemOf(afterSale, items), OrderItem::getQuantity)),
                ExcelColumn.of("退款金额(元)", afterSale -> yuan(afterSale.getAmount())),
                ExcelColumn.of("原因", AfterSale::getReason),
                ExcelColumn.of("换货物流公司", AfterSale::getExchangeCompany),
                ExcelColumn.of("换货物流单号", AfterSale::getExchangeTrackingNo),
                ExcelColumn.of("换货发货时间", AfterSale::getExchangeShipTime),
                ExcelColumn.of("申请时间", AfterSale::getCreateTime),
                ExcelColumn.of("审核时间", AfterSale::getAuditTime),
                ExcelColumn.of("收货时间", AfterSale::getReturnTime),
                ExcelColumn.of("退款时间", AfterSale::getRefundTime),
                ExcelColumn.of("备注", AfterSale::getAuditRemark));
        return ExcelExporter.export("售后", columns, records);
    }

    private static Order orderOf(AfterSale afterSale, Map<Long, Order> orders) {
        return afterSale.getOrderId() == null ? null : orders.get(afterSale.getOrderId());
    }

    private static OrderItem itemOf(AfterSale afterSale, Map<Long, OrderItem> items) {
        return afterSale.getOrderItemId() == null ? null : items.get(afterSale.getOrderItemId());
    }

    /** 关联的订单/订单行缺失时该格留空，不抛异常 */
    private static <S, V> V valueOf(S source, Function<S, V> getter) {
        return source == null ? null : getter.apply(source);
    }

    private Map<Long, Order> loadOrders(List<AfterSale> records) {
        List<Long> orderIds = records.stream().map(AfterSale::getOrderId)
                .filter(Objects::nonNull).distinct().toList();
        return orderIds.isEmpty() ? Map.of()
                : orderMapper.selectBatchIds(orderIds).stream()
                        .collect(Collectors.toMap(Order::getId, Function.identity()));
    }

    private Map<Long, OrderItem> loadItems(List<AfterSale> records) {
        List<Long> itemIds = records.stream().map(AfterSale::getOrderItemId)
                .filter(Objects::nonNull).distinct().toList();
        return itemIds.isEmpty() ? Map.of()
                : orderItemMapper.selectBatchIds(itemIds).stream()
                        .collect(Collectors.toMap(OrderItem::getId, Function.identity()));
    }

    private LambdaQueryWrapper<AfterSale> filter(String status, String keyword) {
        LambdaQueryWrapper<AfterSale> wrapper = new LambdaQueryWrapper<AfterSale>()
                .eq(status != null && !status.isBlank(), AfterSale::getStatus, status)
                .orderByDesc(AfterSale::getId);
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            List<Long> orderIds = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                            .like(Order::getOrderNo, trimmed))
                    .stream().map(Order::getId).toList();
            wrapper.and(w -> {
                w.like(AfterSale::getAfterSaleNo, trimmed);
                if (!orderIds.isEmpty()) {
                    w.or().in(AfterSale::getOrderId, orderIds);
                }
            });
        }
        return wrapper;
    }

    private static String typeText(String type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case "refund_only" -> "仅退款";
            case "return_refund" -> "退货退款";
            case "exchange" -> "换货";
            default -> type;
        };
    }

    private static String statusText(String code) {
        for (AfterSaleStatus status : AfterSaleStatus.values()) {
            if (status.getCode().equals(code)) {
                return status.getDesc();
            }
        }
        return code;
    }

    private static BigDecimal yuan(Integer fen) {
        return BigDecimal.valueOf(fen == null ? 0 : fen).movePointLeft(2);
    }

    public AdminAfterSaleVO detail(Long id) {
        return toVOWithOrder(require(id));
    }

    @Transactional
    public void approve(Long id, String remark) {
        AfterSale afterSale = require(id, AfterSaleStatus.PENDING.getCode());
        afterSale.setStatus(AfterSaleStatus.APPROVED.getCode());
        afterSale.setAuditRemark(remark);
        afterSale.setAuditTime(LocalDateTime.now());
        afterSaleMapper.updateById(afterSale);
    }

    @Transactional
    public void reject(Long id, String remark) {
        AfterSale afterSale = require(id, AfterSaleStatus.PENDING.getCode());
        afterSale.setStatus(AfterSaleStatus.REJECTED.getCode());
        afterSale.setAuditRemark(remark);
        afterSale.setAuditTime(LocalDateTime.now());
        afterSaleMapper.updateById(afterSale);
    }

    /** 确认收到退货：退货退款与换货都走这里，库存只在这里回一次 */
    @Transactional
    public void receive(Long id, String remark) {
        AfterSale afterSale = require(id, AfterSaleStatus.APPROVED.getCode());
        if (!"return_refund".equals(afterSale.getType()) && !"exchange".equals(afterSale.getType())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "仅退款无需确认收货");
        }
        afterSale.setStatus(AfterSaleStatus.RETURNED.getCode());
        afterSale.setReturnTime(LocalDateTime.now());
        if (remark != null && !remark.isBlank()) {
            afterSale.setAuditRemark(remark.trim());
        }
        afterSaleMapper.updateById(afterSale);

        // 先按 id 合并数量再各发一条 UPDATE：逐行发会变成 2N 条 SQL，整单退货行数一多就是几十次往返
        List<OrderItem> items = refundItems(afterSale);
        Map<Long, Integer> skuQty = new LinkedHashMap<>();
        Map<Long, Integer> goodsQty = new LinkedHashMap<>();
        for (OrderItem item : items) {
            if (item.getSkuId() != null) {
                skuQty.merge(item.getSkuId(), item.getQuantity(), Integer::sum);
            }
            goodsQty.merge(item.getGoodsId(), -item.getQuantity(), Integer::sum);
        }
        if (!skuQty.isEmpty()) {
            goodsSkuMapper.restoreStockBatch(skuQty);
        }
        goodsMapper.adjustSalesBatch(goodsQty);
    }

    /** 换货发出：原商品已收到（库存已回补），按同规格补发，再扣一次库存并记物流 */
    @Transactional
    public void exchangeShip(Long id, String company, String trackingNo, String remark) {
        AfterSale afterSale = require(id, AfterSaleStatus.RETURNED.getCode());
        if (!"exchange".equals(afterSale.getType())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "仅换货单可以发货换货");
        }
        // 扣库存必须逐个判：返回 0 才知道是哪件不够、报给运营；销量只是累计，合并成一条
        List<OrderItem> items = refundItems(afterSale);
        Map<Long, Integer> goodsQty = new LinkedHashMap<>();
        for (OrderItem item : items) {
            if (item.getSkuId() != null
                    && goodsSkuMapper.deductStock(item.getSkuId(), item.getQuantity()) == 0) {
                throw new BusinessException(ErrorCode.GOODS_STOCK_NOT_ENOUGH, item.getGoodsName() + " 库存不足，无法换货");
            }
            goodsQty.merge(item.getGoodsId(), item.getQuantity(), Integer::sum);
        }
        goodsMapper.adjustSalesBatch(goodsQty);
        afterSale.setStatus(AfterSaleStatus.EXCHANGED.getCode());
        afterSale.setExchangeCompany(company);
        afterSale.setExchangeTrackingNo(trackingNo);
        afterSale.setExchangeShipTime(LocalDateTime.now());
        if (remark != null && !remark.isBlank()) {
            afterSale.setAuditRemark(remark.trim());
        }
        afterSaleMapper.updateById(afterSale);
    }

    /**
     * 退款：默认走微信原路退回，微信受理成功即结算；受理中置 refunding 等回调。
     * offline=true 表示线下已把钱退给买家，只登记结果（未配置微信支付时运营仍能走这条路）。
     * 调微信之前先用条件 UPDATE 把状态抢成 refunding：并发双击只有一个请求能到微信，另一个直接报错。
     * actualAmount 可改小（扣磨损、不退运费），差额记成运营减免，此时 remark 必填以便审计。
     */
    @Transactional
    public void refund(Long id, String remark, boolean offline, Integer actualAmount) {
        AfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_FOUND);
        }
        boolean refundOnlyReady = "refund_only".equals(afterSale.getType()) && AfterSaleStatus.APPROVED.getCode().equals(afterSale.getStatus());
        boolean returnReady = "return_refund".equals(afterSale.getType()) && AfterSaleStatus.RETURNED.getCode().equals(afterSale.getStatus());
        if (!refundOnlyReady && !returnReady) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "当前状态不能退款");
        }
        Order order = orderMapper.selectById(afterSale.getOrderId());
        if (order == null) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        int payable = refundSettlementService.refundableAmount(afterSale, order);
        if (payable <= 0) {
            throw new BusinessException(ErrorCode.REFUND_AMOUNT_ILLEGAL, "该订单已无剩余可退金额");
        }
        int actual = actualAmount == null ? payable : actualAmount;
        if (actual <= 0 || actual > payable) {
            throw new BusinessException(ErrorCode.REFUND_AMOUNT_ILLEGAL,
                    "实退金额需在 1 分到 " + payable + " 分之间（本次应退 " + yuan(payable) + " 元）");
        }
        boolean reduced = actual < payable;
        if (reduced && (remark == null || remark.isBlank())) {
            throw new BusinessException(ErrorCode.REFUND_AMOUNT_ILLEGAL, "改小退款金额必须填写原因");
        }
        String note = remark == null || remark.isBlank() ? (offline ? "线下退款登记" : "微信原路退回") : remark.trim();

        if (offline) {
            // 改小时先把实退金额落库，结算按它入账；已结算的单写不进去
            if (reduced && afterSaleMapper.saveActualAmount(id, actual) == 0) {
                throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "售后单状态已变化，请刷新后重试");
            }
            refundSettlementService.complete(id, note);
            return;
        }
        if (order.getTransactionId() == null && order.getPayChannel() == null) {
            throw new BusinessException(ErrorCode.REFUND_FAILED, "该订单没有微信支付流水，请走「线下登记」");
        }
        // 微信退款有效期一年，超期的单在微信侧一定失败，本地先拦住给出可操作的提示
        if (order.getPayTime() != null && order.getPayTime().isBefore(LocalDateTime.now().minusDays(360))) {
            throw new BusinessException(ErrorCode.REFUND_FAILED, "该订单支付已超过一年，微信不再受理原路退回，请走「线下登记」");
        }

        // 同一售后单只用一个退款单号，重试时微信按 out_refund_no 幂等
        String refundNo = afterSale.getRefundNo() != null && !afterSale.getRefundNo().isBlank()
                ? afterSale.getRefundNo() : "RF" + afterSale.getAfterSaleNo();
        if (afterSaleMapper.markRefunding(id, refundNo, note, actual) == 0) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "售后单状态已变化，请刷新后重试");
        }
        afterSale.setRefundNo(refundNo);
        afterSale.setActualAmount(actual);
        afterSale.setStatus(AfterSaleStatus.REFUNDING.getCode());
        afterSale.setAuditRemark(note);

        WxPayClient.RefundResult result = wxPayClient.refund(order.getOrderNo(), refundNo,
                "售后 " + afterSale.getAfterSaleNo(), actual,
                order.getPayAmount() == null ? 0 : order.getPayAmount());
        if (result.refundId() != null) {
            afterSaleMapper.saveRefundId(id, result.refundId());
            afterSale.setRefundId(result.refundId());
        }
        if (result.success()) {
            refundSettlementService.complete(id, note);
            return;
        }
        if (result.processing()) {
            return;
        }
        // 状态异常时抛错回滚：抢占的 refunding 一并撤销，运营可以直接重试
        throw new BusinessException(ErrorCode.REFUND_FAILED, "微信退款状态异常：" + result.status());
    }

    /**
     * 查询微信退款结果，兜住"回调没到"的单：SUCCESS 当场结算，ABNORMAL / CLOSED 退回可重试状态，
     * PROCESSING 保持退款中；返回刷新后的详情供后台直接回显。
     */
    public AdminAfterSaleVO refreshRefund(Long id) {
        AfterSale afterSale = require(id);
        if (!AfterSaleStatus.REFUNDING.getCode().equals(afterSale.getStatus())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "只有退款中的售后单可以查询退款结果");
        }
        String refundNo = afterSale.getRefundNo();
        if (refundNo == null || refundNo.isBlank()) {
            throw new BusinessException(ErrorCode.REFUND_FAILED, "售后单没有商户退款单号，只能人工核实");
        }
        WxPayClient.RefundResult result = wxPayClient.queryRefund(refundNo);
        if (result.success()) {
            refundSettlementService.completeByRefundNo(refundNo, result.refundId());
        } else if (!result.processing()) {
            refundSettlementService.failByRefundNo(refundNo, "微信退款未成功：" + result.status());
        }
        return detail(id);
    }

    /** 本次售后涉及的订单行：按行售后只取该行，整单售后取全部行 */
    private List<OrderItem> refundItems(AfterSale afterSale) {
        if (afterSale.getOrderItemId() != null) {
            OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
            return item == null ? List.of() : List.of(item);
        }
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, afterSale.getOrderId()));
    }

    private AfterSale require(Long id) {
        AfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_FOUND);
        }
        return afterSale;
    }

    private AfterSale require(Long id, String expectedStatus) {
        AfterSale afterSale = require(id);
        if (!expectedStatus.equals(afterSale.getStatus())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL);
        }
        return afterSale;
    }

    private AdminAfterSaleVO toVOWithOrder(AfterSale afterSale) {
        Order order = orderMapper.selectById(afterSale.getOrderId());
        AdminAfterSaleVO vo = new AdminAfterSaleVO();
        vo.setId(String.valueOf(afterSale.getId()));
        vo.setAfterSaleNo(afterSale.getAfterSaleNo());
        vo.setOrderId(afterSale.getOrderId() == null ? null : String.valueOf(afterSale.getOrderId()));
        vo.setOrderNo(order == null ? null : order.getOrderNo());
        vo.setOrderStatus(order == null ? null : order.getStatus());
        vo.setOrderPayAmount(order == null ? null : order.getPayAmount());
        vo.setOrderRefundedAmount(order == null ? null : order.getRefundedAmount());
        vo.setOrderWaivedAmount(order == null ? null : order.getWaivedAmount());
        if (order != null && !"exchange".equals(afterSale.getType())) {
            vo.setRefundableAmount(refundSettlementService.refundableAmount(afterSale, order));
        }
        if (afterSale.getOrderItemId() != null) {
            OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
            vo.setOrderItemId(String.valueOf(afterSale.getOrderItemId()));
            vo.setItemName(item == null ? null : item.getGoodsName());
            vo.setItemSpec(item == null ? null : item.getSkuSpec());
            vo.setItemQuantity(item == null ? null : item.getQuantity());
        }
        vo.setReceiverName(order == null ? null : order.getReceiverName());
        vo.setReceiverPhone(order == null ? null : order.getReceiverPhone());
        vo.setType(afterSale.getType());
        vo.setReason(afterSale.getReason());
        vo.setDescription(afterSale.getDescription());
        vo.setImages(afterSale.getImages());
        vo.setAmount(afterSale.getAmount());
        vo.setActualAmount(afterSale.getActualAmount());
        vo.setStatus(afterSale.getStatus());
        vo.setExchangeCompany(afterSale.getExchangeCompany());
        vo.setExchangeTrackingNo(afterSale.getExchangeTrackingNo());
        vo.setExchangeShipTime(afterSale.getExchangeShipTime());
        vo.setAuditRemark(afterSale.getAuditRemark());
        vo.setAuditTime(afterSale.getAuditTime());
        vo.setReturnTime(afterSale.getReturnTime());
        vo.setRefundTime(afterSale.getRefundTime());
        vo.setRefundNo(afterSale.getRefundNo());
        vo.setRefundId(afterSale.getRefundId());
        vo.setCreateTime(afterSale.getCreateTime());
        return vo;
    }
}
