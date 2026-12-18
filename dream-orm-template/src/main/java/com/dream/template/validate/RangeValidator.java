package com.dream.template.validate;


import java.util.Map;

/**
 * 数值范围校验器，验证任意 Number 实现是否落在允许的最小值和最大值之间。
 */
public class RangeValidator implements Validator<Number> {
    @Override
    public String validate(Number value, Map<String, Object> paramMap) {
        if (value != null) {
            Number min = NumberValidatorSupport.requireNumber(paramMap.get("min"), "min");
            Number max = NumberValidatorSupport.requireNumber(paramMap.get("max"), "max");
            if (NumberValidatorSupport.compare(value, min) < 0
                    || NumberValidatorSupport.compare(value, max) > 0) {
                return (String) paramMap.get("msg");
            }
        }
        return null;
    }
}
