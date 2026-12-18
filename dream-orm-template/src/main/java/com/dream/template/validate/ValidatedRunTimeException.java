package com.dream.template.validate;

import com.dream.util.exception.DreamRunTimeException;

/**
 * 模板参数校验失败异常。
 * 表示实体字段未满足 {@code Validator} 约束，用于和数据库执行异常区分。
 */
public class ValidatedRunTimeException extends DreamRunTimeException {
    public ValidatedRunTimeException(String msg) {
        super(msg);
    }
}
