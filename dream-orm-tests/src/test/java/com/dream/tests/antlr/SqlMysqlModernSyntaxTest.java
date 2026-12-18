package com.dream.tests.antlr;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.*;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.util.common.ObjectWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * MySQL 现代查询语法测试。
 * 覆盖集合运算、CTE、窗口、派生表、JSON 表函数、MATCH AGAINST 和命名窗口等结构。
 */
class SqlMysqlModernSyntaxTest {

    private static Stream<Arguments> mysqlModernSql() {
        return Stream.of(
                arguments(
                        "select optimizer hint",
                        "SELECT /*+ MAX_EXECUTION_TIME(1000) */ DISTINCT `a` "
                                + "FROM `account`",
                        "SELECT /*+ MAX_EXECUTION_TIME(1000) */ DISTINCT `a` "
                                + "FROM `account`"
                ),
                arguments(
                        "select versioned comment",
                        "SELECT /*!40101 SQL_NO_CACHE */ `a` FROM `account`",
                        "SELECT /*!40101 SQL_NO_CACHE */ `a` FROM `account`"
                ),
                arguments(
                        "normal block comment is discarded",
                        "SELECT /* normal comment */ `a` FROM `account`",
                        "SELECT `a` FROM `account`"
                ),
                arguments(
                        "insert hint and modifiers",
                        "INSERT /*+ BATCH_MODE */ LOW_PRIORITY INTO "
                                + "`account`(`name`)VALUES(?)",
                        "INSERT /*+ BATCH_MODE */ LOW_PRIORITY INTO "
                                + "`account`(`name`)VALUES(?)"
                ),
                arguments(
                        "update hint",
                        "UPDATE /*+ NO_RANGE_OPTIMIZATION(`account`) */ `account` "
                                + "SET `name`=? WHERE `id`=?",
                        "UPDATE /*+ NO_RANGE_OPTIMIZATION(`account`) */ `account` "
                                + "SET `name`=? WHERE `id`=?"
                ),
                arguments(
                        "delete hint",
                        "DELETE /*+ RESOURCE_GROUP(rg1) */ FROM `account` "
                                + "WHERE `id`=?",
                        "DELETE /*+ RESOURCE_GROUP(rg1) */ FROM `account` "
                                + "WHERE `id`=?"
                ),
                arguments(
                        "binary and collate",
                        "SELECT BINARY `name`,`name` COLLATE utf8mb4_bin "
                                + "FROM `account` "
                                + "WHERE `name` COLLATE utf8mb4_bin='A'",
                        "SELECT BINARY `name`,`name` COLLATE utf8mb4_bin "
                                + "FROM `account` "
                                + "WHERE `name` COLLATE utf8mb4_bin='A'"
                ),
                arguments(
                        "lateral derived table",
                        "SELECT * FROM `account` `a`,LATERAL("
                                + "SELECT * FROM `profile` `p` "
                                + "WHERE `p`.`account_id`=`a`.`id` LIMIT 1"
                                + ") `l`",
                        "SELECT * FROM `account` `a`,LATERAL ("
                                + "SELECT * FROM `profile` `p` "
                                + "WHERE `p`.`account_id`=`a`.`id` LIMIT 1"
                                + ") `l`"
                ),
                arguments(
                        "named window inheritance",
                        "SELECT SUM(`amount`) OVER `w2` FROM `account` "
                                + "WINDOW `w1` AS(PARTITION BY `dept_id`),"
                                + "`w2` AS(`w1` ORDER BY `created_at`)",
                        "SELECT SUM(`amount`) OVER `w2` FROM `account` "
                                + "WINDOW `w1` AS (PARTITION BY `dept_id`),"
                                + "`w2` AS (`w1` ORDER BY `created_at`)"
                )
        );
    }

    private static Stream<Arguments> setOperatorSql() {
        return Stream.of(
                arguments(
                        "intersect",
                        "SELECT `id` FROM `a` INTERSECT SELECT `id` FROM `b`",
                        "SELECT `id` FROM `a` INTERSECT SELECT `id` FROM `b`"
                ),
                arguments(
                        "intersect all",
                        "SELECT `id` FROM `a` INTERSECT ALL "
                                + "SELECT `id` FROM `b`",
                        "SELECT `id` FROM `a` INTERSECT ALL "
                                + "SELECT `id` FROM `b`"
                ),
                arguments(
                        "except",
                        "SELECT `id` FROM `a` EXCEPT SELECT `id` FROM `b`",
                        "SELECT `id` FROM `a` EXCEPT SELECT `id` FROM `b`"
                ),
                arguments(
                        "except all",
                        "SELECT `id` FROM `a` EXCEPT ALL "
                                + "SELECT `id` FROM `b`",
                        "SELECT `id` FROM `a` EXCEPT ALL "
                                + "SELECT `id` FROM `b`"
                ),
                arguments(
                        "set operator distinct normalized",
                        "SELECT `id` FROM `a` UNION DISTINCT "
                                + "SELECT `id` FROM `b`",
                        "SELECT `id` FROM `a` UNION "
                                + "SELECT `id` FROM `b`"
                )
        );
    }

