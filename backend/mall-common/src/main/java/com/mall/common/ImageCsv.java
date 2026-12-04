package com.mall.common;

import java.util.Arrays;
import java.util.List;

/**
 * 图片地址列表：库里存逗号分隔字符串，出参拆成列表。评价与售后凭证共用。
 */
public final class ImageCsv {

    private ImageCsv() {
    }

    public static List<String> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    /** 去重后只保留前 max 张；为空返回 null，便于直接落库 */
    public static String normalize(String raw, int max) {
        List<String> cleaned = parse(raw).stream().distinct().limit(max).toList();
        return cleaned.isEmpty() ? null : String.join(",", cleaned);
    }
}