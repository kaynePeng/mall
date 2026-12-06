package com.mall.express;

import java.util.List;

/**
 * 一次回源的结果：轨迹节点 + 可选的提示语。
 * 区分「查到了但没有节点」和「第三方明确拒绝（比如免费版不支持该快递）」——
 * 后者要告诉用户别等了，前者只能说"更新中"。
 *
 * @param nodes   轨迹节点，按时间倒序
 * @param message 需要展示给用户的提示，null 表示无需特殊说明
 */
public record ExpressQueryResult(List<ExpressTraceNode> nodes, String message) {

    public static ExpressQueryResult ok(List<ExpressTraceNode> nodes) {
        return new ExpressQueryResult(nodes, null);
    }

    public static ExpressQueryResult empty() {
        return new ExpressQueryResult(List.of(), null);
    }

    public static ExpressQueryResult rejected(String message) {
        return new ExpressQueryResult(List.of(), message);
    }
}