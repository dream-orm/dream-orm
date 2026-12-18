package com.dream.system.typehandler.handler;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Character 类型处理器。
 * 以单字符文本读写，空白字符串或数据库 NULL 返回 null。
 */
public class CharacterTypeHandler extends BaseTypeHandler<Character> {
    @Override
    public void setParameter(PreparedStatement ps, int index, Character parameter, int jdbcType) throws SQLException {
        ps.setString(index, String.valueOf(parameter));
    }

    @Override
    public Character getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        return toCharacter(rs.getString(index), rs.wasNull());
    }

    @Override
    public Character getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        return toCharacter(rs.getString(column), rs.wasNull());
    }

    @Override
    public int getNullType() {
        return Types.CHAR;
    }

    private Character toCharacter(String value, boolean wasNull) {
        // JDBC 的空字符串不能当作字符 '\0' 返回。
        if (value == null || wasNull || value.isEmpty()) {
            return null;
        }
        return value.charAt(0);
    }
}
