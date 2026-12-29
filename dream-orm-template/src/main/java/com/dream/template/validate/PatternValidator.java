package com.dream.template.validate;


import java.util.Map;
import java.util.regex.Pattern;

/**
 * 正则校验器，使用声明式正则表达式验证字符串格式。
 */
public class PatternValidator implements Validator<String> {
    @Override
    public String validate(String value, Map<String, Object> paramMap) {
        if (value != null) {
            String regex = (String) paramMap.get("regex");
            if (!Pattern.compile(regex).matcher(value).matches()) {
                return (String) paramMap.get("msg");
            }
        }
        return null;
    }
}
