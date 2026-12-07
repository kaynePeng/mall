package com.mall.notify;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 订阅消息配置：模板 ID 没填要当没配置，enabled=false 时整链跳过。
 */
class SubscribePropertiesTest {

    /** 模板 id 为空视为不可用，不发送 */
    @Test
    void blankTemplateIdIsNotUsable() {
        SubscribeProperties props = new SubscribeProperties();
        props.getTemplates().put("paid", template(" "));
        props.getTemplates().put("shipped", template("tmpl-shipped"));

        assertThat(props.template("paid")).isNull();
        assertThat(props.template("shipped").getId()).isEqualTo("tmpl-shipped");
        assertThat(props.template("refund")).isNull();
        assertThat(props.templateIds()).containsExactly("tmpl-shipped");
    }

    /** 开关与凭证缺一项就不允许调微信接口 */
    @Test
    void accessRequiresEnabledAndCredentials() {
        SubscribeProperties props = new SubscribeProperties();
        props.setMpAppId("wx-app");
        props.setMpAppSecret("secret");
        assertThat(props.accessConfigured()).isFalse();

        props.setEnabled(true);
        assertThat(props.accessConfigured()).isTrue();

        props.setMpAppSecret(" ");
        assertThat(props.accessConfigured()).isFalse();
    }

    private SubscribeProperties.Template template(String id) {
        SubscribeProperties.Template template = new SubscribeProperties.Template();
        template.setId(id);
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("orderNo", "character_string1");
        template.setKeys(keys);
        return template;
    }
}