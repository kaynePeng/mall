package com.mall.schedule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.enums.AfterSaleStatus;
import com.mall.config.WxProperties;
import com.mall.entity.order.AfterSale;
import com.mall.mapper.order.AfterSaleMapper;
import com.mall.service.refund.RefundSettlementService;
import com.mall.wechat.WxPayClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * 退款结果兜底轮询：微信回调没到（公网不通、验签失败）时售后单会停在 refunding，
 * 每 5 分钟挑一批退款中的单主动查微信退款单：SUCCESS 结算、ABNORMAL / CLOSED 退回可重试、PROCESSING 保持不动。
 * 只查已发起过原路退回（有 refund_no）的单；未配置微信支付时整轮跳过，本地不空转报错。
 * 单批上限 10 条，按 id 升序，卡住的老单优先，正常单量下每轮就是几次请求。
 */
@Component
@RequiredArgsConstructor
public class RefundQueryTask {

    private static final Logger log = LoggerFactory.getLogger(RefundQueryTask.class);
    private static final int BATCH = 10;

    private final AfterSaleMapper afterSaleMapper;
    private final WxProperties wxProperties;
    private final WxPayClient wxPayClient;
    private final RefundSettlementService refundSettlementService;
    private final ScheduleLock scheduleLock;

    @Scheduled(fixedDelay = 300_000, initialDelay = 180_000)
    public void queryPendingRefunds() {
        if (!wxProperties.payConfigured()) {
            return;
        }
        scheduleLock.runLocked("refund-query", Duration.ofMinutes(4), this::queryBatch);
    }

    /** 逐条查，单条失败只记日志，不影响同批其它单 */
    private void queryBatch() {
        List<AfterSale> pending = afterSaleMapper.selectList(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getStatus, AfterSaleStatus.REFUNDING.getCode())
                .isNotNull(AfterSale::getRefundNo)
                .orderByAsc(AfterSale::getId)
                .last("limit " + BATCH));
        if (pending.isEmpty()) {
            return;
        }
        int settled = 0;
        for (AfterSale afterSale : pending) {
            String refundNo = afterSale.getRefundNo();
            try {
                WxPayClient.RefundResult result = wxPayClient.queryRefund(refundNo);
                if (result.success()) {
                    refundSettlementService.completeByRefundNo(refundNo, result.refundId());
                    settled++;
                } else if (!result.processing()) {
                    refundSettlementService.failByRefundNo(refundNo, "微信退款未成功：" + result.status());
                }
            } catch (RuntimeException e) {
                log.warn("轮询退款结果失败 refundNo={}：{}", refundNo, e.getMessage());
            }
        }
        if (settled > 0) {
            log.info("轮询退款结果：结算 {} 笔（本批 {} 笔）", settled, pending.size());
        }
    }
}