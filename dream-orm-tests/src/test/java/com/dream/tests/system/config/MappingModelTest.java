package com.dream.tests.system.config;

import com.dream.system.cache.CacheKey;
import com.dream.system.config.*;
import com.dream.system.typehandler.handler.TypeHandler;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MappingModelTest {

    @Test
    void methodInfoStoresConfigurationActionsTypesAndBuiltValues() {
        Configuration configuration = new Configuration();
        MethodInfo methodInfo = new MethodInfo()
                .setConfiguration(configuration)
                .setId("mapper.select")
                .setRowType(List.class)
                .setColType(String.class)
                .setColumnNames(new String[]{"id", "name"})
                .setSql("select id,name from account")
                .setTimeOut(30)
                .setPage("query")
                .setMethodParamList(new MethodParam[]{new MethodParam("id", Long.class)});

        assertSame(configuration, methodInfo.getConfiguration());
        assertEquals("mapper.select", methodInfo.getId());
        assertSame(List.class, methodInfo.getRowType());
        assertSame(String.class, methodInfo.getColType());
        assertEquals(2, methodInfo.getColumnNames().length);
        assertEquals("select id,name from account", methodInfo.getSql());
        assertEquals(30, methodInfo.getTimeOut());
        assertEquals("query", methodInfo.getPage());
        assertEquals("id", methodInfo.getMethodParamList()[0].getParamName());

        methodInfo.set(Integer.class, 42);
        assertEquals(Integer.valueOf(42), methodInfo.get(Integer.class));
        assertNull(methodInfo.get(String.class));
    }

    @Test
    void mapsEachParameterThroughItsTypeHandler() throws Exception {
        final Object[] call = new Object[4];
        TypeHandler<String> handler = new TestTypeHandler<String>() {
            @Override
            public void setParameter(java.sql.PreparedStatement ps, int index, String parameter, int jdbcType) {
                call[0] = ps;
                call[1] = index;
                call[2] = parameter;
                call[3] = jdbcType;
            }
        };
        java.sql.PreparedStatement statement = (java.sql.PreparedStatement) java.lang.reflect.Proxy
                .newProxyInstance(
                        java.sql.PreparedStatement.class.getClassLoader(),
                        new Class[]{java.sql.PreparedStatement.class},
                        (proxy, method, args) -> null
                );
        MappedParam parameter = new MappedParam()
                .setTypeHandler(handler)
                .setParamValue("dream")
                .setJdbcType(java.sql.Types.VARCHAR);

        parameter.setParam(statement, 3);

        assertSame(statement, call[0]);
        assertEquals(3, call[1]);
        assertEquals("dream", call[2]);
        assertEquals(java.sql.Types.VARCHAR, call[3]);
    }

    @Test
    void statementBuilderDerivesAnIndependentCacheKeyAndStoresEnvironmentValues() {
        CacheKey methodKey = new CacheKey();
        methodKey.update("method");
        MethodInfo methodInfo = new MethodInfo().setMethodKey(methodKey);
        MappedParam parameter = new MappedParam().setParamValue("dream");

        MappedStatement statement = new MappedStatement.Builder()
                .methodInfo(methodInfo)
                .command(Command.QUERY)
                .sql("select * from account")
                .arg("request")
                .tableSet(Collections.singleton("account"))
                .mappedParamList(Collections.singletonList(parameter))
                .build();
        statement.put("tenant", 7);

        assertEquals(Command.QUERY, statement.getCommand());
        assertEquals("select * from account", statement.getSql());
        assertEquals("request", statement.getArg());
        assertEquals("account", statement.getTableSet().iterator().next());
        assertNull(statement.get("missing"));
        assertEquals(7, statement.get("tenant"));
        CacheKey uniqueKey = statement.getUniqueKey();
        CacheKey equivalent = new CacheKey();
        equivalent.update("method");
        equivalent.update("dream");
        assertEquals(equivalent, uniqueKey);
        assertEquals(1, methodKey.toString().split(":").length - 2);
    }

    @Test
    void statementBuilderLeavesCacheDisabledWhenNoMethodKeyExists() {
        MappedStatement statement = new MappedStatement.Builder()
                .methodInfo(new MethodInfo())
                .command(Command.UPDATE)
                .sql("update account set name=?")
                .build();

        assertNull(statement.getUniqueKey());
    }

    @Test
    void batchStatementExposesBatchesAndAggregatesChildren() {
        List<MappedStatement> children = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            children.add(statement("value-" + i, Set.class.cast(Collections.singleton("account")), i));
        }
        BatchMappedStatement batch = new BatchMappedStatement(children);
        batch.setBatchSize(2);

        List<Integer> sizes = new ArrayList<>();
        while (batch.hasNext()) {
            BatchMappedStatement current = batch.next();
            sizes.add(current.getMappedStatementList().size());
        }

        assertEquals(Arrays.asList(2, 2, 1), sizes);
        assertEquals(Command.BATCH, batch.getCommand());
        assertSame(List.class, batch.getRowType());
        assertSame(Object.class, batch.getColType());
        assertEquals("select * from account", batch.getSql());
        assertEquals("account", batch.getTableSet().iterator().next());
        assertEquals(5, ((List) batch.getArg()).size());
        assertEquals(5, batch.getMappedParamList().size());
        assertEquals(5, batch.getAllMappedStatementList().size());
    }

    @Test
    void nonPositiveBatchSizeMeansOneBatch() {
        List<MappedStatement> children = new ArrayList<>();
        children.add(statement("one", Collections.singleton("account"), 1));
        children.add(statement("two", Collections.singleton("account"), 2));
        BatchMappedStatement batch = new BatchMappedStatement(children);

        batch.setBatchSize(0);
        batch.next();

        assertEquals(2, batch.getMappedStatementList().size());
        assertFalse(batch.hasNext());
        assertTrue(batch.getMappedParamList().size() == 2);
    }

    @Test
    void pageCalculatesOffsetsAndKeepsMutableValues() {
        Page<String> page = new Page<>();
        assertEquals(1, page.getPageNum());
        assertEquals(Integer.MAX_VALUE, page.getPageSize());
        assertEquals(0L, page.getStartRow());

        Page<String> explicit = new Page<>(3, 20, 100);
        explicit.setRows(Arrays.asList("a", "b"));
        explicit.setPageNum(4);
        explicit.setTotal(120);

        assertEquals(4, explicit.getPageNum());
        assertEquals(20, explicit.getPageSize());
        assertEquals(120, explicit.getTotal());
        assertEquals(2, explicit.getRows().size());
        assertEquals(60L, explicit.getStartRow());
        assertEquals("id", new MethodParam("id", Long.class).getParamName());
    }

    private MappedStatement statement(String arg, Set<String> tables, Object param) {
        MethodInfo methodInfo = new MethodInfo().setMethodKey(new CacheKey());
        return new MappedStatement.Builder()
                .methodInfo(methodInfo)
                .command(Command.QUERY)
                .sql("select * from account")
                .arg(arg)
                .tableSet(tables)
                .mappedParamList(Collections.singletonList(new MappedParam().setParamValue(param)))
                .build();
    }

    private abstract static class TestTypeHandler<T> implements TypeHandler<T> {
        @Override
        public void setParam(java.sql.PreparedStatement ps, int index, T parameter, int jdbcType)
                throws java.sql.SQLException {
            if (parameter == null) {
                ps.setNull(index, jdbcType);
            } else {
                setParameter(ps, index, parameter, jdbcType);
            }
        }

        protected abstract void setParameter(
                java.sql.PreparedStatement ps,
                int index,
                T parameter,
                int jdbcType
        );

        @Override
        public T getResult(java.sql.ResultSet rs, int index, int jdbcType) {
            return null;
        }

        @Override
        public T getResult(java.sql.ResultSet rs, String column, int jdbcType) {
            return null;
        }
    }
}
