package com.dream.template.validate;


import java.util.Map;

/**
 * 空值校验器，要求被校验对象必须为 null。
 */
public class NullValidator implements Validator<Object> {
    @Override
    public String validate(Object value, Map<String, Object> paramMap) {
        if (value != null) {
            return (String) paramMap.get("msg");
        }
        return null;
    }
}
