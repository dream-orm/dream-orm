package com.dream.tests.mate;

import com.dream.antlr.config.Assist;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToMySQL;
import com.dream.mate.dynamic.inject.DynamicHandler;
import com.dream.mate.dynamic.inject.DynamicInject;
import com.dream.mate.dynamic.invoker.DynamicGetInvoker;
import com.dream.mate.dynamic.invoker.DynamicInvoker;
import com.dream.mate.logic.bean.LogicField;
import com.dream.mate.logic.inject.LogicHandler;
import com.dream.mate.logic.inject.LogicInject;
import com.dream.mate.logic.invoker.LogicInvoker;
import com.dream.mate.tenant.inject.TenantHandler;
import com.dream.mate.tenant.inject.TenantInject;
import com.dream.mate.tenant.invoker.TenantGetInvoker;
import com.dream.mate.tenant.invoker.TenantInjectInvoker;
import com.dream.mate.transform.inject.InterceptTransformHandler;
import com.dream.mate.transform.inject.TransformInject;
import com.dream.mate.transform.invoker.TransformInvoker;
import com.dream.mate.version.inject.VersionHandler;
import com.dream.mate.version.inject.VersionInject;
import com.dream.mate.version.invoker.CurVersionGetInvoker;
import com.dream.mate.version.invoker.NextVersionGetInvoker;
import com.dream.mate.version.invoker.VersionInvoker;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.ForEachInvoker;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.system.antlr.invoker.RepInvoker;
import com.dream.system.config.Configuration;
import com.dream.system.config.MethodInfo;
import com.dream.system.inject.Inject;
import com.dream.system.table.factory.DefaultTableFactory;
import com.dream.util.common.ObjectWrapper;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MateSqlPipelineTest {

    @Test
    void tenantPipelineFiltersMainAndJoinedTables() throws Exception {
        TenantHandler handler = new TenantHandler() {
            @Override
            public boolean isTenant(MethodInfo methodInfo, String table) {
                return true;
            }

            @Override
            public Object getTenantObject() {
                return 7;
            }
        };

        String sql = render(
                "SELECT `a`.`id`,`p`.`name` FROM `account` `a` "
                        + "LEFT JOIN `profile` `p` ON `a`.`id`=`p`.`account_id` "
                        + "WHERE `a`.`name`='Alice'",
                new TenantInject(handler),
                Arrays.asList(TenantInjectInvoker.FUNCTION, TenantGetInvoker.FUNCTION)
        );

        assertTrue(sql.contains("`a`.`tenant_id`=7"), sql);
        assertTrue(sql.contains("`p`.`tenant_id`=7"), sql);
        assertTrue(sql.contains("`a`.`name`='Alice'"), sql);
        assertTrue(sql.indexOf("`p`.`tenant_id`") > sql.indexOf("LEFT JOIN"), sql);
    }

    @Test
    void tenantPipelineInjectsInsertUpdateAndDeleteStatements() throws Exception {
        TenantHandler handler = tenantHandler(12);
        String insert = withTenant("INSERT INTO `account`(`name`,`age`)VALUES(?,?)",
                handler);
        String update = withTenant("UPDATE `account` SET `name`=? WHERE `id`=?", handler);
        String delete = withTenant("DELETE FROM `account` WHERE `id`=?", handler);

        assertTrue(insert.contains("`tenant_id`"));
        assertTrue(insert.endsWith("VALUES(?,?,12)"));
        assertTrue(update.contains("`tenant_id`=12"));
        assertTrue(update.contains("WHERE"));
        assertTrue(delete.contains("`tenant_id`=12"));
        assertTrue(delete.contains("WHERE"));
    }

    @Test
    void tenantUpdateAndDeleteWrapOrConditionsBeforeAppending() throws Exception {
        TenantHandler handler = tenantHandler(99);

        String update = withTenant(
                "UPDATE `account` SET `name`=? WHERE `a`=? OR `b`=?",
                handler
        );
        String delete = withTenant(
                "DELETE FROM `account` WHERE `a`=? OR `b`=?",
                handler
        );

        assertTrue(update.contains("WHERE (`a`=? OR `b`=?) AND `tenant_id`=99"));
        assertTrue(delete.contains("WHERE (`a`=? OR `b`=?) AND `tenant_id`=99"));
    }

    @Test
    void tenantInsertDoesNotDuplicateAnExplicitTenantColumn() throws Exception {
        String sql = withTenant(
                "INSERT INTO `account`(`name`,`tenant_id`)VALUES(?,?)",
                tenantHandler(5)
        );

        assertEquals("INSERT  INTO `account`(`name`,`tenant_id`)VALUES(?,?)", sql);
    }

    @Test
    void logicQueryAddsNormalRowsToMainAndJoinedQueries() throws Exception {
        LogicHandler handler = logicHandler(true);
        String sql = render(
                "SELECT `a`.`id` FROM `account` `a` "
                        + "LEFT JOIN `profile` `p` ON `a`.`id`=`p`.`account_id` "
                        + "WHERE `a`.`name`='Alice'",
                new LogicInject(handler),
                Collections.singletonList(LogicInvoker.FUNCTION)
        );

        assertTrue(sql.contains("`a`.`del_flag`=0"), sql);
        assertTrue(sql.contains("`p`.`del_flag`=0"), sql);
        assertTrue(sql.contains("`a`.`name`='Alice'"), sql);
    }

    @Test
    void logicUpdateAndDeleteRespectDeletedRowsAndApplyLogicFields() throws Exception {
        LogicHandler handler = logicHandler(true);
        String update = render(
                "UPDATE `account` SET `name`=? WHERE `id`=?",
                new LogicInject(handler),
                Collections.singletonList(LogicInvoker.FUNCTION)
        );
        String delete = render(
                "DELETE FROM `account` WHERE `id`=?",
                new LogicInject(handler),
                Collections.singletonList(LogicInvoker.FUNCTION)
        );

        assertTrue(update.contains("`del_flag`=0"));
        assertTrue(update.contains("WHERE"));
        assertTrue(delete.startsWith("UPDATE `account` SET "));
        assertTrue(delete.contains("`del_flag`=1"));
        assertTrue(delete.contains("`updated_by`='system'"));
        assertTrue(delete.contains("`id`=?"));
        assertFalse(delete.startsWith("DELETE"));
    }

    @Test
    void logicHandlersAreNoOpsWhenTheTableIsNotLogicalDeleted() throws Exception {
        LogicHandler handler = logicHandler(false);
        String update = render(
                "UPDATE `account` SET `name`=? WHERE `id`=?",
                new LogicInject(handler),
                Collections.singletonList(LogicInvoker.FUNCTION)
        );
        String delete = render(
                "DELETE FROM `account` WHERE `id`=?",
                new LogicInject(handler),
                Collections.singletonList(LogicInvoker.FUNCTION)
        );

        assertEquals("UPDATE `account` SET `name`=? WHERE `id`=?", update);
        assertEquals("DELETE FROM `account` WHERE `id`=?", delete);
    }

    @Test
    void versionPipelineAddsAnIfMatchPredicateAndAdvancesTheColumn() throws Exception {
        VersionHandler handler = new VersionHandler() {
            @Override
            public boolean isVersion(MethodInfo methodInfo, String table) {
                return true;
            }

            @Override
            public String getCurVersion(ObjectWrapper objectWrapper) {
                return "3";
            }

            @Override
            public String getNextVersion(ObjectWrapper objectWrapper) {
                return "4";
            }

            @Override
            public String getVersionColumn() {
                return "version";
            }
        };
        List<String> functions = Arrays.asList(
                VersionInvoker.FUNCTION,
                CurVersionGetInvoker.FUNCTION,
                NextVersionGetInvoker.FUNCTION
        );

        String withColumn = render(
                "UPDATE `account` SET `name`=? , `version`=3 WHERE `id`=?",
                new VersionInject(handler),
                functions
        );
        String withoutColumn = render(
                "UPDATE `account` SET `name`=? WHERE `id`=?",
                new VersionInject(handler),
                functions
        );

        assertTrue(withColumn.contains("`version`=4"), withColumn);
        assertTrue(withColumn.contains("version=3"), withColumn);
        assertTrue(withoutColumn.contains("version=4"), withoutColumn);
        assertTrue(withoutColumn.contains("version=3"), withoutColumn);
    }

    @Test
    void dynamicTableNamesAreReplacedAcrossQueriesAndWrites() throws Exception {
        DynamicHandler handler = new DynamicHandler() {
            @Override
            public boolean isDynamic(MethodInfo methodInfo, String table) {
                return "account".equals(table);
            }

            @Override
            public String process(String table) {
                return table + "_2026";
            }
        };
        List<String> functions = Arrays.asList(DynamicInvoker.FUNCTION, DynamicGetInvoker.FUNCTION);

        String query = render(
                "SELECT `id` FROM `account` WHERE `id`=?",
                new DynamicInject(handler),
                functions
        );
        String update = render(
                "UPDATE `account` SET `name`=? WHERE `id`=?",
                new DynamicInject(handler),
                functions
        );
        String delete = render(
                "DELETE FROM `account` WHERE `id`=?",
                new DynamicInject(handler),
                functions
        );
        String insert = render(
                "INSERT INTO `account`(`name`)VALUES(?)",
                new DynamicInject(handler),
                functions
        );

        assertTrue(query.contains("FROM account_2026"));
        assertTrue(update.startsWith("UPDATE account_2026"));
        assertTrue(delete.startsWith("DELETE FROM account_2026"));
        assertTrue(insert.startsWith("INSERT  INTO account_2026"));
    }

    @Test
    void transformPipelineEscapesOnlyConfiguredLettersUnlessTheyAreDynamicSql() throws Exception {
        InterceptTransformHandler handler = new InterceptTransformHandler(
                new HashSet<>(Collections.singletonList("password"))
        );

        String transformed = render(
                "SELECT password,password_hash FROM account",
                new TransformInject(handler),
                Collections.singletonList(TransformInvoker.FUNCTION)
        );
        String dynamic = render(
                "SELECT @?(password) FROM account",
                new TransformInject(handler),
                Collections.singletonList(MarkInvoker.FUNCTION)
        );

        assertEquals("SELECT `password`,password_hash FROM account", transformed);
        assertEquals("SELECT ? FROM account", dynamic);
        assertFalse(handler.intercept("name", Collections.emptyList()));
        assertTrue(handler.intercept("password", Collections.emptyList()));
        assertFalse(handler.intercept("password", Collections.singletonList(new RepInvoker())));
        assertFalse(handler.intercept("password", Collections.singletonList(new ForEachInvoker())));
    }

    private String withTenant(String sql, TenantHandler handler) throws Exception {
        return render(sql, new TenantInject(handler), Arrays.asList(
                TenantInjectInvoker.FUNCTION,
                TenantGetInvoker.FUNCTION
        ));
    }

    private TenantHandler tenantHandler(final Object value) {
        return new TenantHandler() {
            @Override
            public boolean isTenant(MethodInfo methodInfo, String table) {
                return true;
            }

            @Override
            public Object getTenantObject() {
                return value;
            }
        };
    }

    private LogicHandler logicHandler(final boolean enabled) {
        return new LogicHandler() {
            @Override
            public boolean isLogic(MethodInfo methodInfo, String table) {
                return enabled;
            }

            @Override
            public List<LogicField> logicFields(MethodInfo methodInfo, String table) {
                return Collections.singletonList(new LogicField("updated_by", "'system'"));
            }

            @Override
            public String getLogicColumn(String table) {
                return "del_flag";
            }
        };
    }

    private String render(String sourceSql, Inject inject, List<String> functions) throws Exception {
        PackageStatement statement = parse(sourceSql);
        Configuration configuration = new Configuration();
        configuration.setInvokerFactory(new DefaultInvokerFactory());
        configuration.setTableFactory(new DefaultTableFactory());
        MethodInfo methodInfo = new MethodInfo()
                .setConfiguration(configuration)
                .setStatement(statement)
                .setSql(sourceSql);
        inject.inject(methodInfo);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(MethodInfo.class, methodInfo);
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(new HashMap<>()));
        custom.put(PackageStatement.class, statement);
        return new ToMySQL().toStr(
                statement,
                new Assist(configuration.getInvokerFactory(), custom),
                null
        );
    }

    private PackageStatement parse(String sql) throws Exception {
        return (PackageStatement) new PackageExpr(new ExprReader(sql), null).expr();
    }
}
