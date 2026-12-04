package com.mall.service.aftersale.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.PageResult;
import com.mall.dto.AdminAfterSaleVO;
import com.mall.entity.AfterSale;
import com.mall.entity.Goods;
import com.mall.entity.GoodsSku;
import com.mall.entity.Order;
import com.mall.entity.OrderItem;
import com.mall.mapper.AfterSaleMapper;
import com.mall.mapper.GoodsMapper;
import com.mall.mapper.GoodsSkuMapper;
import com.mall.mapper.OrderItemMapper;
import com.mall.mapper.OrderMapper;
import com.mall.service.aftersale.AdminAfterSaleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AdminAfterSaleServiceImpl implements AdminAfterSaleService {

    private static final String PENDING = "pending";
    private static final String APPROVED = "approved";
    private static final String RETURNED = "returned";
    private static final String REFUNDED = "refunded";

    private final AfterSaleMapper afterSaleMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final GoodsMapper goodsMapper;

    public AdminAfterSaleServiceImpl(AfterSaleMapper afterSaleMapper, OrderMapper orderMapper,
                                     OrderItemMapper orderItemMapper, GoodsSkuMapper goodsSkuMapper,
                                     GoodsMapper goodsMapper) {
        this.afterSaleMapper = afterSaleMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.goodsSkuMapper = goodsSkuMapper;
        this.goodsMapper = goodsMapper;
    }

    public PageResult<AdminAfterSaleVO> page(int page, int size, String status, String keyword) {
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
        Page<AfterSale> result = afterSaleMapper.selectPage(new Page<>(page, size), wrapper);
        List<AdminAfterSaleVO> list = result.getRecords().stream().map(this::toVOWithOrder).toList();
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), list);
    }

    public AdminAfterSaleVO detail(Long id) {
        return toVOWithOrder(require(id));
    }

    @Transactional
    public void approve(Long id, String remark) {
        AfterSale afterSale = require(id, PENDING);
        afterSale.setStatus(APPROVED);
        afterSale.setAuditRemark(remark);
        afterSale.setAuditTime(LocalDateTime.now());
        afterSaleMapper.updateById(afterSale);
    }

    @Transactional
    public void reject(Long id, String remark) {
        AfterSale afterSale = require(id, PENDING);
        afterSale.setStatus("rejected");
        afterSale.setAuditRemark(remark);
        afterSale.setAuditTime(LocalDateTime.now());
        afterSaleMapper.updateById(afterSale);
    }

    /** 确认收到退货：仅退货退款、已审核通过；库存只在这里回一次 */
    @Transactional
    public void receive(Long id, String remark) {
        AfterSale afterSale = require(id, APPROVED);
        if (!"return_refund".equals(afterSale.getType())) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "仅退款无需确认收货");
        }
        afterSale.setStatus(RETURNED);
        afterSale.setReturnTime(LocalDateTime.now());
        if (remark != null && !remark.isBlank()) {
            afterSale.setAuditRemark(remark.trim());
        }
        afterSaleMapper.updateById(afterSale);

        for (OrderItem item : orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, afterSale.getOrderId()))) {
            GoodsSku sku = goodsSkuMapper.selectById(item.getSkuId());
            if (sku != null) {
                sku.setStock((sku.getStock() == null ? 0 : sku.getStock()) + item.getQuantity());
                goodsSkuMapper.updateById(sku);
            }
            Goods goods = goodsMapper.selectById(item.getGoodsId());
            if (goods != null) {
                goods.setSales(Math.max(0, (goods.getSales() == null ? 0 : goods.getSales()) - item.getQuantity()));
                goodsMapper.updateById(goods);
            }
        }
    }

    /** 登记退款结果：真实退款由商户平台手工操作，本系统不伪造支付渠道成功 */
    @Transactional
    public void refund(Long id, String remark) {
        AfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(ErrorCode.AFTER_SALE_NOT_FOUND);
        }
        boolean refundOnlyReady = "refund_only".equals(afterSale.getType()) && APPROVED.equals(afterSale.getStatus());
        boolean returnReady = "return_refund".equals(afterSale.getType()) && RETURNED.equals(afterSale.getStatus());
        if (!refundOnlyReady && !returnReady) {
            throw new BusinessException(ErrorCode.AFTER_SALE_STATUS_ILLEGAL, "当前状态不能登记退款");
        }
        afterSale.setStatus(REFUNDED);
        afterSale.setRefundTime(LocalDateTime.now());
        if (remark != null && !remark.isBlank()) {
            afterSale.setAuditRemark(remark.trim());
        }
        afterSaleMapper.updateById(afterSale);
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
        vo.setReceiverName(order == null ? null : order.getReceiverName());
        vo.setReceiverPhone(order == null ? null : order.getReceiverPhone());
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
