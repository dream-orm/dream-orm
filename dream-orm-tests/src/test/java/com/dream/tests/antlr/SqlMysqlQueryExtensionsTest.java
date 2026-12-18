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
 * MySQL 查询扩展语法测试。
 * 验证查询修饰符、STRAIGHT_JOIN、TABLE 简写、窗口子句和集合运算链的解析结果。
 */
class SqlMysqlQueryExtensionsTest {

    private static Stream<Arguments> mysqlQuerySql() {
        return Stream.of(
                arguments(
                        "recursive cte with column list",
                        "WITH RECURSIVE cte(n) AS("
                                + "SELECT 1 UNION ALL "
                                + "SELECT n+1 FROM cte WHERE n<3"
                                + ")SELECT n FROM cte",
                        "WITH RECURSIVE cte(n) AS ("
                                + "SELECT 1 UNION ALL "
                                + "SELECT n+1 FROM cte WHERE n<3"
                                + ")SELECT n FROM cte"
                ),
                arguments(
                        "multiple ctes with columns",
                        "WITH a(x) AS(SELECT 1),b(y) AS(SELECT 2) "
                                + "SELECT x,y FROM a,b",
                        "WITH a(x) AS (SELECT 1),"
                                + "b(y) AS (SELECT 2)SELECT x,y FROM a,b"
                ),
                arguments(
                        "group by rollup",
                        "SELECT `dept_id`,`status`,SUM(`amount`) FROM `account` "
                                + "GROUP BY `dept_id`,`status` WITH ROLLUP",
                        "SELECT `dept_id`,`status`,SUM(`amount`) FROM `account` "
                                + "GROUP BY `dept_id`,`status` WITH ROLLUP"
                ),
                arguments(
                        "named window",
                        "SELECT SUM(`amount`) OVER w FROM `account` "
                                + "WINDOW w AS (PARTITION BY `dept_id` "
                                + "ORDER BY `created_at` "
                                + "ROWS BETWEEN 6 PRECEDING AND CURRENT ROW)",
                        "SELECT SUM(`amount`) OVER w FROM `account` "
                                + "WINDOW w AS (PARTITION BY `dept_id` "
                                + "ORDER BY `created_at` "
                                + "ROWS BETWEEN 6 PRECEDING AND CURRENT ROW)"
                ),
                arguments(
                        "multiple named windows",
                        "SELECT SUM(`amount`) OVER `w1`,"
                                + "AVG(`amount`) OVER w2 FROM `account` "
                                + "WINDOW `w1` AS (ORDER BY `id`),"
                                + "w2 AS (PARTITION BY `dept_id`)",
                        "SELECT SUM(`amount`) OVER `w1`,"
                                + "AVG(`amount`) OVER w2 FROM `account` "
                                + "WINDOW `w1` AS (ORDER BY `id`),"
                                + "w2 AS (PARTITION BY `dept_id`)"
                ),
                arguments(
                        "convert using character set",
                        "SELECT CONVERT(`name` USING utf8mb4) FROM `account`",
                        "SELECT CONVERT(`name` USING utf8mb4) FROM `account`"
                ),
                arguments(
                        "default values",
                        "INSERT INTO `account`(`name`,`age`)"
                                + "VALUES(DEFAULT,18)"
                                + "ON DUPLICATE KEY UPDATE `age`=DEFAULT",
                        "INSERT  INTO `account`(`name`,`age`)"
                                + "VALUES(DEFAULT,18)"
                                + " ON DUPLICATE KEY UPDATE `age`=DEFAULT"
                ),
                arguments(
                        "update default",
                        "UPDATE `account` SET `name`=DEFAULT WHERE `id`=?",
                        "UPDATE `account` SET `name`=DEFAULT WHERE `id`=?"
                )
        );
    }

