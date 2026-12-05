package com.mall.service.aftersale.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.AfterSaleStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.common.PageResult;
import com.mall.dto.order.AfterSaleApplyReq;
import com.mall.dto.order.AfterSaleVO;
import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.mapper.order.AfterSaleMapper;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.service.aftersale.AfterSaleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class AfterSaleServiceImpl implements AfterSaleService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final List<String> APPLY_STATUS = List.of(OrderStatus.PAID.getCode(), OrderStatus.SHIPPED.getCode(), OrderStatus.COMPLETED.getCode());
    private static final List<String> ACTIVE_STATUS = List.of(AfterSaleStatus.PENDING.getCode(), AfterSaleStatus.APPROVED.getCode(), AfterSaleStatus.RETURNED.getCode());

    private final AfterSaleMapper afterSaleMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;


    /** 支持整单售后与按订单行售后：按行时退款金额取该行分摊实付减已退金额 */
    @Transactional
    public AfterSaleVO apply(Long userId, AfterSaleApplyReq req) {
        Order order = orderMapper.selectById(req.getOrderId());
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!APPLY_STATUS.contains(order.getStatus())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_ALLOWED);
        }
        if (OrderStatus.COMPLETED.getCode().equals(order.getStatus())) {
            LocalDateTime completedAt = order.getCompletedAt();
            if (completedAt == null) {
                // 老数据没有 completed_at，退回 update_time 近似，仅作兜底
                completedAt = order.getUpdateTime() == null ? order.getCreateTime() : order.getUpdateTime();
            }
            if (completedAt != null && completedAt.isBefore(LocalDateTime.now().minusDays(7))) {
                throw new BusinessException(ErrorCode.AFTER_SALE_NOT_ALLOWED, "订单完成超过 7 天，无法申请售后");
            }
        }
        if ("return_refund".equals(req.getType())
                && !(List.of(OrderStatus.SHIPPED.getCode(), OrderStatus.COMPLETED.getCode()).contains(order.getStatus()))) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_ALLOWED, "未发货订单不支持退货退款");
        }
        boolean exchange = "exchange".equals(req.getType());
        if (exchange) {
            // 换货要先把原商品寄回，必须指定商品行，且订单已发货
            if (req.getOrderItemId() == null) {
                throw new BusinessException(ErrorCode.AFTER_SALE_NOT_ALLOWED, "换货需指定商品");
            }
            if (!(List.of(OrderStatus.SHIPPED.getCode(), OrderStatus.COMPLETED.getCode()).contains(order.getStatus()))) {
                throw new BusinessException(ErrorCode.AFTER_SALE_NOT_ALLOWED, "未发货订单不支持换货");
            }
        }
        OrderItem item = null;
        int amount;
        if (req.getOrderItemId() != null) {
            item = orderItemMapper.selectById(req.getOrderItemId());
            if (item == null || !order.getId().equals(item.getOrderId())) {
                throw new BusinessException(ErrorCode.ORDER_NOT_FOUND, "订单商品不存在");
            }
            int linePay = item.getPayAmount() == null ? item.getPrice() * item.getQuantity() : item.getPayAmount();
            int lineRefunded = item.getRefundedAmount() == null ? 0 : item.getRefundedAmount();
            if (linePay - lineRefunded <= 0) {
                throw new BusinessException(ErrorCode.AFTER_SALE_EXISTS, "该商品已退款，不能重复申请");
            }
            Long itemActive = afterSaleMapper.selectCount(new LambdaQueryWrapper<AfterSale>()
                    .eq(AfterSale::getOrderItemId, item.getId())
                    .in(AfterSale::getStatus, ACTIVE_STATUS));
            if (itemActive != null && itemActive > 0) {
                throw new BusinessException(ErrorCode.AFTER_SALE_EXISTS, "该商品正在售后中");
            }
            // 换货不涉及退款，金额记 0；退款类取该行实付减已退
            amount = exchange ? 0 : linePay - lineRefunded;
        } else {
            // 整单售后只在没退过款时可用，部分退过的单要求按商品申请
            int refunded = order.getRefundedAmount() == null ? 0 : order.getRefundedAmount();
            if (refunded > 0) {
                throw new BusinessException(ErrorCode.AFTER_SALE_EXISTS, "订单已部分退款，请按商品申请售后");
            }
            Long active = afterSaleMapper.selectCount(new LambdaQueryWrapper<AfterSale>()
                    .eq(AfterSale::getOrderId, order.getId())
                    .in(AfterSale::getStatus, ACTIVE_STATUS));
            if (active != null && active > 0) {
                throw new BusinessException(ErrorCode.AFTER_SALE_EXISTS);
            }
            amount = order.getPayAmount() - refunded;
        }

        AfterSale afterSale = new AfterSale();
        afterSale.setAfterSaleNo("AS" + LocalDateTime.now().format(NO_FORMAT)
                + userId + ThreadLocalRandom.current().nextInt(1000, 9999));
        afterSale.setOrderId(order.getId());
        afterSale.setOrderItemId(item == null ? null : item.getId());
        afterSale.setUserId(userId);
        afterSale.setType(req.getType());
        afterSale.setReason(req.getReason());
        afterSale.setDescription(req.getDescription());
        afterSale.setImages(req.getImages());
        afterSale.setAmount(amount);
        afterSale.setStatus(AfterSaleStatus.PENDING.getCode());
        afterSaleMapper.insert(afterSale);
        return toVO(afterSale, order);
    }

    public PageResult<AfterSaleVO> page(Long userId, int page, int pageSize) {
        Page<AfterSale> result = afterSaleMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<AfterSale>()
                        .eq(AfterSale::getUserId, userId)
                        .orderByDesc(AfterSale::getId));
        List<AfterSaleVO> list = result.getRecords().stream()
                .map(this::toVOWithOrder)
                .toList();
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), list);
    }

    public AfterSaleVO detail(Long userId, Long id) {
        AfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null || !userId.equals(afterSale.getUserId())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_FOUND);
        }
        return toVOWithOrder(afterSale);
    }

    private AfterSaleVO toVOWithOrder(AfterSale afterSale) {
        return toVO(afterSale, orderMapper.selectById(afterSale.getOrderId()));
    }

    private AfterSaleVO toVO(AfterSale afterSale, Order order) {
        AfterSaleVO vo = new AfterSaleVO();
        vo.setId(String.valueOf(afterSale.getId()));
        vo.setAfterSaleNo(afterSale.getAfterSaleNo());
        vo.setOrderId(afterSale.getOrderId() == null ? null : String.valueOf(afterSale.getOrderId()));
        vo.setOrderNo(order == null ? null : order.getOrderNo());
        vo.setOrderStatus(order == null ? null : order.getStatus());
        if (afterSale.getOrderItemId() != null) {
            OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
            vo.setOrderItemId(String.valueOf(afterSale.getOrderItemId()));
            vo.setItemName(item == null ? null : item.getGoodsName());
            vo.setItemSpec(item == null ? null : item.getSkuSpec());
            vo.setItemQuantity(item == null ? null : item.getQuantity());
        }
        vo.setType(afterSale.getType());
        vo.setReason(afterSale.getReason());
        vo.setDescription(afterSale.getDescription());
        vo.setImages(afterSale.getImages());
        vo.setAmount(afterSale.getAmount());
        vo.setStatus(afterSale.getStatus());
        vo.setExchangeCompany(afterSale.getExchangeCompany());
        vo.setExchangeTrackingNo(afterSale.getExchangeTrackingNo());
        vo.setExchangeShipTime(afterSale.getExchangeShipTime());
        vo.setAuditRemark(afterSale.getAuditRemark());
        vo.setAuditTime(afterSale.getAuditTime());
        vo.setReturnTime(afterSale.getReturnTime());
        vo.setRefundTime(afterSale.getRefundTime());
        vo.setCreateTime(afterSale.getCreateTime());
        return vo;
    }
}
