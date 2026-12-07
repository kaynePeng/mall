package com.mall.notify;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序订阅消息配置：模板 ID 与「逻辑字段 → 模板关键词」映射都放配置里，
 * 换模板只改 yml，不动代码。enabled=false 或没填模板 ID 时整条链路静默跳过。
 */
@Data
@ConfigurationProperties(prefix = "app.subscribe")
public class SubscribeProperties {

    /** 是否启用订阅消息（与微信支付开关独立，只影响消息推送） */
    private boolean enabled;
    /** 小程序 AppID（订阅消息的 access_token 用它换） */
    private String mpAppId;
    /** 小程序 AppSecret */
    private String mpAppSecret;
    /** 点击消息跳转的页面路径，不含参数；订单 id 由后端拼 ?id=  */
    private String page = "pagesOrder/detail/index";
    /** 跳转版本：formal 正式版 / trial 体验版 / developer 开发版 */
    private String state = "formal";
    /** 模板：key 为业务场景（paid / shipped / refund） */
    private Map<String, Template> templates = new LinkedHashMap<>();

    @Data
    public static class Template {
        /** 微信公众平台申请到的模板 ID */
        private String id;
        /** 逻辑字段 → 模板关键词，例如 orderNo: character_string1 */
        private Map<String, String> keys = new LinkedHashMap<>();

        public boolean usable() {
            return id != null && !id.isBlank();
        }
    }

    public Template template(String scene) {
        Template template = templates.get(scene);
        return template != null && template.usable() ? template : null;
    }

    /** 前端 wx.requestSubscribeMessage 需要的模板 ID 列表（只给已配置的） */
    public List<String> templateIds() {
        List<String> ids = new ArrayList<>();
        templates.values().forEach(template -> {
            if (template.usable()) {
                ids.add(template.getId());
            }
        });
        return ids;
    }

    public boolean accessConfigured() {
        return enabled && notBlank(mpAppId) && notBlank(mpAppSecret);
    }

    private boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}