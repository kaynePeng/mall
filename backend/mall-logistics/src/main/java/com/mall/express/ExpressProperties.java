package com.mall.express;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 物流轨迹查询配置：凭证全部来自环境变量。
 * enabled=false 或凭证为空时不查第三方，接口只返回已缓存的轨迹（通常为空），不返回伪造数据。
 * 放在 common：C 端（查询+落库）与管理端（手动刷新）用的是同一套凭证。
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.express")
public class ExpressProperties {

    private static final Logger log = LoggerFactory.getLogger(ExpressProperties.class);

    /** 是否启用真实物流查询 */
    private boolean enabled;
    /** 查询服务商，当前只实现快递鸟 */
    private String provider = "kdniao";
    /** 快递鸟用户 ID（EBusinessID） */
    private String eBusinessId;
    /** 快递鸟接口密钥 */
    private String appKey;
    /** 即时查询接口地址 */
    private String endpoint = "https://api.kdniao.com/Ebusiness/EbusinessOrderHandle.aspx";
    /** 每日最多回源次数，免费档 500 次/天，留余量 */
    private int dailyQuota = 300;
    /** 同一订单多久内不重复回源（分钟） */
    private int cacheMinutes = 30;

    public boolean configured() {
        return enabled && notBlank(eBusinessId) && notBlank(appKey);
    }

    /**
     * 启动时把配置状态打出来：凭证填错/只填一半时，看日志就能定位，不用等到用户点开订单详情。
     */
    @PostConstruct
    void reportStatus() {
        if (configured()) {
            log.info("物流轨迹查询已启用：provider={} EBusinessID={} 每日额度={} 缓存={}分钟",
                    provider, mask(eBusinessId), dailyQuota, cacheMinutes);
        } else if (enabled) {
            log.warn("物流轨迹查询已开启但凭证不完整（EXPRESS_EBUSINESS_ID / EXPRESS_APP_KEY），"
                    + "将按未配置处理：只返回已缓存轨迹");
        } else {
            log.info("物流轨迹查询未启用（EXPRESS_ENABLED=false）：只返回已缓存轨迹，不调用第三方");
        }
    }

    private String mask(String value) {
        if (value == null || value.length() <= 4) {
            return "****";
        }
        return value.substring(0, 4) + "****";
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}