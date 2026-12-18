package com.dream.template.validate;

import com.dream.util.exception.DreamRunTimeException;

import java.math.BigDecimal;

/**
 * 数值校验器的统一比较工具。
 *
 * <p>Java 数值包装类型不能直接进行任意组合比较，本工具通过 {@link BigDecimal} 保留十进制精度，
 * 并兼容 float/double 的 NaN 与无穷值，供 {@code @Min}、{@code @Max} 和 {@code @Range} 共用。</p>
 */
final class NumberValidatorSupport {
    private NumberValidatorSupport() {
    }

    /**
     * 按数值大小比较两个 Number。
     *
     * @param left  待校验数值
     * @param right 边界数值
     * @return 小于、等于或大于时分别返回负数、0、正数
     */
    static int compare(Number left, Number right) {
        if (left == null || right == null) {
            throw new DreamRunTimeException("数值校验的值和边界不能为空");
        }
        try {
            return new BigDecimal(left.toString()).compareTo(new BigDecimal(right.toString()));
        } catch (NumberFormatException ignored) {
            return Double.compare(left.doubleValue(), right.doubleValue());
        }
    }

    /**
     * 将注解参数转换为 Number，非数值配置在启动或校验阶段直接报错。
     *
     * @param value 注解参数值
     * @param name  参数名
     * @return Number 实例
     */
    static Number requireNumber(Object value, String name) {
        if (!(value instanceof Number)) {
            throw new DreamRunTimeException("数值校验参数" + name + "必须是数字");
        }
        return (Number) value;
    }
}
