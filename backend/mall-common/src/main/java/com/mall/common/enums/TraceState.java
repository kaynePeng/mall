package com.mall.common.enums;

/**
 * 物流节点状态：第三方状态码统一收敛到这里，前端按 code 上色、按 desc 显示。
 */
public enum TraceState {

    COLLECTED("collected", "已揽收"),
    TRANSIT("transit", "运输中"),
    DELIVERING("delivering", "派送中"),
    SIGNED("signed", "已签收"),
    PROBLEM("problem", "异常");

    private final String code;
    private final String desc;

    TraceState(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static String descOf(String code) {
        for (TraceState state : values()) {
            if (state.code.equals(code)) {
                return state.desc;
            }
        }
        return "";
    }

    /**
     * 快递鸟 State：0 无轨迹 1 已揽收 2 在途中 3 签收 4 问题件 5 派件中 6 退回中。
     * 返回 null 表示“还没有有效轨迹”，调用方跳过该节点。
     */
    public static TraceState fromKdniao(String state) {
        if (state == null) {
            return null;
        }
        return switch (state.trim()) {
            case "1" -> COLLECTED;
            case "2", "6" -> TRANSIT;
            case "3" -> SIGNED;
            case "4" -> PROBLEM;
            case "5" -> DELIVERING;
            default -> null;
        };
    }
}