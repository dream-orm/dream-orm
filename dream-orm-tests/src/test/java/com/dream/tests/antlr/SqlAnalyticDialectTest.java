package com.dream.tests.antlr;

import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToDoris;
import com.dream.antlr.sql.ToMySQL;
import com.dream.antlr.sql.ToSQL;
import com.dream.antlr.sql.ToStarRocks;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * Doris 与 StarRocks 分析方言契约测试。
 * 验证兄弟继承关系、共同支持边界，以及两种产品在 GROUP_CONCAT 等语法上的差异。
 */
class SqlAnalyticDialectTest {

    private static Stream<ToSQL> dialects() {
        return Stream.of(new ToDoris(), new ToStarRocks());
    }

    private static Stream<Arguments> supportedSql() {
        return Stream.of(
                arguments(
                        "query, identifier quoting and mysql limit",
                        "SELECT `a`.`name`,IFNULL(`a`.`age`,0) FROM `account` AS `a` "
                                + "WHERE `a`.`active`=1 ORDER BY `a`.`age` DESC LIMIT 5,10",
                        "SELECT `a`.`name`,IFNULL(`a`.`age`,0) FROM `account` AS `a` "
                                + "WHERE `a`.`active`=1 ORDER BY `a`.`age` DESC LIMIT 5,10"
                ),
                arguments(
                        "non recursive cte",
                        "WITH cte AS (SELECT id,amount FROM account) "
                                + "SELECT id,SUM(amount) FROM cte GROUP BY id",
                        "WITH cte AS (SELECT id,amount FROM account)"
                                + "SELECT id,SUM(amount) FROM cte GROUP BY id"
                ),
                arguments(
                        "window function with rows frame",
                        "SELECT id,SUM(amount) OVER(PARTITION BY dept_id "
                                + "ORDER BY created_at ROWS BETWEEN 1 PRECEDING "
                                + "AND CURRENT ROW) FROM account",
                        "SELECT id,SUM(amount) OVER(PARTITION BY dept_id "
                                + "ORDER BY created_at ROWS BETWEEN 1 PRECEDING "
                                + "AND CURRENT ROW) FROM account"
                ),
                arguments(
                        "basic insert",
                        "INSERT INTO `account`(`id`,`name`)VALUES(1,'a')",
                        "INSERT  INTO `account`(`id`,`name`)VALUES(1,'a')"
                ),
                arguments(
                        "basic update",
                        "UPDATE `account` SET `name`='b' WHERE `id`=1",
                        "UPDATE `account` SET `name`='b' WHERE `id`=1"
                ),
                arguments(
                        "basic delete",
                        "DELETE FROM `account` WHERE `id`=1",
                        "DELETE FROM `account` WHERE `id`=1"
                ),
                arguments(
                        "group concat without modifiers",
                        "SELECT GROUP_CONCAT(DISTINCT `name`) FROM `account`",
                        "SELECT GROUP_CONCAT(DISTINCT `name`) FROM `account`"
                ),
                arguments(
                        "common mysql operators",
                        "SELECT `a`<=>`b`,7 DIV 2 FROM `account` "
                                + "WHERE `name` REGEXP '^a'",
                        "SELECT `a`<=>`b`,7 DIV 2 FROM `account` "
                                + "WHERE `name` REGEXP '^a'"
                )
        );
    }

