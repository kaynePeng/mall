package com.mall.express;

import lombok.Data;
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

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}