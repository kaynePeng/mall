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

    /** 待审核的单审核通过：置为已审核，落备注与审核时间 */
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

    /** 已审核过的单再点通过要报状态非法，避免重复审核 */
    @Test
    void approveRejectsAlreadyApproved() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));

        assertThatThrownBy(() -> service.approve(60L, "再点一次"))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.AFTER_SALE_STATUS_ILLEGAL.getCode()));
        verify(afterSaleMapper, never()).updateById(any(AfterSale.class));
    }

    /** 线下退款只登记结果，完全不碰微信退款接口 */
    @Test
    void offlineRefundCompletesWithoutCallingWechat() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);

        service.refund(60L, "线下已退", true, null);

        verify(refundSettlementService).complete(60L, "线下已退");
        verifyNoInteractions(wxPayClient);
    }

    /** 改小退款金额必须写原因，否则拒绝（备注要进审核记录） */
    @Test
    void refundRefusesReducedAmountWithoutRemark() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);

        assertThatThrownBy(() -> service.refund(60L, "  ", true, 2000))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("改小退款金额必须填写原因");
        verify(afterSaleMapper, never()).saveActualAmount(anyLong(), anyInt());
        verify(refundSettlementService, never()).complete(anyLong(), anyString());
    }

    /** 实退金额超出应退上限要拦住，不能让运营手滑多退 */
    @Test
    void refundRefusesAmountAbovePayable() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);

        assertThatThrownBy(() -> service.refund(60L, "多退了", true, 3001))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.REFUND_AMOUNT_ILLEGAL.getCode()));
        assertThatThrownBy(() -> service.refund(60L, "一分不退", true, 0))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("实退金额");
    }

    /** 线下改小：先把实退金额落库，再按它结算 */
    @Test
    void offlineRefundWithReducedAmountSavesActualAmountFirst() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);
        when(afterSaleMapper.saveActualAmount(60L, 2000)).thenReturn(1);

        service.refund(60L, "外包装破损扣磨损", true, 2000);

        verify(afterSaleMapper).saveActualAmount(60L, 2000);
        verify(refundSettlementService).complete(60L, "外包装破损扣磨损");
        verifyNoInteractions(wxPayClient);
    }

    /** 线下改小但状态被抢走：报状态已变化，不结算 */
    @Test
    void offlineRefundReducedAbortsWhenStatusTaken() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);
        when(afterSaleMapper.saveActualAmount(60L, 2000)).thenReturn(0);

        assertThatThrownBy(() -> service.refund(60L, "扣磨损", true, 2000))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("售后单状态已变化");
        verify(refundSettlementService, never()).complete(anyLong(), anyString());
    }

    /** 微信原路退回改小：实际提交给微信的是实退金额，库里也记实退 */
    @Test
    void wechatRefundWithReducedAmountSendsActualAmount() {
        AfterSale returned = afterSale("return_refund", AfterSaleStatus.RETURNED.getCode());
        when(afterSaleMapper.selectById(60L)).thenReturn(returned);
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);
        when(afterSaleMapper.markRefunding(eq(60L), anyString(), anyString(), any())).thenReturn(1);
        when(wxPayClient.refund(anyString(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new WxPayClient.RefundResult("rf-2", "SUCCESS"));

        service.refund(60L, "运费不退", false, 2500);

        verify(afterSaleMapper).markRefunding(60L, "RFAS20260101001", "运费不退", 2500);
        verify(wxPayClient).refund(eq("M20260101001"), anyString(), anyString(), eq(2500), eq(10000));
        assertThat(returned.getActualAmount()).isEqualTo(2500);
        verify(refundSettlementService).complete(60L, "运费不退");
    }

    /** 可退金额算出来是 0 时拒绝，防止同一笔钱退两次 */
    @Test
    void refundRefusesWhenNothingLeftToRefund() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.refund(60L, null, true, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.REFUND_AMOUNT_ILLEGAL.getCode()));
        verify(refundSettlementService, never()).complete(anyLong(), anyString());
    }

    /** 已退款（refunded）的售后单再点退款要被挡住 */
    @Test
    void refundAfterSettledIsRejected() {
        // 已退款（refunded）不在可退款状态集合里，重复点退款必须被挡住
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.REFUNDED.getCode()));

        assertThatThrownBy(() -> service.refund(60L, null, false, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("当前状态不能退款");
        verifyNoInteractions(wxPayClient, refundSettlementService);
    }

    /** 微信受理成功即结算；退款单号由售后单号推导，重试时保持稳定 */
    @Test
    void wechatRefundSuccessSettlesImmediately() {
        AfterSale approved = afterSale("return_refund", AfterSaleStatus.RETURNED.getCode());
        when(afterSaleMapper.selectById(60L)).thenReturn(approved);
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);
        when(afterSaleMapper.markRefunding(eq(60L), anyString(), anyString(), any())).thenReturn(1);
        when(wxPayClient.refund(anyString(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new WxPayClient.RefundResult("rf-1", "SUCCESS"));

        service.refund(60L, "原路退回", false, null);

        ArgumentCaptor<String> refundNo = ArgumentCaptor.forClass(String.class);
        verify(wxPayClient).refund(eq("M20260101001"), refundNo.capture(), anyString(), eq(3000), eq(10000));
        // 退款单号以售后单号推导，重试时保持稳定，微信侧按它幂等
        assertThat(refundNo.getValue()).isEqualTo("RFAS20260101001");
        // 调微信之前先抢占状态，抢到了才允许提交
        verify(afterSaleMapper).markRefunding(60L, "RFAS20260101001", "原路退回", 3000);
        verify(afterSaleMapper).saveRefundId(60L, "rf-1");
        assertThat(approved.getRefundId()).isEqualTo("rf-1");
        verify(refundSettlementService).complete(60L, "原路退回");
    }

    /** 微信返回处理中就挂到 refunding，等回调再结算 */
    @Test
    void wechatRefundProcessingKeepsRefundingStatus() {
        AfterSale returned = afterSale("return_refund", AfterSaleStatus.RETURNED.getCode());
        when(afterSaleMapper.selectById(60L)).thenReturn(returned);
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);
        when(afterSaleMapper.markRefunding(eq(60L), anyString(), anyString(), any())).thenReturn(1);
        when(wxPayClient.refund(anyString(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new WxPayClient.RefundResult(null, "PROCESSING"));

        service.refund(60L, null, false, null);

        assertThat(returned.getStatus()).isEqualTo(AfterSaleStatus.REFUNDING.getCode());
        assertThat(returned.getAuditRemark()).isEqualTo("微信原路退回");
        verify(refundSettlementService, never()).complete(anyLong(), anyString());
    }

    /** 并发双击：状态已被别人抢走时直接报错，绝不重复提交微信 */
    @Test
    void refundRefusesWhenStatusWasTakenByAnotherRequest() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(order());
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);
        when(afterSaleMapper.markRefunding(eq(60L), anyString(), anyString(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.refund(60L, null, false, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("售后单状态已变化");
        verifyNoInteractions(wxPayClient);
        verify(afterSaleMapper, never()).saveRefundId(anyLong(), anyString());
    }

    /** 支付超过一年微信不再受理，本地先拦住并提示走线下登记 */
    @Test
    void refundRefusesWhenOrderPaidTooLongAgo() {
        Order old = order();
        old.setPayTime(java.time.LocalDateTime.now().minusDays(400));
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));
        when(orderMapper.selectById(40L)).thenReturn(old);
        when(refundSettlementService.refundableAmount(any(), any())).thenReturn(3000);

        assertThatThrownBy(() -> service.refund(60L, null, false, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("超过一年");
        verifyNoInteractions(wxPayClient);
    }

    /** 查询退款：微信说成功就当场结算，后台不用等回调 */
    @Test
    void refreshRefundSettlesWhenWechatSaysSuccess() {
        AfterSale refunding = afterSale("return_refund", AfterSaleStatus.REFUNDING.getCode());
        refunding.setRefundNo("RFAS20260101001");
        when(afterSaleMapper.selectById(60L)).thenReturn(refunding);
        when(wxPayClient.queryRefund("RFAS20260101001")).thenReturn(new WxPayClient.RefundResult("rf-9", "SUCCESS"));

        service.refreshRefund(60L);

        verify(refundSettlementService).completeByRefundNo("RFAS20260101001", "rf-9");
        verify(refundSettlementService, never()).failByRefundNo(anyString(), anyString());
    }

    /** 查询退款：微信说失败就退回可重试状态，运营能重新发起 */
    @Test
    void refreshRefundRevertsWhenWechatSaysFailed() {
        AfterSale refunding = afterSale("refund_only", AfterSaleStatus.REFUNDING.getCode());
        refunding.setRefundNo("RFAS20260101001");
        when(afterSaleMapper.selectById(60L)).thenReturn(refunding);
        when(wxPayClient.queryRefund("RFAS20260101001")).thenReturn(new WxPayClient.RefundResult("rf-9", "ABNORMAL"));

        service.refreshRefund(60L);

        verify(refundSettlementService).failByRefundNo(eq("RFAS20260101001"), anyString());
        verify(refundSettlementService, never()).completeByRefundNo(anyString(), anyString());
    }

    /** 还在处理中时不动账，继续等回调 */
    @Test
    void refreshRefundKeepsWaitingWhileProcessing() {
        AfterSale refunding = afterSale("refund_only", AfterSaleStatus.REFUNDING.getCode());
        refunding.setRefundNo("RFAS20260101001");
        when(afterSaleMapper.selectById(60L)).thenReturn(refunding);
        when(wxPayClient.queryRefund("RFAS20260101001")).thenReturn(new WxPayClient.RefundResult(null, "PROCESSING"));

        service.refreshRefund(60L);

        verify(refundSettlementService, never()).completeByRefundNo(anyString(), anyString());
        verify(refundSettlementService, never()).failByRefundNo(anyString(), anyString());
    }

    /** 不在退款中的单没有可查的退款结果 */
    @Test
    void refreshRefundRefusesNonRefundingOrder() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));

        assertThatThrownBy(() -> service.refreshRefund(60L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("只有退款中的售后单");
        verifyNoInteractions(wxPayClient);
    }

    /** 确认收货按 id 合并数量：库存与销量各只发一条 UPDATE，且不走整行写回 */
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

    /** 订单行没有 SKU 时不回补库存，销量仍然要扣 */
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

    /** 仅退款单不用确认收货，直接拒绝 */
    @Test
    void receiveRefusesRefundOnly() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.APPROVED.getCode()));

        assertThatThrownBy(() -> service.receive(60L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("仅退款无需确认收货");
        verifyNoInteractions(goodsSkuMapper, goodsMapper);
    }

    /** 换货补发时库存不足抛错，售后单状态保持不变 */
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

    /** 换货发出：记物流单号、置为已换货，销量按补发数量加回 */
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

    /** 非换货单不能走发货换货 */
    @Test
    void exchangeShipRefusesRefundOnly() {
        when(afterSaleMapper.selectById(60L)).thenReturn(afterSale("refund_only", AfterSaleStatus.RETURNED.getCode()));

        assertThatThrownBy(() -> service.exchangeShip(60L, "顺丰", "SF123456", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("仅换货单可以发货换货");
        verifyNoInteractions(goodsSkuMapper);
    }

    /** 售后单不存在时详情接口报 AFTER_SALE_NOT_FOUND */
    @Test
    void listRefusesMissingAfterSale() {
        when(afterSaleMapper.selectById(60L)).thenReturn(null);

        assertThatThrownBy(() -> service.detail(60L))
                .isInstanceOf(BusinessException.class)
                .satisfies(e -> assertThat(((BusinessException) e).getCode())
                        .isEqualTo(ErrorCode.AFTER_SALE_NOT_FOUND.getCode()));
    }
}
