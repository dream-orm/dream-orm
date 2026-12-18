package com.dream.template.validate;


import java.util.Map;

/**
 * 最大值校验器，要求数值不大于声明上界。
 */
public class MaxValidator implements Validator<Number> {
    @Override
    public String validate(Number value, Map<String, Object> paramMap) {
        if (value != null) {
            Number max = NumberValidatorSupport.requireNumber(paramMap.get("value"), "value");
            if (NumberValidatorSupport.compare(value, max) > 0) {
                return (String) paramMap.get("msg");
            }
        }
        return null;
    }
}