    private static Stream<Arguments> invalidModernSql() {
        return Stream.of(
                arguments(
                        "unterminated block comment",
                        "SELECT /*+ MAX_EXECUTION_TIME(1000) `id` FROM `a`"
                ),
                arguments(
                        "json table missing columns",
                        "SELECT * FROM JSON_TABLE(`payload`,'$[*]')"
                ),
                arguments(
                        "json table empty columns",
                        "SELECT * FROM JSON_TABLE(`payload`,'$[*]' COLUMNS())"
                ),
                arguments(
                        "lateral without subquery",
                        "SELECT * FROM LATERAL `account`"
                ),
                arguments(
                        "on empty invalid value",
                        "SELECT * FROM JSON_TABLE(`payload`,'$[*]' COLUMNS("
                                + "`id` INT PATH '$.id' BOGUS ON EMPTY"
                                + ")) `jt`"
                )
        );
    }

    @ParameterizedTest(name = "modern MySQL syntax: {0}")
    @MethodSource("mysqlModernSql")
    void rendersModernMysqlSyntax(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @ParameterizedTest(name = "set operation: {0}")
    @MethodSource("setOperatorSql")
    void rendersMysqlSetOperations(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @Test
    void translatesSetOperatorsForOracleAndRejectsUnsupportedAllForms() {
        assertEquals(
                "SELECT \"id\" FROM \"a\" MINUS SELECT \"id\" FROM \"b\"",
                assertDoesNotThrow(() -> translate(
                        "SELECT `id` FROM `a` EXCEPT SELECT `id` FROM `b`",
                        new ToOracle()
                ))
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `id` FROM `a` INTERSECT ALL "
                                + "SELECT `id` FROM `b`",
                        new ToOracle()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `id` FROM `a` EXCEPT ALL "
                                + "SELECT `id` FROM `b`",
                        new ToSQLServer()
                )
        );
    }

    @Test
    void rendersJsonTableColumnsNestedPathsAndOnClauses() throws Exception {
        String sql = "SELECT `jt`.`id`,`jt`.`name`,`jt`.`has_flag`,`jt`.`item` "
                + "FROM `account` `a`,JSON_TABLE("
                + "`a`.`payload`,'$[*]' COLUMNS("
                + "`id` INT PATH '$.id' NULL ON EMPTY ERROR ON ERROR,"
                + "`name` VARCHAR(64) PATH '$.name',"
                + "`has_flag` BOOLEAN EXISTS PATH '$.flag',"
                + "NESTED PATH '$.items[*]' COLUMNS("
                + "`item` VARCHAR(32) PATH '$.item' "
                + "DEFAULT '\\\"none\\\"' ON EMPTY"
                + "))) AS `jt`";

        assertEquals(sql, translate(sql, new ToMySQL()));
    }

    @Test
    void scansParametersInsideJsonTableSourceAndPaths() throws Exception {
        PackageStatement packageStatement = parse(
                "SELECT `jt`.`id` FROM JSON_TABLE("
                        + "@?(payload),@?(path) COLUMNS("
                        + "`id` INT PATH @?(item_path)"
                        + ")) AS `jt`"
        );
        Map<String, Object> args = new HashMap<>();
        args.put("payload", "[{\"id\":1}]");
        args.put("path", "$[*]");
        args.put("item_path", "$.id");
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        custom.put(PackageStatement.class, packageStatement);
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);
        String sql = new ToMySQL().toStr(packageStatement, assist, null);

        assertEquals(
                "SELECT `jt`.`id` FROM JSON_TABLE(?,? COLUMNS("
                        + "`id` INT PATH ?)) AS `jt`",
                sql
        );
        MarkInvoker markInvoker =
                (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        assertEquals(
                "payload,path,item_path",
                markInvoker.getParamInfoList().stream()
                        .map(MarkInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
    }

    @Test
    void translatesLateralToPostgresqlAndRejectsInSqlServer() throws Exception {
        assertEquals(
                "SELECT * FROM \"account\" \"a\",LATERAL ("
                        + "SELECT * FROM \"profile\" \"p\" "
                        + "WHERE \"p\".\"account_id\"=\"a\".\"id\" LIMIT 1"
                        + ") \"l\"",
                translate(
                        "SELECT * FROM `account` `a`,LATERAL("
                                + "SELECT * FROM `profile` `p` "
                                + "WHERE `p`.`account_id`=`a`.`id` LIMIT 1"
                                + ") `l`",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT * FROM `account` `a`,LATERAL("
                                + "SELECT 1) `l`",
                        new ToSQLServer()
                )
        );
    }

    @Test
    void rejectsMysqlOnlyModernExtensionsInOtherDialects() {
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT /*+ MAX_EXECUTION_TIME(1000) */ `id` FROM `a`",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT BINARY `name` FROM `account`",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `name` COLLATE utf8mb4_bin FROM `account`",
                        new ToOracle()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `jt`.`id` FROM JSON_TABLE("
                                + "`payload`,'$[*]' COLUMNS("
                                + "`id` INT PATH '$.id'"
                                + ")) `jt`",
                        new ToPostgreSQL()
                )
        );
    }

    @ParameterizedTest(name = "rejects invalid modern syntax: {0}")
    @MethodSource("invalidModernSql")
    void rejectsInvalidModernSyntaxWithContext(String name, String sql) {
        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> parse(sql)
        );
        assertTrue(exception.getMessage().contains("SQL语法错误"));
        assertTrue(exception.getMessage().contains("^"));
    }

    private PackageStatement parse(String sql) throws AntlrException {
        return (PackageStatement) new PackageExpr(
                new ExprReader(sql),
                null
        ).expr();
    }

    private String translate(String sql, ToSQL dialect) throws AntlrException {
        return dialect.toStr(parse(sql), null, null);
    }
}
