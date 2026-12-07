package com.mall.service.aftersale.impl;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.AfterSaleStatus;
import com.mall.entity.goods.Goods;
import com.mall.entity.goods.GoodsSku;
import com.mall.entity.order.AfterSale;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.order.AfterSaleMapper;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.service.refund.RefundSettlementService;
import com.mall.wechat.WxPayClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAfterSaleServiceImplTest {

    @Mock private AfterSaleMapper afterSaleMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private OrderItemMapper orderItemMapper;
    @Mock private GoodsSkuMapper goodsSkuMapper;
    @Mock private GoodsMapper goodsMapper;
    @Mock private RefundSettlementService refundSettlementService;
    @Mock private WxPayClient wxPayClient;

    private AdminAfterSaleServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminAfterSaleServiceImpl(afterSaleMapper, orderMapper, orderItemMapper,
                goodsSkuMapper, goodsMapper, refundSettlementService, wxPayClient);
    }

    private AfterSale afterSale(String type, String status) {
        AfterSale vo = new AfterSale();
        vo.setId(60L);
        vo.setAfterSaleNo("AS20260101001");
        vo.setOrderId(40L);
        vo.setType(type);
        vo.setStatus(status);
        vo.setAmount(3000);
        return vo;
    }

    private Order order() {
        Order order = new Order();
        order.setId(40L);
        order.setOrderNo("M20260101001");
        order.setUserId(4L);
        order.setPayAmount(10000);
        order.setTransactionId("wx-tx-1");
        order.setPayChannel("wx");
        return order;
    }

    @Test
    void approveOnlyWorksOnPending() {
        AfterSale pending = afterSale("refund_only", AfterSaleStatus.PENDING.getCode());
        when(afterSaleMapper.selectById(60L)).thenReturn(pending);

        service.approve(60L, "同意");

        assertThat(pending.getStatus()).isEqualTo(AfterSaleStatus.APPROVED.getCode());
        assertThat(pending.getAuditRemark()).isEqualTo("同意");
        assertThat(pending.getAuditTime()).isNotNull();
        verify(afterSaleMapper).updateById(pending);
    }

    @Test
    void approveRejectsAlreadyApproved() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));

        assertThatThrownBy(() -> service.approve(60L, "再点一次"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.AFTER_SALE_STATUS_ILLEGAL.getCode()));
        verify(afterSaleMapper, never()).updateById(any(AfterSale.class));
    }

    @Test
    void offlineRefundCompletesWithoutCallingWechat() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);

        service.refund(60L, "线下已退", true);

        verify(refundSettlementService).complete(60L, "线下已退");
        verifyNoInteractions(wxPayClient);
    }

    @Test
    void refundRefusesWhenNothingLeftToRefund() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.refund(60L, null, true))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.REFUND_AMOUNT_ILLEGAL.getCode()));
        verify(refundSettlementService, never()).complete(anyLong(), anyString());
    }

    @Test
    void refundAfterSettledIsRejected() {
        // 已退款（refunded）不在可退款状态集合里，重复点退款必须被挡住
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.REFUNDED.getCode()));

        assertThatThrownBy(() -> service.refund(60L, null, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("当前状态不能退款");
        verifyNoInteractions(wxPayClient, refundSettlementService);
    }

    @Test
    void wechatRefundSuccessSettlesImmediately() {
        AfterSale approved = afterSale("return_refund", AfterSaleStatus.RETURNED.getCode());
        when(afterSaleMapper.selectById(60L)).thenReturn(approved);
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);
        when(wxPayClient.refund(anyString(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new WxPayClient.RefundResult("rf-1", "SUCCESS"));

        service.refund(60L, "原路退回", false);

        ArgumentCaptor<String> refundNo = ArgumentCaptor.forClass(String.class);
        verify(wxPayClient).refund(eq("M20260101001"), refundNo.capture(), anyString(), eq(3000), eq(10000));
        // 退款单号以售后单号推导，重试时保持稳定，微信侧按它幂等
        assertThat(refundNo.getValue()).isEqualTo("RFAS20260101001");
        assertThat(approved.getRefundId()).isEqualTo("rf-1");
        verify(refundSettlementService).complete(60L, "原路退回");
    }

    @Test
    void wechatRefundProcessingKeepsRefundingStatus() {
        AfterSale returned = afterSale("return_refund", AfterSaleStatus.RETURNED.getCode());
        when(afterSaleMapper.selectById(60L)).thenReturn(returned);
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);
        when(wxPayClient.refund(anyString(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new WxPayClient.RefundResult(null, "PROCESSING"));

        service.refund(60L, null, false);

        assertThat(returned.getStatus()).isEqualTo(AfterSaleStatus.REFUNDING.getCode());
        assertThat(returned.getAuditRemark()).isEqualTo("微信退款处理中");
        verify(refundSettlementService, never()).complete(anyLong(), anyString());
    }

    @Test
    void receiveRestoresStockAndSalesInOneUpdateEach() {
        AfterSale approved = afterSale("return_refund", AfterSaleStatus.APPROVED.getCode());
        approved.setOrderItemId(null);
        approved.setOrderId(70L);
        when(afterSaleMapper.selectById(60L)).thenReturn(approved);

        // 整单三行，含同一 SKU 出现两次：合并后应只发一条归还、一条销量
        when(orderItemMapper.selectList(any())).thenReturn(List.of(
                item(500L, 4L, 9L, 2),
                item(501L, 4L, 9L, 1),
                item(502L, 5L, 10L, 1)));

        service.receive(60L, "收到退货");

        assertThat(approved.getStatus()).isEqualTo(AfterSaleStatus.RETURNED.getCode());
        verify(goodsSkuMapper).restoreStockBatch(Map.of(9L, 3, 10L, 1));
        verify(goodsMapper).adjustSalesBatch(Map.of(4L, -3, 5L, -1));
        verify(goodsSkuMapper, never()).updateById(any(GoodsSku.class));
        verify(goodsMapper, never()).updateById(any(Goods.class));
    }

    @Test
    void receiveSkipsStockWhenLineHasNoSku() {
        AfterSale approved = afterSale("return_refund", AfterSaleStatus.APPROVED.getCode());
        approved.setOrderItemId(500L);
        when(afterSaleMapper.selectById(60L)).thenReturn(approved);
        when(orderItemMapper.selectById(500L)).thenReturn(item(500L, 4L, null, 1));

        service.receive(60L, null);

        verify(goodsSkuMapper, never()).restoreStockBatch(any());
        verify(goodsMapper).adjustSalesBatch(Map.of(4L, -1));
    }

    private static OrderItem item(Long id, Long goodsId, Long skuId, int quantity) {
        OrderItem item = new OrderItem();
        item.setId(id);
        item.setGoodsId(goodsId);
        item.setSkuId(skuId);
        item.setQuantity(quantity);
        return item;
    }

    @Test
    void receiveRefusesRefundOnly() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));

        assertThatThrownBy(() -> service.receive(60L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("仅退款无需确认收货");
        verifyNoInteractions(goodsSkuMapper, goodsMapper);
    }

    @Test
    void exchangeShipDeductsStockAgainAndFailsWhenShort() {
        AfterSale returned = afterSale("exchange", AfterSaleStatus.RETURNED.getCode());
        returned.setOrderItemId(500L);
        when(afterSaleMapper.selectById(60L)).thenReturn(returned);

        OrderItem item = new OrderItem();
        item.setId(500L);
        item.setGoodsId(4L);
        item.setSkuId(9L);
        item.setQuantity(2);
        item.setGoodsName("冷萃咖啡液");
        when(orderItemMapper.selectById(500L)).thenReturn(item);
        when(goodsSkuMapper.deductStock(9L, 2)).thenReturn(0);

        assertThatThrownBy(() -> service.exchangeShip(60L, "顺丰", "SF123456", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("库存不足");
        assertThat(returned.getStatus()).isEqualTo(AfterSaleStatus.RETURNED.getCode());
        verify(afterSaleMapper, never()).updateById(any(AfterSale.class));
    }

    @Test
    void exchangeShipMarksExchangedAndRecordsTracking() {
        AfterSale returned = afterSale("exchange", AfterSaleStatus.RETURNED.getCode());
        returned.setOrderItemId(500L);
        when(afterSaleMapper.selectById(60L)).thenReturn(returned);

        OrderItem item = new OrderItem();
        item.setId(500L);
        item.setGoodsId(4L);
        item.setSkuId(9L);
        item.setQuantity(2);
        when(orderItemMapper.selectById(500L)).thenReturn(item);
        when(goodsSkuMapper.deductStock(9L, 2)).thenReturn(1);

        service.exchangeShip(60L, "顺丰", "SF123456", "补发");

        assertThat(returned.getStatus()).isEqualTo(AfterSaleStatus.EXCHANGED.getCode());
        assertThat(returned.getExchangeTrackingNo()).isEqualTo("SF123456");
        assertThat(returned.getExchangeShipTime()).isNotNull();
        verify(goodsMapper).adjustSalesBatch(Map.of(4L, 2));
    }

    @Test
    void exchangeShipRefusesRefundOnly() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.RETURNED.getCode()));

        assertThatThrownBy(() -> service.exchangeShip(60L, "顺丰", "SF123456", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("仅换货单可以发货换货");
        verifyNoInteractions(goodsSkuMapper);
    }

    @Test
    void listRefusesMissingAfterSale() {
        when(afterSaleMapper.selectById(60L)).thenReturn(null);

        assertThatThrownBy(() -> service.detail(60L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.AFTER_SALE_NOT_FOUND.getCode()));
    }
}