    private static Stream<Arguments> mysqlFullTextSql() {
        return Stream.of(
                arguments(
                        "boolean mode",
                        "SELECT `id` FROM `article` "
                                + "WHERE MATCH(`title`,`body`) "
                                + "AGAINST(? IN BOOLEAN MODE)",
                        "SELECT `id` FROM `article` "
                                + "WHERE MATCH(`title`,`body`) "
                                + "AGAINST(? IN BOOLEAN MODE)"
                ),
                arguments(
                        "natural language with query expansion",
                        "SELECT `id` FROM `article` "
                                + "WHERE MATCH(`title`,`body`) "
                                + "AGAINST('database' IN NATURAL LANGUAGE MODE "
                                + "WITH QUERY EXPANSION)",
                        "SELECT `id` FROM `article` "
                                + "WHERE MATCH(`title`,`body`) "
                                + "AGAINST('database' IN NATURAL LANGUAGE MODE "
                                + "WITH QUERY EXPANSION)"
                ),
                arguments(
                        "query expansion shorthand",
                        "SELECT `id` FROM `article` "
                                + "WHERE MATCH(`title`) "
                                + "AGAINST('database' WITH QUERY EXPANSION)",
                        "SELECT `id` FROM `article` "
                                + "WHERE MATCH(`title`) "
                                + "AGAINST('database' WITH QUERY EXPANSION)"
                ),
                arguments(
                        "no search modifier",
                        "SELECT `id` FROM `article` "
                                + "WHERE MATCH(`title`) AGAINST('database')",
                        "SELECT `id` FROM `article` "
                                + "WHERE MATCH(`title`) AGAINST('database')"
                )
        );
    }

    private static Stream<Arguments> mysqlModifierSql() {
        return Stream.of(
                arguments(
                        "insert low priority ignore",
                        "INSERT LOW_PRIORITY IGNORE INTO `account`(`name`)VALUES(?)",
                        "INSERT LOW_PRIORITY IGNORE INTO `account`(`name`)VALUES(?)"
                ),
                arguments(
                        "insert delayed without into",
                        "INSERT DELAYED `account`(`name`)VALUES(?)",
                        "INSERT DELAYED INTO `account`(`name`)VALUES(?)"
                ),
                arguments(
                        "update low priority ignore",
                        "UPDATE LOW_PRIORITY IGNORE `account` "
                                + "SET `name`=? WHERE `id`=?",
                        "UPDATE LOW_PRIORITY IGNORE `account` "
                                + "SET `name`=? WHERE `id`=?"
                ),
                arguments(
                        "delete low priority quick ignore",
                        "DELETE LOW_PRIORITY QUICK IGNORE FROM `account` "
                                + "WHERE `age`<? ORDER BY `id` LIMIT 10",
                        "DELETE LOW_PRIORITY QUICK IGNORE FROM `account` "
                                + "WHERE `age`<? ORDER BY `id` LIMIT 10"
                )
        );
    }

    private static Stream<Arguments> invalidQueryExtensions() {
        return Stream.of(
                arguments(
                        "CTE missing AS",
                        "WITH cte(x) (SELECT 1) SELECT x FROM cte"
                ),
                arguments(
                        "ROLLUP missing body",
                        "SELECT a FROM t GROUP BY a WITH"
                ),
                arguments(
                        "WINDOW missing AS",
                        "SELECT SUM(a) OVER w FROM t WINDOW w (ORDER BY a)"
                ),
                arguments(
                        "full text missing AGAINST",
                        "SELECT id FROM t WHERE MATCH(title)"
                ),
                arguments(
                        "AGAINST missing closing brace",
                        "SELECT id FROM t WHERE MATCH(title) AGAINST('x'"
                )
        );
    }

