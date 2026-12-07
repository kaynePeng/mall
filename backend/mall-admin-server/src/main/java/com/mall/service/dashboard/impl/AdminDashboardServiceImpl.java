package com.mall.service.dashboard.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.dto.dashboard.AdminDashboardVO;
import com.mall.dto.dashboard.AdminDashboardAfterSaleVO;
import com.mall.dto.order.AdminOrderVO;
import com.mall.dto.dashboard.AdminSalesDayVO;
import com.mall.entity.order.AfterSale;
import com.mall.entity.goods.Goods;
import com.mall.entity.order.Order;
import com.mall.entity.user.User;
import com.mall.mapper.order.AfterSaleMapper;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.common.enums.AfterSaleStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.dashboard.AdminDashboardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private static final List<String> PAID_STATUSES = List.of(OrderStatus.PAID.getCode(), OrderStatus.SHIPPED.getCode(), OrderStatus.COMPLETED.getCode());

    private final OrderMapper orderMapper;
    private final AfterSaleMapper afterSaleMapper;
    private final UserMapper userMapper;
    private final GoodsMapper goodsMapper;


    /** 十几条查询必须同快照，否则今日单量会与待发货、最近订单互相对不上 */
    @Transactional(readOnly = true)
    public AdminDashboardVO overview() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        // 取整行而非 selectCount：单量与金额要一起算，一次查询两用
        List<Order> todayPaid = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .in(Order::getStatus, PAID_STATUSES)
                .ge(Order::getPayTime, todayStart));
        AdminDashboardVO vo = new AdminDashboardVO();
        vo.setTodayOrderCount((long) todayPaid.size());
        vo.setTodayAmount(todayPaid.stream().mapToLong(o -> o.getPayAmount() == null ? 0 : o.getPayAmount()).sum());
        vo.setPendingShipCount(orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.PAID.getCode())));
        vo.setPendingAfterSaleCount(afterSaleMapper.selectCount(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getStatus, AfterSaleStatus.PENDING.getCode())));
        List<AfterSale> todayRefunded = afterSaleMapper.selectList(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getStatus, AfterSaleStatus.REFUNDED.getCode())
                .ge(AfterSale::getRefundTime, todayStart));
        vo.setTodayRefundAmount(todayRefunded.stream().mapToLong(a -> a.getAmount() == null ? 0 : a.getAmount()).sum());
        vo.setTodayRefundCount((long) todayRefunded.size());
        // shortcut: 累计退款把全部已退款售后单拉进内存求和，量到十万级要改成 SQL SUM
        vo.setTotalRefundAmount(afterSaleMapper.selectList(new LambdaQueryWrapper<AfterSale>()
                        .eq(AfterSale::getStatus, AfterSaleStatus.REFUNDED.getCode()))
                .stream().mapToLong(a -> a.getAmount() == null ? 0 : a.getAmount()).sum());
        vo.setRecentAfterSales(recentAfterSales());
        vo.setMemberCount(userMapper.selectCount(new LambdaQueryWrapper<User>()));
        vo.setGoodsCount(goodsMapper.selectCount(new LambdaQueryWrapper<Goods>().eq(Goods::getStatus, 1)));

        LocalDate trendStart = LocalDate.now().minusDays(6);
        List<Order> trendOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .in(Order::getStatus, PAID_STATUSES)
                .ge(Order::getPayTime, trendStart.atStartOfDay()));
        Map<LocalDate, List<Order>> byDay = trendOrders.stream()
                .filter(o -> o.getPayTime() != null)
                .collect(Collectors.groupingBy(o -> o.getPayTime().toLocalDate()));
        List<AdminSalesDayVO> trend = new ArrayList<>();
        // 按天补齐 7 格：没有成交的日子也要占位，前端折线才不会断
        for (int i = 0; i < 7; i++) {
            LocalDate day = trendStart.plusDays(i);
            List<Order> rows = byDay.getOrDefault(day, List.of());
            AdminSalesDayVO item = new AdminSalesDayVO();
            item.setDate(day);
            item.setOrderCount((long) rows.size());
            item.setAmount(rows.stream().mapToLong(o -> o.getPayAmount() == null ? 0 : o.getPayAmount()).sum());
            trend.add(item);
        }
        vo.setTrend(trend);

        vo.setRecentOrders(orderMapper.selectList(new LambdaQueryWrapper<Order>()
                        .orderByDesc(Order::getId).last("limit 8"))
                .stream().map(this::toOrderVO).toList());
        return vo;
    }

    private List<AdminDashboardAfterSaleVO> recentAfterSales() {
        List<AfterSale> rows = afterSaleMapper.selectList(new LambdaQueryWrapper<AfterSale>()
                .orderByDesc(AfterSale::getId).last("limit 6"));
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, Order> orders = orderMapper.selectBatchIds(rows.stream()
                        .map(AfterSale::getOrderId).distinct().toList())
                .stream().collect(Collectors.toMap(Order::getId, o -> o));
        return rows.stream().map(a -> {
            AdminDashboardAfterSaleVO vo = new AdminDashboardAfterSaleVO();
            vo.setId(String.valueOf(a.getId()));
            vo.setAfterSaleNo(a.getAfterSaleNo());
            Order order = orders.get(a.getOrderId());
            vo.setOrderNo(order == null ? null : order.getOrderNo());
            vo.setType(a.getType());
            vo.setAmount(a.getAmount());
            vo.setStatus(a.getStatus());
            vo.setCreateTime(a.getCreateTime());
            return vo;
        }).toList();
    }

    private AdminOrderVO toOrderVO(Order order) {
        AdminOrderVO vo = new AdminOrderVO();
        vo.setId(String.valueOf(order.getId()));
        vo.setOrderNo(order.getOrderNo());
        vo.setStatus(order.getStatus());
        vo.setPayAmount(order.getPayAmount());
        vo.setReceiverName(order.getReceiverName());
        vo.setCreateTime(order.getCreateTime());
        return vo;
    }
}
