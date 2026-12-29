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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class DialectCompilationTest {
    private final Configuration configuration = new Configuration();
    private final DefaultDialectFactory dialect = configureDialect();

    @Test
    void compilesSqlOnceAndBindsFreshValuesFromEveryStaticExecution() throws Exception {
        DefaultDialectFactory dialect = dialect();
        MethodInfo methodInfo = methodInfo("select `id`,`name` from `account` "
                + "where `id`=@arg(id) and `name`=@arg(name)");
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
                "select `id` from `account` where `id`=@arg(id) or `parent_id`=@arg(id)"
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
    void rendersDynamicSqlConcurrentlyWithoutSharingMutableAstState()
            throws Exception {
        DefaultDialectFactory dialect = dialect();
        MethodInfo methodInfo = methodInfo(
                "select `id` from `account` "
                        + "where `id` in (@foreach(ids))"
        );
        ExecutorService executor = Executors.newFixedThreadPool(6);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (int thread = 0; thread < 6; thread++) {
                final int threadIndex = thread;
                futures.add(executor.submit(() -> {
                    start.await();
                    for (int run = 0; run < 20; run++) {
                        List<Integer> ids = new ArrayList<>();
                        int size = (threadIndex + run) % 4 + 1;
                        for (int i = 0; i < size; i++) {
                            ids.add(threadIndex * 100 + run * 10 + i);
                        }
                        Map<String, Object> args = new HashMap<>();
                        args.put("ids", ids);

                        MappedStatement statement =
                                dialect.compile(methodInfo, args);

                        assertEquals(
                                size,
                                statement.getMappedParamList().size()
                        );
                        assertEquals(
                                size,
                                questionMarkCount(statement.getSql())
                        );
                        for (int i = 0; i < size; i++) {
                            assertEquals(
                                    ids.get(i),
                                    statement.getMappedParamList()
                                            .get(i)
                                            .getParamValue()
                            );
                        }
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        } finally {
            executor.shutdownNow();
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

    @Test
    void classifiesDdlCommandsAndRegistersAffectedTables() throws Exception {
        MappedStatement copy = compileDdl(
                "CREATE TABLE `account_copy` LIKE `account`"
        );
        assertEquals(Command.CREATE, copy.getCommand());
        assertTrue(copy.getTableSet().contains("account_copy"));

        MappedStatement createAsSelect = compileDdl(
                "CREATE TABLE `active_account` AS "
                        + "SELECT * FROM `account`"
        );
        assertEquals(Command.CREATE, createAsSelect.getCommand());
        assertTrue(createAsSelect.getTableSet().contains("active_account"));
        assertTrue(createAsSelect.getTableSet().contains("account"));

        MappedStatement rename = compileDdl(
                "RENAME TABLE `account` TO `account_v2`"
        );
        assertEquals(Command.RENAME, rename.getCommand());
        assertTrue(rename.getTableSet().contains("account"));
        assertTrue(rename.getTableSet().contains("account_v2"));

        MappedStatement renameIndex = compileDdl(
                "ALTER TABLE `account` RENAME INDEX `idx_old` TO `idx_new`"
        );
        assertEquals(Command.ALTER, renameIndex.getCommand());
        assertTrue(renameIndex.getTableSet().contains("account"));

        MappedStatement createView = compileDdl(
                "CREATE VIEW `account_view` AS SELECT * FROM `account`"
        );
        assertEquals(Command.CREATE, createView.getCommand());
        assertTrue(createView.getTableSet().contains("account_view"));
        assertTrue(createView.getTableSet().contains("account"));

        MappedStatement alterView = compileDdl(
                "ALTER VIEW `account_view` AS SELECT * FROM `account`"
        );
        assertEquals(Command.ALTER, alterView.getCommand());
        assertTrue(alterView.getTableSet().contains("account_view"));

        MappedStatement dropViews = compileDdl(
                "DROP VIEW `account_view`,`account_view2`"
        );
        assertEquals(Command.DROP, dropViews.getCommand());
        assertTrue(dropViews.getTableSet().contains("account_view"));
        assertTrue(dropViews.getTableSet().contains("account_view2"));

        MappedStatement alterDatabase = compileDdl(
                "ALTER DATABASE `demo` CHARACTER SET utf8mb4"
        );
        assertEquals(Command.ALTER, alterDatabase.getCommand());
        assertTrue(alterDatabase.getTableSet().isEmpty());
    }

    private MappedStatement compileDdl(String sql) throws Exception {
        return dialect.compile(methodInfo(sql), new HashMap<>());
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

    private int questionMarkCount(String sql) {
        int count = 0;
        for (int i = 0; i < sql.length(); i++) {
            if (sql.charAt(i) == '?') {
                count++;
            }
        }
        return count;
    }
}
