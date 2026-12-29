package com.dream.system.typehandler.handler;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * BigInteger 类型处理器。
 * 通过 BigDecimal 与数据库数值交换，并要求转换过程没有小数部分以避免静默精度损失。
 */
public class BigIntegerTypeHandler extends BaseTypeHandler<BigInteger> {
    @Override
    public void setParameter(PreparedStatement ps, int index, BigInteger parameter, int jdbcType) throws SQLException {
        ps.setBigDecimal(index, new BigDecimal(parameter));
    }

    @Override
    public BigInteger getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        return convert(rs.getBigDecimal(index), rs.wasNull());
    }

    @Override
    public BigInteger getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        return convert(rs.getBigDecimal(column), rs.wasNull());
    }

    @Override
    public int getNullType() {
        return Types.NUMERIC;
    }

    private BigInteger convert(BigDecimal value, boolean wasNull) throws SQLException {
        if (value == null || wasNull) {
            return null;
        }
        try {
            // 带小数的数据库值不能静默截断，否则会丢失精度。
            return value.toBigIntegerExact();
        } catch (ArithmeticException exception) {
            throw new SQLException("数据库数值" + value + "无法无损转换为 BigInteger", exception);
        }
    }
}
