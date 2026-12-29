package com.dream.template.validate;


import java.util.Map;

/**
 * 假值校验器，非 null 的 Boolean 输入不得为 true。
 */
public class AssertFalseValidator implements Validator<Boolean> {
    @Override
    public String validate(Boolean value, Map<String, Object> paramMap) {
        if (value != null && value) {
            return (String) paramMap.get("msg");
        }
        return null;
    }
}
