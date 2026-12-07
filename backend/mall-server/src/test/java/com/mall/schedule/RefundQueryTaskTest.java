package com.mall.schedule;

import com.mall.config.WxProperties;
import com.mall.entity.order.AfterSale;
import com.mall.mapper.order.AfterSaleMapper;
import com.mall.service.refund.RefundSettlementService;
import com.mall.wechat.WxPayClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RefundQueryTaskTest {

    private AfterSaleMapper afterSaleMapper;
    private WxProperties wxProperties;
    private WxPayClient wxPayClient;
    private RefundSettlementService refundSettlementService;
    private RefundQueryTask task;

    @BeforeEach
    void setUp() {
        afterSaleMapper = mock(AfterSaleMapper.class);
        wxProperties = mock(WxProperties.class);
        wxPayClient = mock(WxPayClient.class);
        refundSettlementService = mock(RefundSettlementService.class);
        ScheduleLock scheduleLock = mock(ScheduleLock.class);
        // 锁直接放行，单测不关心 Redis
        doAnswer(inv -> {
            inv.<Runnable>getArgument(2).run();
            return null;
        }).when(scheduleLock).runLocked(anyString(), any(Duration.class), any(Runnable.class));
        task = new RefundQueryTask(afterSaleMapper, wxProperties, wxPayClient, refundSettlementService, scheduleLock);
    }

    @Test
    void skipsWhenPayNotConfigured() {
        when(wxProperties.payConfigured()).thenReturn(false);

        task.queryPendingRefunds();

        verifyNoInteractions(afterSaleMapper, wxPayClient);
    }

    @Test
    void successSettlesAndProcessingWaits() {
        when(wxProperties.payConfigured()).thenReturn(true);
        when(afterSaleMapper.selectList(any())).thenReturn(List.of(sale(1L, "RF1"), sale(2L, "RF2")));
        when(wxPayClient.queryRefund("RF1")).thenReturn(new WxPayClient.RefundResult("wx-1", "SUCCESS"));
        when(wxPayClient.queryRefund("RF2")).thenReturn(new WxPayClient.RefundResult("wx-2", "PROCESSING"));

        task.queryPendingRefunds();

        verify(refundSettlementService).completeByRefundNo("RF1", "wx-1");
        verify(refundSettlementService, never()).failByRefundNo(anyString(), anyString());
        verify(refundSettlementService, never()).completeByRefundNo(eq("RF2"), anyString());
    }

    @Test
    void abnormalRevertsToRetry() {
        when(wxProperties.payConfigured()).thenReturn(true);
        when(afterSaleMapper.selectList(any())).thenReturn(List.of(sale(3L, "RF3")));
        when(wxPayClient.queryRefund("RF3")).thenReturn(new WxPayClient.RefundResult(null, "ABNORMAL"));

        task.queryPendingRefunds();

        verify(refundSettlementService).failByRefundNo("RF3", "微信退款未成功：ABNORMAL");
    }

    @Test
    void oneFailureDoesNotStopBatch() {
        when(wxProperties.payConfigured()).thenReturn(true);
        when(afterSaleMapper.selectList(any())).thenReturn(List.of(sale(4L, "RF4"), sale(5L, "RF5")));
        when(wxPayClient.queryRefund("RF4")).thenThrow(new IllegalStateException("网络抖动"));
        when(wxPayClient.queryRefund("RF5")).thenReturn(new WxPayClient.RefundResult("wx-5", "SUCCESS"));

        task.queryPendingRefunds();

        verify(refundSettlementService).completeByRefundNo("RF5", "wx-5");
        verify(refundSettlementService, never()).completeByRefundNo(eq("RF4"), anyString());
    }

    @Test
    void noPendingMeansNoRequest() {
        when(wxProperties.payConfigured()).thenReturn(true);
        when(afterSaleMapper.selectList(any())).thenReturn(List.of());

        task.queryPendingRefunds();

        verify(afterSaleMapper).selectList(any());
        verifyNoInteractions(wxPayClient);
    }

    private AfterSale sale(Long id, String refundNo) {
        AfterSale afterSale = new AfterSale();
        afterSale.setId(id);
        afterSale.setRefundNo(refundNo);
        return afterSale;
    }
}