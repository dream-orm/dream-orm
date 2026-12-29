package com.dream.template.validate;


import java.util.Map;

/**
 * 最小值校验器，要求数值不小于声明下界。
 */
public class MinValidator implements Validator<Number> {
    @Override
    public String validate(Number value, Map<String, Object> paramMap) {
        if (value != null) {
            Number min = NumberValidatorSupport.requireNumber(paramMap.get("value"), "value");
            if (NumberValidatorSupport.compare(value, min) < 0) {
                return (String) paramMap.get("msg");
            }
        }
        return null;
    }
}