    private static Stream<Arguments> unsupportedSql() {
        return Stream.of(
                arguments(
                        "insert ignore",
                        "INSERT IGNORE INTO account(id)VALUES(1)"
                ),
                arguments(
                        "on duplicate key update",
                        "INSERT INTO account(id,name)VALUES(1,'a') "
                                + "ON DUPLICATE KEY UPDATE name='b'"
                ),
                arguments(
                        "insert set",
                        "INSERT INTO account SET name='a'"
                ),
                arguments(
                        "replace into",
                        "REPLACE INTO account(id,name)VALUES(1,'a')"
                ),
                arguments(
                        "mysql insert modifier",
                        "INSERT LOW_PRIORITY INTO account(id)VALUES(1)"
                ),
                arguments(
                        "update join",
                        "UPDATE account a JOIN profile p ON p.id=a.id SET a.name=p.name"
                ),
                arguments(
                        "update order by",
                        "UPDATE account SET name='a' ORDER BY id"
                ),
                arguments(
                        "delete limit",
                        "DELETE FROM account WHERE id>0 LIMIT 1"
                ),
                arguments(
                        "select modifier",
                        "SELECT SQL_NO_CACHE id FROM account"
                ),
                arguments(
                        "straight join",
                        "SELECT * FROM account STRAIGHT_JOIN profile ON profile.id=account.id"
                ),
                arguments(
                        "optimizer hint",
                        "SELECT /*+ SET_VAR(query_timeout=1) */ id FROM account"
                ),
                arguments(
                        "for update",
                        "SELECT id FROM account FOR UPDATE"
                ),
                arguments(
                        "for share",
                        "SELECT id FROM account FOR SHARE"
                ),
                arguments(
                        "recursive cte",
                        "WITH RECURSIVE seq(n) AS ("
                                + "SELECT 1 UNION ALL SELECT n+1 FROM seq WHERE n<3"
                                + ") SELECT * FROM seq"
                ),
                arguments(
                        "named window",
                        "SELECT SUM(amount) OVER w FROM account "
                                + "WINDOW w AS (ORDER BY id)"
                ),
                arguments(
                        "groups window frame",
                        "SELECT SUM(amount) OVER(ORDER BY id "
                                + "GROUPS BETWEEN 1 PRECEDING AND CURRENT ROW) "
                                + "FROM account"
                ),
                arguments(
                        "with rollup",
                        "SELECT dept_id,SUM(amount) FROM account "
                                + "GROUP BY dept_id WITH ROLLUP"
                ),
                arguments(
                        "lateral derived table",
                        "SELECT * FROM account a,LATERAL(SELECT 1) l"
                ),
                arguments(
                        "json table",
                        "SELECT * FROM JSON_TABLE(payload,'$[*]' "
                                + "COLUMNS(id INT PATH '$.id')) jt"
                ),
                arguments(
                        "json value",
                        "SELECT JSON_VALUE(payload,'$.id') FROM account"
                ),
                arguments(
                        "match against",
                        "SELECT id FROM article WHERE MATCH(title) AGAINST('x')"
                ),
                arguments(
                        "table partition selection",
                        "SELECT id FROM account PARTITION(p0)"
                ),
                arguments(
                        "load data",
                        "LOAD DATA INFILE '/tmp/a.csv' INTO TABLE account"
                ),
                arguments(
                        "select into",
                        "SELECT name INTO @name FROM account"
                ),
                arguments(
                        "values row table",
                        "SELECT * FROM (VALUES ROW(1),(2)) AS t(id)"
                ),
                arguments(
                        "sounds like",
                        "SELECT id FROM account WHERE name SOUNDS LIKE 'a'"
                ),
                arguments(
                        "member of",
                        "SELECT id FROM account WHERE 1 MEMBER OF('[1,2]')"
                ),
                arguments(
                        "xor operator",
                        "SELECT 1 XOR 0"
                ),
                arguments(
                        "binary operator",
                        "SELECT BINARY name FROM account"
                ),
                arguments(
                        "json path operator",
                        "SELECT payload->>'$.id' FROM account"
                ),
                arguments(
                        "cast as json",
                        "SELECT CAST(payload AS JSON) FROM account"
                ),
                arguments(
                        "convert using",
                        "SELECT CONVERT(name USING utf8mb4) FROM account"
                ),
                arguments(
                        "special mysql literal",
                        "SELECT 0xFF"
                ),
                arguments(
                        "composite interval",
                        "SELECT DATE_ADD(created_at,INTERVAL '1 2' DAY_HOUR) "
                                + "FROM account"
                )
        );
    }

    @Test
    void analyticDialectsAreSiblingsUnderMysql() {
        // 防止重新形成 Doris 与 StarRocks 之间的产品继承关系。
        assertEquals(ToMySQL.class, ToDoris.class.getSuperclass());
        assertEquals(ToMySQL.class, ToStarRocks.class.getSuperclass());
    }

    @Test
    void rendersProductSpecificGroupConcatSyntax() throws Exception {
        assertEquals(
                "SELECT GROUP_CONCAT(DISTINCT `name`,'|') FROM `account`",
                translate(
                        "SELECT GROUP_CONCAT(DISTINCT `name` SEPARATOR '|') "
                                + "FROM `account`",
                        new ToDoris()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT GROUP_CONCAT(`name` ORDER BY `id` DESC) "
                                + "FROM `account`",
                        new ToDoris()
                )
        );
        assertEquals(
                "SELECT GROUP_CONCAT(DISTINCT `name` "
                        + "ORDER BY `id` DESC SEPARATOR '|') FROM `account`",
                translate(
                        "SELECT GROUP_CONCAT(DISTINCT `name` "
                                + "ORDER BY `id` DESC SEPARATOR '|') "
                                + "FROM `account`",
                        new ToStarRocks()
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("dialects")
    void rendersSupportedAnalyticSql(ToSQL dialect) throws Exception {
        for (Arguments argument : supportedSql().collect(Collectors.toList())) {
            Object[] values = argument.get();
            assertEquals(
                    values[2],
                    translate((String) values[1], dialect),
                    (String) values[0]
            );
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("dialects")
    void rejectsMysqlFeaturesNotGuaranteedByAnalyticEngines(
            ToSQL dialect
    ) {
        for (Arguments argument : unsupportedSql().collect(Collectors.toList())) {
            String sql = (String) argument.get()[1];
            assertThrows(
                    AntlrException.class,
                    () -> translate(sql, dialect),
                    dialect.getName() + " should reject: " + sql
            );
        }
    }

    private String translate(String sql, ToSQL dialect) throws Exception {
        PackageStatement statement = (PackageStatement) new PackageExpr(
                new ExprReader(sql),
                null
        ).expr();
        return dialect.toStr(statement, null, null);
    }
}
