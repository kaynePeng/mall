package com.mall.service.aftersale.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.PageResult;
import com.mall.dto.order.AfterSaleApplyReq;
import com.mall.dto.order.AfterSaleVO;
import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;
import com.mall.mapper.order.AfterSaleMapper;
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
    private static final List<String> APPLY_STATUS = List.of("paid", "shipped", "completed");
    private static final List<String> ACTIVE_STATUS = List.of("pending", "approved", "returned");

    private final AfterSaleMapper afterSaleMapper;
    private final OrderMapper orderMapper;


    /** V1.0 只做整单售后，退款金额取订单实付，不接受前端传入 */
    @Transactional
    public AfterSaleVO apply(Long userId, AfterSaleApplyReq req) {
        Order order = orderMapper.selectById(req.getOrderId());
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!APPLY_STATUS.contains(order.getStatus())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_ALLOWED);
        }
        if ("completed".equals(order.getStatus())) {
            // shortcut: 订单没有 completed_at，用 update_time 近似；后续升级为独立完成时间字段
            LocalDateTime completedAt = order.getUpdateTime() == null ? order.getCreateTime() : order.getUpdateTime();
            if (completedAt != null && completedAt.isBefore(LocalDateTime.now().minusDays(7))) {
                throw new BusinessException(ErrorCode.AFTER_SALE_NOT_ALLOWED, "订单完成超过 7 天，无法申请售后");
            }
        }
        if ("return_refund".equals(req.getType())
                && !(List.of("shipped", "completed").contains(order.getStatus()))) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_ALLOWED, "未发货订单不支持退货退款");
        }
        // 整单已退款的不允许再次申请，否则同一订单可反复申请全额退款
        Long refunded = afterSaleMapper.selectCount(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getOrderId, order.getId())
                .eq(AfterSale::getStatus, "refunded"));
        if (refunded != null && refunded > 0) {
            throw new BusinessException(ErrorCode.AFTER_SALE_EXISTS, "该订单已完成退款，不能重复申请");
        }
        Long active = afterSaleMapper.selectCount(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getOrderId, order.getId())
                .in(AfterSale::getStatus, ACTIVE_STATUS));
        if (active != null && active > 0) {
            throw new BusinessException(ErrorCode.AFTER_SALE_EXISTS);
        }

        AfterSale afterSale = new AfterSale();
        afterSale.setAfterSaleNo("AS" + LocalDateTime.now().format(NO_FORMAT)
                + userId + ThreadLocalRandom.current().nextInt(1000, 9999));
        afterSale.setOrderId(order.getId());
        afterSale.setUserId(userId);
        afterSale.setType(req.getType());
        afterSale.setReason(req.getReason());
        afterSale.setDescription(req.getDescription());
        afterSale.setImages(req.getImages());
        afterSale.setAmount(order.getPayAmount());
        afterSale.setStatus("pending");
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
        vo.setType(afterSale.getType());
        vo.setReason(afterSale.getReason());
        vo.setDescription(afterSale.getDescription());
        vo.setImages(afterSale.getImages());
        vo.setAmount(afterSale.getAmount());
        vo.setStatus(afterSale.getStatus());
        vo.setAuditRemark(afterSale.getAuditRemark());
        vo.setAuditTime(afterSale.getAuditTime());
        vo.setReturnTime(afterSale.getReturnTime());
        vo.setRefundTime(afterSale.getRefundTime());
        vo.setCreateTime(afterSale.getCreateTime());
        return vo;
    }
}