    @ParameterizedTest(name = "MySQL query extension: {0}")
    @MethodSource("mysqlQuerySql")
    void rendersMysqlQueryExtensions(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @ParameterizedTest(name = "MySQL full text: {0}")
    @MethodSource("mysqlFullTextSql")
    void rendersMysqlMatchAgainst(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @ParameterizedTest(name = "MySQL DML modifier: {0}")
    @MethodSource("mysqlModifierSql")
    void rendersMysqlDmlModifiers(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @Test
    void translatesRollupToPostgresqlAndOracle() throws Exception {
        String mysql = "SELECT `dept_id`,SUM(`amount`) FROM `account` "
                + "GROUP BY `dept_id` WITH ROLLUP";

        assertEquals(
                "SELECT \"dept_id\",SUM(\"amount\") FROM \"account\" "
                        + "GROUP BY ROLLUP(\"dept_id\")",
                translate(mysql, new ToPostgreSQL())
        );
        assertEquals(
                "SELECT \"dept_id\",SUM(\"amount\") FROM \"account\" "
                        + "GROUP BY ROLLUP(\"dept_id\")",
                translate(mysql, new ToOracle())
        );
        assertThrows(
                AntlrException.class,
                () -> translate(mysql, new ToSQLServer())
        );
    }

    @Test
    void translatesRecursiveCteAndNamedWindowToPostgresql() throws Exception {
        assertEquals(
                "WITH RECURSIVE cte(n) AS (SELECT 1 UNION ALL "
                        + "SELECT n+1 FROM cte WHERE n<3)SELECT n FROM cte",
                translate(
                        "WITH RECURSIVE cte(n) AS("
                                + "SELECT 1 UNION ALL "
                                + "SELECT n+1 FROM cte WHERE n<3"
                                + ")SELECT n FROM cte",
                        new ToPostgreSQL()
                )
        );
        assertEquals(
                "SELECT SUM(\"amount\") OVER w FROM \"account\" "
                        + "WINDOW w AS (ORDER BY \"id\")",
                translate(
                        "SELECT SUM(`amount`) OVER w FROM `account` "
                                + "WINDOW w AS (ORDER BY `id`)",
                        new ToPostgreSQL()
                )
        );
    }

    @Test
    void rejectsMysqlOnlyQueryExtensionsInUnsupportedDialects() {
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT CONVERT(`name` USING utf8mb4)",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `id` FROM `article` "
                                + "WHERE MATCH(`title`) AGAINST('database')",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT SUM(`amount`) OVER w FROM `account` "
                                + "WINDOW w AS (ORDER BY `id`)",
                        new ToSQLServer()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "INSERT LOW_PRIORITY INTO `account`(`name`)VALUES(?)",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "UPDATE IGNORE `account` SET `name`=?",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "DELETE QUICK FROM `account`",
                        new ToSQLServer()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "WITH RECURSIVE cte(n) AS("
                                + "SELECT 1 UNION ALL "
                                + "SELECT n+1 FROM cte WHERE n<3"
                                + ")SELECT n FROM cte",
                        new ToSQLServer()
                )
        );
    }

    @Test
    void scansParametersInsideFullTextSearch() throws Exception {
        PackageStatement packageStatement = parse(
                "SELECT `id` FROM `article` "
                        + "WHERE MATCH(`title`,`body`) "
                        + "AGAINST(@?(keyword) IN BOOLEAN MODE)"
        );
        Map<String, Object> args = new HashMap<>();
        args.put("keyword", "+database -legacy");
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        custom.put(PackageStatement.class, packageStatement);
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);
        String sql = new ToMySQL().toStr(packageStatement, assist, null);

        assertEquals(
                "SELECT `id` FROM `article` "
                        + "WHERE MATCH(`title`,`body`) "
                        + "AGAINST(? IN BOOLEAN MODE)",
                sql
        );
        MarkInvoker markInvoker =
                (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        assertEquals(
                "keyword",
                markInvoker.getParamInfoList().stream()
                        .map(MarkInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
    }

    @ParameterizedTest(name = "rejects malformed extension: {0}")
    @MethodSource("invalidQueryExtensions")
    void rejectsMalformedQueryExtensionsWithContext(String name, String sql) {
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
