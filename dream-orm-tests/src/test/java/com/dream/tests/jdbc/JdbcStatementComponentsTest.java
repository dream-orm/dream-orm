package com.dream.tests.jdbc;

import com.dream.jdbc.core.JdbcStatementHandler;
import com.dream.jdbc.core.JdbcStatementSetter;
import com.dream.system.config.Configuration;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.system.typehandler.factory.DefaultTypeHandlerFactory;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JdbcStatementComponentsTest {

    @Test
    void bindsNonNullAndNullArgumentsByPosition() throws Exception {
        List<String> calls = new ArrayList<>();
        PreparedStatement statement = recordingStatement(calls);
        JdbcStatementSetter setter = new JdbcStatementSetter(new Object[]{42, null, "dream"});

        setter.setter(statement, mappedStatement("select * from account"));

        assertEquals(Arrays.asList(
                "setInt:1:42",
                "setNull:2:0",
                "setString:3:dream"
        ), calls);
    }

    @Test
    void noArgumentsLeavesThePreparedStatementUntouched() throws Exception {
        List<String> calls = new ArrayList<>();

        new JdbcStatementSetter(null).setter(recordingStatement(calls), mappedStatement("select 1"));
        new JdbcStatementSetter(new Object[0]).setter(recordingStatement(calls), mappedStatement("select 1"));

        assertTrue(calls.isEmpty());
    }

    @Test
    void reportsTheArgumentNumberAndSqlWhenNoTypeHandlerExists() {
        PreparedStatement statement = recordingStatement(new ArrayList<>());
        JdbcStatementSetter setter = new JdbcStatementSetter(new Object[]{42, new UnsupportedArgument()});

        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> setter.setter(statement, mappedStatement("update account set value=?"))
        );

        assertTrue(exception.getMessage().contains("绑定第2个参数失败"));
        assertTrue(exception.getMessage().contains(UnsupportedArgument.class.getName()));
        assertTrue(exception.getMessage().contains("sql=update account set value=?"));
    }

    @Test
    void statementHandlerPreparesExecutesAndDelegatesTheResult() throws Exception {
        ResultSet queryResult = (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class[]{ResultSet.class},
                (proxy, method, args) -> null
        );
        PreparedStatement statement = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if ("executeQuery".equals(method.getName())) {
                        return queryResult;
                    }
                    if ("executeUpdate".equals(method.getName())) {
                        return 3;
                    }
                    return null;
                }
        );
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class[]{Connection.class},
                (proxy, method, args) -> "prepareStatement".equals(method.getName()) ? statement : null
        );
        final int[] setterCalls = {0};
        JdbcStatementHandler handler = new JdbcStatementHandler((ps, mappedStatement) -> setterCalls[0]++);

        assertSame(statement, handler.prepare(connection, mappedStatement("select 1")));
        assertSame(queryResult, handler.query(statement, mappedStatement("select 1")));
        assertEquals(3, handler.update(statement, mappedStatement("update account")));
        assertEquals(2, setterCalls[0]);
    }

    private MappedStatement mappedStatement(String sql) {
        Configuration configuration = new Configuration();
        configuration.setTypeHandlerFactory(new DefaultTypeHandlerFactory());
        MethodInfo methodInfo = new MethodInfo().setConfiguration(configuration).setSql(sql);
        return new MappedStatement.Builder().methodInfo(methodInfo).sql(sql).build();
    }

    private PreparedStatement recordingStatement(final List<String> calls) {
        return (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class[]{PreparedStatement.class},
                (proxy, method, args) -> {
                    if (method.getName().startsWith("set")) {
                        StringBuilder call = new StringBuilder(method.getName()).append(':');
                        for (Object arg : args) {
                            call.append(arg).append(':');
                        }
                        calls.add(call.delete(call.length() - 1, call.length()).toString());
                    }
                    return null;
                }
        );
    }

    private static class UnsupportedArgument {
    }
}
