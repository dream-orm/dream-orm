package com.dream.template.validate;


import java.util.Map;

/**
 * 非空校验器，拒绝值为 null 的对象。
 */
public class NotNullValidator implements Validator<Object> {
    @Override
    public String validate(Object value, Map<String, Object> paramMap) {
        if (value == null) {
            return (String) paramMap.get("msg");
        }
        return null;
    }
}
