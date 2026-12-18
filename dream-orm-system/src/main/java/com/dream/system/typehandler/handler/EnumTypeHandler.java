package com.dream.system.typehandler.handler;

import com.dream.util.common.ObjectUtil;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Java 枚举类型处理器。
 * 以枚举名称读写文本列，去除数据库字符补齐空白，并在值非法时转换为明确的 SQLException。
 */
public class EnumTypeHandler<T extends Enum<T>> extends BaseTypeHandler<T> {
    private Class<T> enumType;

    public EnumTypeHandler(Class<T> enumType) {
        this.enumType = enumType;
    }

    @Override
    public void setParameter(PreparedStatement ps, int index, T parameter, int jdbcType) throws SQLException {
        ps.setString(index, parameter.name());
    }

    @Override
    protected int getNullType() {
        return Types.VARCHAR;
    }

    @Override
    public T getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        return valueOf(rs.getString(index));
    }

    @Override
    public T getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        return valueOf(rs.getString(column));
    }

    private T valueOf(String value) throws SQLException {
        if (ObjectUtil.isNull(value)) {
            return null;
        }
        String enumName = value.trim();
        try {
            return Enum.valueOf(enumType, enumName);
        } catch (IllegalArgumentException exception) {
            throw new SQLException(
                    "无法将“" + value + "”转换为枚举"
                            + enumType.getName(),
                    exception
            );
        }
    }
}
