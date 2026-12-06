package com.mall.support;

import java.util.function.Function;

/**
 * 一列导出定义：表头文案 + 从行对象取值的函数。
 * 用「按字段取值」代替「按位置对齐数组」，加减列时不会再出现数据错位。
 */
public record ExcelColumn<T>(String label, Function<T, Object> value) {

    public static <T> ExcelColumn<T> of(String label, Function<T, Object> value) {
        return new ExcelColumn<>(label, value);
    }
}