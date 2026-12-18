package com.dream.tests.mate;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToMySQL;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.dynamic.inject.DynamicHandler;
import com.dream.mate.dynamic.inject.DynamicInject;
import com.dream.mate.dynamic.invoker.DynamicGetInvoker;
import com.dream.mate.dynamic.invoker.DynamicInvoker;
import com.dream.mate.logic.bean.LogicField;
import com.dream.mate.logic.inject.LogicHandler;
import com.dream.mate.logic.inject.LogicInject;
import com.dream.mate.logic.invoker.LogicInvoker;
import com.dream.mate.permission.inject.PermissionHandler;
import com.dream.mate.permission.inject.PermissionInject;
import com.dream.mate.permission.invoker.PermissionGetInvoker;
import com.dream.mate.permission.invoker.PermissionInjectInvoker;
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
import com.dream.system.inject.factory.DefaultInjectFactory;
import com.dream.system.table.factory.DefaultTableFactory;
import com.dream.util.common.ObjectWrapper;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Mate SQL 改写管线测试。
 * 验证动态表名、逻辑删除、租户和乐观锁处理器在复杂 DML 上的组合行为。
 */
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
    void tenantPipelineFiltersCommaAndCrossJoinedQueries() throws Exception {
        TenantHandler handler = tenantHandler(7);

        String commaJoin = withTenant(
                "SELECT `a`.`id`,`p`.`name` FROM `account` `a`,"
                        + "`profile` `p` WHERE `a`.`id`=`p`.`account_id`",
                handler
        );
        assertTrue(commaJoin.contains("`a`.`id`=`p`.`account_id`"), commaJoin);
        assertTrue(commaJoin.contains("`a`.`tenant_id`=7"), commaJoin);
        assertTrue(commaJoin.contains("`p`.`tenant_id`=7"), commaJoin);

        String crossJoin = withTenant(
                "SELECT `a`.`id` FROM `account` `a` "
                        + "CROSS JOIN `profile` `p`",
                handler
        );
        assertTrue(
                crossJoin.contains(
                        "WHERE `a`.`tenant_id`=7 AND `p`.`tenant_id`=7"
                ),
                crossJoin
        );
        assertFalse(
                crossJoin.contains("CROSS JOIN `profile` `p` ON"),
                crossJoin
        );

        String groupedJoin = withTenant(
                "SELECT `a`.`id` FROM `account` `a` "
                        + "JOIN `profile` `p` ON "
                        + "`a`.`id`=`p`.`account_id` OR `a`.`parent_id`=`p`.`id`",
                handler
        );
        assertTrue(
                groupedJoin.contains(
                        "ON (`a`.`id`=`p`.`account_id` "
                                + "OR `a`.`parent_id`=`p`.`id`) "
                                + "AND `p`.`tenant_id`=7"
                ),
                groupedJoin
        );
    }

    @Test
    void governanceRejectsJoinsWithoutOnCondition() {
        TenantHandler handler = tenantHandler(7);

        AntlrException natural = assertThrows(
                AntlrException.class,
                () -> withTenant(
                        "SELECT * FROM `account` `a` "
                                + "NATURAL JOIN `profile` `p`",
                        handler
                )
        );
        assertTrue(natural.getMessage().contains("NATURAL JOIN和JOIN USING"));

        assertThrows(
                AntlrException.class,
                () -> withTenant(
                        "SELECT * FROM `account` `a` "
                                + "JOIN `profile` `p` USING (`account_id`)",
                        handler
                )
        );
    }

    @Test
    void tenantPipelineSupportsInsertSelectAndUnionBranches() throws Exception {
        TenantHandler handler = tenantHandler(12);

        String insertSelect = withTenant(
                "INSERT INTO `account`(`name`) "
                        + "SELECT `name` FROM `source` WHERE `active`=1",
                handler
        );
        assertTrue(
                insertSelect.contains("`name`,`tenant_id`"),
                insertSelect
        );
        assertTrue(
                insertSelect.contains("SELECT `name`,12 FROM `source`"),
                insertSelect
        );
        assertTrue(
                insertSelect.contains("`source`.`tenant_id`=12"),
                insertSelect
        );

        String unionInsert = withTenant(
                "INSERT INTO `account`(`name`) "
                        + "SELECT `name` FROM `source_one` "
                        + "UNION ALL "
                        + "SELECT `name` FROM `source_two`",
                handler
        );
        assertTrue(
                unionInsert.contains(
                        "SELECT `name`,12 FROM `source_one`"
                ),
                unionInsert
        );
        assertTrue(
                unionInsert.contains(
                        "SELECT `name`,12 FROM `source_two`"
                ),
                unionInsert
        );
    }

    @Test
    void tenantInsertRejectsUnsafeSelectShapes() {
        TenantHandler handler = tenantHandler(12);

        assertThrows(
                AntlrException.class,
                () -> withTenant(
                        "INSERT INTO `account` "
                                + "SELECT `name` FROM `source`",
                        handler
                )
        );
        assertThrows(
                AntlrException.class,
                () -> withTenant(
                        "INSERT INTO `account`(`name`) "
                                + "SELECT * FROM `source`",
                        handler
                )
        );
        assertThrows(
                AntlrException.class,
                () -> withTenant(
                        "INSERT INTO `account` VALUES(?)",
                        handler
                )
        );
    }

    @Test
    void tenantPipelineHandlesOuterDeleteAndNestedCommaQuery() throws Exception {
        String sql = withTenant(
                "DELETE `a` FROM `account` `a` "
                        + "JOIN `profile` `p` ON `a`.`id`=`p`.`account_id` "
                        + "WHERE `a`.`id` IN ("
                        + "SELECT `x`.`account_id` "
                        + "FROM `detail` `x`,`audit` `y` "
                        + "WHERE `x`.`id`=`y`.`detail_id`"
                        + ")",
                tenantHandler(15)
        );

        assertTrue(sql.contains("`a`.`tenant_id`=15"), sql);
        assertTrue(sql.contains("`p`.`tenant_id`=15"), sql);
        assertTrue(sql.contains("`x`.`tenant_id`=15"), sql);
        assertTrue(sql.contains("`y`.`tenant_id`=15"), sql);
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
    void tenantPipelineSupportsInsertSetRowAliasesAndJoinedDml() throws Exception {
        TenantHandler handler = tenantHandler(12);
        String insertSet = withTenant(
                "INSERT INTO `account` SET `name`=?,`age`=18",
                handler
        );
        assertTrue(insertSet.contains("SET `name`=?,`age`=18,`tenant_id`=12"), insertSet);

        String rowAlias = withTenant(
                "INSERT INTO `account`(`name`)VALUES(?) AS new(n)"
                        + "ON DUPLICATE KEY UPDATE `name`=new.n",
                handler
        );
        assertTrue(
                rowAlias.contains(
                        "VALUES(?,12) AS new(n,`tenant_id`)"
                ),
                rowAlias
        );

        String update = withTenant(
                "UPDATE `account` `a` JOIN `profile` `p` "
                        + "ON `a`.`id`=`p`.`account_id` "
                        + "SET `a`.`name`=? WHERE `a`.`id`=?",
                handler
        );
        assertTrue(update.contains("`a`.`tenant_id`=12"), update);
        assertTrue(update.contains("`p`.`tenant_id`=12"), update);

        String updateWithModifier = withTenant(
                "UPDATE LOW_PRIORITY IGNORE `account` "
                        + "SET `name`=? WHERE `id`=?",
                handler
        );
        assertTrue(
                updateWithModifier.startsWith(
                        "UPDATE LOW_PRIORITY IGNORE `account`"
                ),
                updateWithModifier
        );

        String delete = withTenant(
                "DELETE `a`,`p` FROM `account` `a` "
                        + "JOIN `profile` `p` ON `a`.`id`=`p`.`account_id` "
                        + "WHERE `a`.`id`=?",
                handler
        );
        assertTrue(delete.contains("`a`.`tenant_id`=12"), delete);
        assertTrue(delete.contains("`p`.`tenant_id`=12"), delete);
    }

    @Test
    void versionAndLogicPipelinesHandleAliasedUpdates() throws Exception {
        VersionHandler versionHandler = new VersionHandler() {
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
        String versionSql = render(
                "UPDATE `account` `a` SET `a`.`name`=? WHERE `a`.`id`=?",
                new VersionInject(versionHandler),
                Arrays.asList(
                        VersionInvoker.FUNCTION,
                        CurVersionGetInvoker.FUNCTION,
                        NextVersionGetInvoker.FUNCTION
                )
        );
        assertTrue(versionSql.contains("`a`.`version`=3"), versionSql);

        String logicSql = render(
                "UPDATE `account` `a` SET `a`.`name`=?",
                new LogicInject(logicHandler(true)),
                Collections.singletonList(LogicInvoker.FUNCTION)
        );
        assertTrue(logicSql.contains("`a`.`del_flag`=0"), logicSql);

        String logicDelete = render(
                "DELETE FROM `account` `a` WHERE `a`.`id`=? LIMIT 1",
                new LogicInject(logicHandler(true)),
                Collections.singletonList(LogicInvoker.FUNCTION)
        );
        assertTrue(logicDelete.startsWith("UPDATE `account` `a` SET"), logicDelete);
        assertTrue(
                logicDelete.contains(
                        "WHERE `a`.`id`=? AND `a`.`del_flag`=0 LIMIT 1"
                ),
                logicDelete
        );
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
    void logicQueryFiltersCommaAndCrossJoinedTables() throws Exception {
        LogicInject inject = new LogicInject(logicHandler(true));
        List<String> functions =
                Collections.singletonList(LogicInvoker.FUNCTION);

        String commaJoin = render(
                "SELECT `a`.`id` FROM `account` `a`,`profile` `p` "
                        + "WHERE `a`.`id`=`p`.`account_id`",
                inject,
                functions
        );
        assertTrue(commaJoin.contains("`a`.`del_flag`=0"), commaJoin);
        assertTrue(commaJoin.contains("`p`.`del_flag`=0"), commaJoin);

        String crossJoin = render(
                "SELECT `a`.`id` FROM `account` `a` "
                        + "CROSS JOIN `profile` `p`",
                inject,
                functions
        );
        assertTrue(crossJoin.contains("`a`.`del_flag`=0"), crossJoin);
        assertTrue(crossJoin.contains("`p`.`del_flag`=0"), crossJoin);
        assertFalse(
                crossJoin.contains("CROSS JOIN `profile` `p` ON"),
                crossJoin
        );
    }

    @Test
    void logicUpdateFiltersMainAndJoinedTables() throws Exception {
        String sql = render(
                "UPDATE `account` `a` JOIN `profile` `p` "
                        + "ON `a`.`id`=`p`.`account_id` "
                        + "SET `a`.`name`=? WHERE `a`.`id`=?",
                new LogicInject(logicHandler(true)),
                Collections.singletonList(LogicInvoker.FUNCTION)
        );

        assertTrue(sql.contains("`a`.`del_flag`=0"), sql);
        assertTrue(sql.contains("`p`.`del_flag`=0"), sql);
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
        assertTrue(delete.contains("`del_flag`=0"));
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

        String joinedUpdate = render(
                "UPDATE `account` `a` JOIN `profile` `p` "
                        + "ON `a`.`id`=`p`.`account_id` "
                        + "SET `a`.`name`=? WHERE `a`.`id`=?",
                new VersionInject(handler),
                functions
        );
        assertTrue(joinedUpdate.contains("`a`.`version`=4"), joinedUpdate);
        assertTrue(joinedUpdate.contains("`a`.`version`=3"), joinedUpdate);

        String joinedCollision = render(
                "UPDATE `account` `a` JOIN `profile` `p` "
                        + "ON `a`.`id`=`p`.`account_id` "
                        + "SET `p`.`version`=99,`a`.`name`=? "
                        + "WHERE `a`.`id`=?",
                new VersionInject(handler),
                functions
        );
        assertTrue(joinedCollision.contains("`p`.`version`=99"), joinedCollision);
        assertTrue(joinedCollision.contains("`a`.`version`=4"), joinedCollision);
        assertFalse(joinedCollision.contains("`p`.`version`=4"), joinedCollision);
    }

    @Test
    void permissionPipelineCoversQueriesUpdatesDeletesAndJoinedTables()
            throws Exception {
        PermissionHandler handler = new PermissionHandler() {
            @Override
            public boolean isPermissionInject(
                    MethodInfo methodInfo,
                    String table
            ) {
                return true;
            }

            @Override
            public String getPermission(
                    String table,
                    String alias,
                    ToSQL toSQL
            ) {
                return "`" + alias + "`.`dept_id`=1 OR `"
                        + alias + "`.`dept_id`=2";
            }
        };
        List<String> functions = Arrays.asList(
                PermissionInjectInvoker.FUNCTION,
                PermissionGetInvoker.FUNCTION
        );

        String query = render(
                "SELECT `a`.`id` FROM `account` `a` "
                        + "LEFT JOIN `profile` `p` "
                        + "ON `a`.`id`=`p`.`account_id` "
                        + "WHERE `a`.`active`=1",
                new PermissionInject(handler),
                functions
        );
        assertTrue(query.contains("`a`.`active`=1 AND (`a`.`dept_id`=1 OR `a`.`dept_id`=2)"), query);
        assertTrue(query.contains("`p`.`dept_id`=1 OR `p`.`dept_id`=2"), query);

        String update = render(
                "UPDATE `account` `a` JOIN `profile` `p` "
                        + "ON `a`.`id`=`p`.`account_id` "
                        + "SET `a`.`name`=? WHERE `a`.`id`=?",
                new PermissionInject(handler),
                functions
        );
        assertTrue(update.contains("`a`.`id`=? AND (`a`.`dept_id`=1 OR `a`.`dept_id`=2)"), update);
        assertTrue(update.contains("`p`.`dept_id`=1 OR `p`.`dept_id`=2"), update);

        String delete = render(
                "DELETE `a` FROM `account` `a` JOIN `profile` `p` "
                        + "ON `a`.`id`=`p`.`account_id` "
                        + "WHERE `a`.`id`=?",
                new PermissionInject(handler),
                functions
        );
        assertTrue(delete.contains("`a`.`id`=? AND (`a`.`dept_id`=1 OR `a`.`dept_id`=2)"), delete);
        assertTrue(delete.contains("`p`.`dept_id`=1 OR `p`.`dept_id`=2"), delete);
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
        String aliasedUpdate = render(
                "UPDATE `account` `a` SET `a`.`name`=? WHERE `a`.`id`=?",
                new DynamicInject(handler),
                functions
        );
        String multiDelete = render(
                "DELETE `a` FROM `account` `a` JOIN `profile` `p` "
                        + "ON `a`.`id`=`p`.`account_id`",
                new DynamicInject(handler),
                functions
        );
        String joinQuery = render(
                "SELECT `a`.`id` FROM `account` `a` JOIN `profile` `p` "
                        + "ON `a`.`id`=`p`.`account_id`",
                new DynamicInject(handler),
                functions
        );
        String partitionQuery = render(
                "SELECT `a`.`id` FROM `account` PARTITION(`p0`) `a`",
                new DynamicInject(handler),
                functions
        );
        String qualifiedQuery = render(
                "SELECT `a`.`id` FROM `db`.`account` `a`",
                new DynamicInject(handler),
                functions
        );
        String qualifiedUpdate = render(
                "UPDATE `db`.`account` SET `name`=?",
                new DynamicInject(handler),
                functions
        );

        assertTrue(query.contains("FROM account_2026"));
        assertTrue(update.startsWith("UPDATE account_2026"));
        assertTrue(delete.startsWith("DELETE FROM account_2026"));
        assertTrue(insert.startsWith("INSERT  INTO account_2026"));
        assertTrue(aliasedUpdate.startsWith("UPDATE account_2026 `a`"), aliasedUpdate);
        assertTrue(
                multiDelete.contains("FROM account_2026 `a` INNER JOIN `profile` `p`"),
                multiDelete
        );
        assertTrue(joinQuery.contains("FROM account_2026 `a`"), joinQuery);
        assertTrue(joinQuery.contains("INNER JOIN `profile` `p`"), joinQuery);
        assertTrue(
                partitionQuery.contains(
                        "FROM account_2026 PARTITION (`p0`) `a`"
                ),
                partitionQuery
        );
        assertTrue(
                qualifiedQuery.contains("`db`.account_2026 `a`"),
                qualifiedQuery
        );
        assertTrue(
                qualifiedUpdate.startsWith("UPDATE `db`.account_2026"),
                qualifiedUpdate
        );
    }

    @Test
    void injectFactoryRunsGovernanceBeforeDynamicTableReplacement()
            throws Exception {
        String sourceSql =
                "SELECT `a`.`id` FROM `account` `a` WHERE `a`.`id`=?";
        PackageStatement statement = parse(sourceSql);
        Configuration configuration = new Configuration();
        configuration.setInvokerFactory(new DefaultInvokerFactory());
        configuration.setTableFactory(new DefaultTableFactory());
        DefaultInjectFactory injectFactory = new DefaultInjectFactory();
        injectFactory.addInjects(
                new DynamicInject(new DynamicHandler() {
                    @Override
                    public boolean isDynamic(
                            MethodInfo methodInfo,
                            String table
                    ) {
                        return "account".equals(table);
                    }

                    @Override
                    public String process(String table) {
                        return table + "_2026";
                    }
                }),
                new TenantInject(tenantHandler(7))
        );
        configuration.setInjectFactory(injectFactory);
        MethodInfo methodInfo = new MethodInfo()
                .setConfiguration(configuration)
                .setColType(Map.class)
                .setStatement(statement)
                .setSql(sourceSql);
        injectFactory.inject(methodInfo);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(MethodInfo.class, methodInfo);
        custom.put(PackageStatement.class, statement);
        String sql = new ToMySQL().toStr(
                statement,
                new Assist(configuration.getInvokerFactory(), custom),
                null
        );

        assertTrue(sql.contains("account_2026"), sql);
        assertTrue(sql.contains("`a`.`tenant_id`=7"), sql);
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
