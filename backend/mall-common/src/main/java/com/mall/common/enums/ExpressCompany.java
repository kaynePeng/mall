package com.mall.common.enums;

/**
 * 物流公司：中文名（orders.company 存的就是它）到第三方编码的映射。
 * 只覆盖主流快递；映射不到的公司不查轨迹，前端只展示单号。
 */
public enum ExpressCompany {

    SF("顺丰速运", "顺丰", "SF"),
    JD("京东物流", "京东", "JD"),
    ZTO("中通快递", "中通", "ZTO"),
    YTO("圆通速递", "圆通", "YTO"),
    YD("韵达快递", "韵达", "YD"),
    STO("申通快递", "申通", "STO"),
    EMS("邮政EMS", "邮政", "EMS"),
    HTKY("百世快递", "百世", "HTKY"),
    JTSD("极兔速递", "极兔", "JTSD"),
    DBL("德邦快递", "德邦", "DBL");

    private final String companyName;
    private final String alias;
    private final String code;

    ExpressCompany(String companyName, String alias, String code) {
        this.companyName = companyName;
        this.alias = alias;
        this.code = code;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getCode() {
        return code;
    }

    /** 中文名 → 枚举；先精确匹配再按别名包含匹配，匹配不到返回 null（调用方按“不支持”降级） */
    public static ExpressCompany ofName(String company) {
        if (company == null || company.isBlank()) {
            return null;
        }
        String name = company.trim();
        for (ExpressCompany item : values()) {
            if (item.companyName.equals(name)) {
                return item;
            }
        }
        for (ExpressCompany item : values()) {
            if (name.contains(item.alias)) {
                return item;
            }
        }
        return null;
    }
}