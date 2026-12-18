package com.dream.template.validate;


import java.util.Map;

/**
 * 非空白字符串校验器，拒绝 null、空串和仅含空白的输入。
 */
public class NotBlankValidator implements Validator<String> {
    @Override
    public String validate(String value, Map<String, Object> paramMap) {
        if (value == null || value.trim().length() == 0) {
            return (String) paramMap.get("msg");
        }
        return null;
    }
}
