package com.dream.tests.system.resultsethandler;

import com.dream.system.config.Command;
import com.dream.system.config.Configuration;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.system.core.resultsethandler.SimpleResultSetHandler;
import com.dream.system.typehandler.factory.DefaultTypeHandlerFactory;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 简单结果集映射缓存测试。
 */
class SimpleResultSetHandlerTest {

    @Test
    void reusesColumnMappingAcrossExecutionsOfTheSameMethod()
            throws Exception {
        Configuration configuration = new Configuration();
        configuration.setTypeHandlerFactory(
                new DefaultTypeHandlerFactory()
        );
        MethodInfo methodInfo = new MethodInfo()
                .setConfiguration(configuration)
                .setId("simpleQuery")
                .setRowType(ArrayList.class)
                .setColType(String.class);
        MappedStatement statement = new MappedStatement.Builder()
                .methodInfo(methodInfo)
                .command(Command.QUERY)
                .sql("select name from account")
                .tableSet(Collections.singleton("account"))
                .build();
        AtomicInteger metadataCalls = new AtomicInteger();
        SimpleResultSetHandler handler = new SimpleResultSetHandler();

        List<?> first =
                (List<?>) handler.result(resultSet(metadataCalls), statement);
        List<?> second =
                (List<?>) handler.result(resultSet(metadataCalls), statement);

        assertEquals(Collections.singletonList("dream"), first);
        assertEquals(Collections.singletonList("dream"), second);
        assertEquals(1, metadataCalls.get());
    }

    private ResultSet resultSet(AtomicInteger metadataCalls) {
        ResultSetMetaData metadata = (ResultSetMetaData) Proxy.newProxyInstance(
                ResultSetMetaData.class.getClassLoader(),
                new Class[]{ResultSetMetaData.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getColumnCount":
                            return 1;
                        case "getColumnType":
                            return Types.VARCHAR;
                        case "getColumnLabel":
                        case "getColumnName":
                            return "name";
                        default:
                            return null;
                    }
                }
        );
        AtomicBoolean next = new AtomicBoolean(true);
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class[]{ResultSet.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getMetaData":
                            metadataCalls.incrementAndGet();
                            return metadata;
                        case "next":
                            return next.getAndSet(false);
                        case "getString":
                            return "dream";
                        case "wasNull":
                            return false;
                        default:
                            return primitiveDefault(method.getReturnType());
                    }
                }
        );
    }

    private Object primitiveDefault(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }
}
