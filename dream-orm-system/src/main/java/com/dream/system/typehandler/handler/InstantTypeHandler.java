package com.dream.system.typehandler.handler;

import java.sql.*;
import java.time.Instant;

public class InstantTypeHandler extends BaseTypeHandler<Instant> {

    @Override
    public void setParameter(PreparedStatement ps, int index, Instant parameter, int jdbcType) throws SQLException {
        ps.setTimestamp(index, Timestamp.from(parameter));
    }

    @Override
    public int getNullType() {
        return Types.TIMESTAMP;
    }

    @Override
    public Instant getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(index);
        if (timestamp == null || rs.wasNull()) {
            return null;
        } else {
            return timestamp.toInstant();
        }
    }

    @Override
    public Instant getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        if (timestamp == null || rs.wasNull()) {
            return null;
        } else {
            return timestamp.toInstant();
        }
    }
}
