package com.dream.tests.system.dialect;

import com.dream.antlr.factory.DefaultMyFunctionFactory;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToMySQL;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.compile.DefaultCompileFactory;
import com.dream.system.config.*;
import com.dream.system.dialect.DefaultDialectFactory;
import com.dream.system.inject.factory.DefaultInjectFactory;
import com.dream.system.table.factory.DefaultTableFactory;
import com.dream.system.typehandler.factory.DefaultTypeHandlerFactory;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DialectCompilationTest {
    private final Configuration configuration = new Configuration();
    private final DefaultDialectFactory dialect = configureDialect();

    @Test
    void compilesSqlOnceAndBindsFreshValuesFromEveryStaticExecution() throws Exception {
        DefaultDialectFactory dialect = dialect();
        MethodInfo methodInfo = methodInfo("select `id`,`name` from `account` "
                + "where `id`=@?(id) and `name`=@?(name)");
        Map<String, Object> firstArgs = new HashMap<>();
        firstArgs.put("id", 1);
        firstArgs.put("name", "first");

        MappedStatement first = dialect.compile(methodInfo, firstArgs);
        MappedStatement second = dialect.compile(methodInfo, args(2, "second"));

        assertSame(Compile.ANTLR_COMPILED, methodInfo.getCompile());
        assertEquals(Command.QUERY, first.getCommand());
        assertEquals("SELECT `id`,`name` FROM `account` "
                + "WHERE `id`=? AND `name`=?", first.getSql());
        assertEquals("account", first.getTableSet().iterator().next());
        assertNotNull(first.getUniqueKey());
        assertEquals("first", first.getMappedParamList().get(1).getParamValue());
        assertEquals("second", second.getMappedParamList().get(1).getParamValue());
        assertEquals(2, second.getMappedParamList().get(0).getParamValue());
    }

    @Test
    void mapsRepeatedNamedParametersIndependently() throws Exception {
        DefaultDialectFactory dialect = dialect();
        MethodInfo methodInfo = methodInfo(
                "select `id` from `account` where `id`=@?(id) or `parent_id`=@?(id)"
        );
        Map<String, Object> args = new HashMap<>();
        args.put("id", 7);

        MappedStatement statement = dialect.compile(methodInfo, args);

        assertEquals(2, statement.getMappedParamList().size());
        for (MappedParam param : statement.getMappedParamList()) {
            assertEquals("id", param.getParamName());
            assertEquals(7, param.getParamValue());
        }
    }

    @Test
    void wrapsCompilationErrorsWithMethodAndSqlContext() {
        DefaultDialectFactory dialect = dialect();
        MethodInfo methodInfo = methodInfo("select from");

        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> dialect.compile(methodInfo, new HashMap<>())
        );

        assertTrue(exception.getMessage().contains("编译方法bad"));
        assertTrue(exception.getMessage().contains("sql:select from"));
    }

    @Test
    void compileFactoryCanBeUsedDirectlyByCallers() throws Exception {
        DefaultCompileFactory factory = new DefaultCompileFactory();
        factory.setMyFunctionFactory(new DefaultMyFunctionFactory());

        PackageStatement statement = factory.compile("select 1");

        assertNotNull(statement);
        assertEquals("SELECT 1", new ToMySQL().toStr(statement, null, null));
    }

    private DefaultDialectFactory dialect() {
        return dialect;
    }

    private DefaultDialectFactory configureDialect() {
        configuration.setTableFactory(new DefaultTableFactory());
        configuration.setTypeHandlerFactory(new DefaultTypeHandlerFactory());
        configuration.setInvokerFactory(new DefaultInvokerFactory());
        configuration.setInjectFactory(new DefaultInjectFactory());
        DefaultCompileFactory compileFactory = new DefaultCompileFactory();
        compileFactory.setMyFunctionFactory(new DefaultMyFunctionFactory());
        configuration.setCompileFactory(compileFactory);
        DefaultDialectFactory dialect = new DefaultDialectFactory();
        dialect.setToSQL(new ToMySQL());
        configuration.setDialectFactory(dialect);
        return dialect;
    }

    private MethodInfo methodInfo(String sql) {
        return new MethodInfo()
                .setConfiguration(configuration)
                .setId("bad")
                .setRowType(java.util.List.class)
                .setColType(String.class)
                .setSql(sql);
    }

    private Map<String, Object> args(int id, String name) {
        Map<String, Object> args = new HashMap<>();
        args.put("id", id);
        args.put("name", name);
        return args;
    }
}
