package com.dream.system.typehandler.handler;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

/**
 * TypeHandler 公共骨架。
 * 为参数绑定统一处理 null 值与 JDBC 空类型，子类负责非空参数的写入及结果读取时的对应转换。
 */
public abstract class BaseTypeHandler<T> implements TypeHandler<T> {
    @Override
    public void setParam(PreparedStatement ps, int index, T parameter, int jdbcType) throws SQLException {
        if (parameter == null) {
            if (jdbcType == Types.NULL) {
                jdbcType = getNullType();
            }
            ps.setNull(index, jdbcType);
        } else {
            setParameter(ps, index, parameter, jdbcType);
        }
    }

    public abstract void setParameter(PreparedStatement ps, int index, T parameter, int jdbcType) throws SQLException;

    protected abstract int getNullType();
}
