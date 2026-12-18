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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * MySQL 表达式与 DML 组合测试。
 * 验证运算符、字面量、条件、赋值和写入语法组合后仍能被正确解析并渲染。
 */
class SqlMysqlExpressionAndDmlTest {

    private static Stream<Arguments> mysqlExpressionSql() {
        return Stream.of(
                arguments(
                        "like escape and negated comparisons",
                        "SELECT `id` FROM `account` "
                                + "WHERE `name` LIKE 'a\\\\_%' ESCAPE '\\\\' "
                                + "AND `age` NOT BETWEEN 10 AND 20 "
                                + "AND `name` NOT REGEXP '^x'",
                        "SELECT `id` FROM `account` "
                                + "WHERE `name` LIKE 'a\\\\_%' ESCAPE '\\\\' "
                                + "AND `age` NOT  BETWEEN 10 AND 20 "
                                + "AND `name` NOT  REGEXP '^x'"
                ),
                arguments(
                        "sounds like and member of",
                        "SELECT `id` FROM `account` "
                                + "WHERE `name` SOUNDS LIKE 'alice' "
                                + "AND 2 MEMBER OF('[1,2,3]')",
                        "SELECT `id` FROM `account` "
                                + "WHERE `name` SOUNDS LIKE 'alice' "
                                + "AND 2 MEMBER OF('[1,2,3]')"
                ),
                arguments(
                        "mysql literals",
                        "SELECT X'FF',b'1010',0xFF,0b1010,"
                                + "_utf8mb4'中文',N'国家' FROM `account`",
                        "SELECT X'FF',b'1010',0xFF,0b1010,"
                                + "_utf8mb4'中文',N'国家' FROM `account`"
                ),
                arguments(
                        "values row table constructor",
                        "SELECT * FROM (VALUES ROW(1,'a'),ROW(2,'b')) "
                                + "AS `t`(`id`,`name`)",
                        "SELECT * FROM (VALUES ROW(1,'a'),ROW(2,'b')) "
                                + "AS `t`(`id`,`name`)"
                ),
                arguments(
                        "standalone values row",
                        "VALUES ROW(1,'a'),ROW(2,'b')",
                        "VALUES ROW(1,'a'),ROW(2,'b')"
                ),
                arguments(
                        "insert partition",
                        "INSERT INTO `account` PARTITION (`p0`,`p1`)"
                                + "(`name`)VALUES(?)",
                        "INSERT  INTO `account` PARTITION (`p0`,`p1`)"
                                + "(`name`)VALUES(?)"
                ),
                arguments(
                        "update partition",
                        "UPDATE `account` PARTITION (`p0`) "
                                + "SET `name`=? WHERE `id`=?",
                        "UPDATE `account` PARTITION (`p0`) "
                                + "SET `name`=? WHERE `id`=?"
                ),
                arguments(
                        "delete partition",
                        "DELETE FROM `account` PARTITION (`p0`) WHERE `id`=?",
                        "DELETE FROM `account` PARTITION (`p0`) WHERE `id`=?"
                ),
                arguments(
                        "select partition and alias columns",
                        "SELECT `t`.`id` FROM `account` PARTITION (`p0`) `a`,"
                                + "(SELECT `id` FROM `profile`) AS `t`(`id`)",
                        "SELECT `t`.`id` FROM `account` PARTITION (`p0`) `a`,"
                                + "(SELECT `id` FROM `profile`) AS `t`(`id`)"
                ),
                arguments(
                        "replace low priority",
                        "REPLACE LOW_PRIORITY INTO `account`(`name`)VALUES(?)",
                        "REPLACE LOW_PRIORITY INTO `account`(`name`)VALUES(?)"
                ),
                arguments(
                        "replace delayed without into",
                        "REPLACE DELAYED `account`(`name`)VALUES(?)",
                        "REPLACE DELAYED INTO `account`(`name`)VALUES(?)"
                ),
                arguments(
                        "json value returning and handlers",
                        "SELECT JSON_VALUE(`payload`,'$.name' "
                                + "RETURNING VARCHAR(64) "
                                + "NULL ON EMPTY ERROR ON ERROR) "
                                + "FROM `account`",
                        "SELECT JSON_VALUE(`payload`,'$.name' "
                                + "RETURNING VARCHAR(64) "
                                + "NULL ON EMPTY ERROR ON ERROR) "
                                + "FROM `account`"
                ),
                arguments(
                        "json value decimal returning",
                        "SELECT JSON_VALUE(`payload`,'$.amount' "
                                + "RETURNING DECIMAL(10,2) DEFAULT 0 ON EMPTY) "
                                + "FROM `account`",
                        "SELECT JSON_VALUE(`payload`,'$.amount' "
                                + "RETURNING DECIMAL(10,2) DEFAULT 0 ON EMPTY) "
                                + "FROM `account`"
                ),
                arguments(
                        "composite mysql intervals",
                        "SELECT DATE_ADD(`created_at`,INTERVAL 1 MICROSECOND),"
                                + "DATE_SUB(`created_at`,INTERVAL '1 2' DAY_HOUR) "
                                + "FROM `account`",
                        "SELECT DATE_ADD(`created_at`,INTERVAL 1 MICROSECOND),"
                                + "DATE_SUB(`created_at`,INTERVAL '1 2' DAY_HOUR) "
                                + "FROM `account`"
                ),
                arguments(
                        "legacy lock in share mode",
                        "SELECT `id` FROM `account` LOCK IN SHARE MODE",
                        "SELECT `id` FROM `account` FOR SHARE"
                ),
                arguments(
                        "row value comparison and boolean tests",
                        "SELECT `id` FROM `account` "
                                + "WHERE (`a`,`b`) IN ((1,2),(3,4)) "
                                + "AND `flag` IS NOT FALSE",
                        "SELECT `id` FROM `account` "
                                + "WHERE (`a`,`b`) IN ((1,2),(3,4)) "
                                + "AND `flag` IS  NOT FALSE"
                ),
                arguments(
                        "select into user variables",
                        "SELECT `name` INTO @name,@last_name "
                                + "FROM `account` WHERE `id`=?",
                        "SELECT `name` INTO @name,@last_name "
                                + "FROM `account` WHERE `id`=?"
                ),
                arguments(
                        "select into outfile options",
                        "SELECT `id`,`name` FROM `account` "
                                + "INTO OUTFILE '/tmp/account.tsv' "
                                + "CHARACTER SET utf8mb4 "
                                + "FIELDS TERMINATED BY '\\t' "
                                + "OPTIONALLY ENCLOSED BY '\"' "
                                + "ESCAPED BY '\\\\' "
                                + "LINES STARTING BY '' TERMINATED BY '\\n'",
                        "SELECT `id`,`name` INTO OUTFILE '/tmp/account.tsv' "
                                + "CHARACTER SET utf8mb4 "
                                + "FIELDS TERMINATED BY '\\t' "
                                + "OPTIONALLY ENCLOSED BY '\"' "
                                + "ESCAPED BY '\\\\' "
                                + "LINES STARTING BY '' TERMINATED BY '\\n' "
                                + "FROM `account`"
                ),
                arguments(
                        "select into dumpfile",
                        "SELECT `payload` INTO DUMPFILE '/tmp/account.bin' "
                                + "FROM `account` WHERE `id`=?",
                        "SELECT `payload` INTO DUMPFILE '/tmp/account.bin' "
                                + "FROM `account` WHERE `id`=?"
                )
        );
    }

    private static Stream<Arguments> invalidMysqlExpressionSql() {
        return Stream.of(
                arguments(
                        "escape without like",
                        "SELECT a FROM t WHERE a=1 ESCAPE '\\\\'"
                ),
                arguments(
                        "sounds without like",
                        "SELECT a SOUNDS 'x' FROM t"
                ),
                arguments(
                        "values row missing row keyword",
                        "VALUES (1,2)"
                ),
                arguments(
                        "unsupported interval unit",
                        "SELECT DATE_ADD(d,INTERVAL 1 FORTNIGHT)"
                ),
                arguments(
                        "json value invalid handler",
                        "SELECT JSON_VALUE(payload,'$.id' BOGUS ON EMPTY)"
                ),
                arguments(
                        "select into missing variable name",
                        "SELECT a INTO @ FROM t"
                ),
                arguments(
                        "outfile missing path",
                        "SELECT a INTO OUTFILE FROM t"
                ),
                arguments(
                        "substring for without from",
                        "SELECT SUBSTRING(name FOR 3) FROM t"
                ),
                arguments(
                        "trim leading without from",
                        "SELECT TRIM(LEADING 'x' name) FROM t"
                ),
                arguments(
                        "position missing in",
                        "SELECT POSITION('a',name) FROM t"
                )
        );
    }

    @ParameterizedTest(name = "MySQL expression/DML: {0}")
    @MethodSource("mysqlExpressionSql")
    void rendersMysqlExpressionAndDmlExtensions(
            String name,
            String input,
            String expected
    ) throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @Test
    void translatesValuesRowsAndLocksToPostgresql() throws Exception {
        assertEquals(
                "SELECT * FROM (VALUES (1,'a'),(2,'b')) "
                        + "AS \"t\"(\"id\",\"name\")",
                translate(
                        "SELECT * FROM (VALUES ROW(1,'a'),ROW(2,'b')) "
                                + "AS `t`(`id`,`name`)",
                        new ToPostgreSQL()
                )
        );
        assertEquals(
                "SELECT \"id\" FROM \"account\" FOR SHARE",
                translate(
                        "SELECT `id` FROM `account` LOCK IN SHARE MODE",
                        new ToPostgreSQL()
                )
        );
    }

    @Test
    void scansParametersInMysqlLiteralsValuesAndJsonValue() throws Exception {
        PackageStatement packageStatement = parse(
                "SELECT JSON_VALUE(@?(payload),@?(path) "
                        + "RETURNING VARCHAR(64)) "
                        + "FROM (VALUES ROW(@?(id),_utf8mb4'中文')) "
                        + "AS `t`(`id`,`name`)"
        );
        Map<String, Object> args = new HashMap<>();
        args.put("payload", "{}");
        args.put("path", "$.name");
        args.put("id", 1);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        custom.put(PackageStatement.class, packageStatement);
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);
        String sql = new ToMySQL().toStr(packageStatement, assist, null);

        assertEquals(
                "SELECT JSON_VALUE(?,? RETURNING VARCHAR(64)) "
                        + "FROM (VALUES ROW(?,_utf8mb4'中文')) "
                        + "AS `t`(`id`,`name`)",
                sql
        );
        MarkInvoker markInvoker =
                (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        assertEquals(
                "payload,path,id",
                markInvoker.getParamInfoList().stream()
                        .map(MarkInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
    }

    @Test
    void parsesSpecialMysqlFunctionGrammar() throws Exception {
        assertEquals(
                "SELECT SUBSTR(`name`,2,3) FROM `account`",
                translate(
                        "SELECT SUBSTRING(`name` FROM 2 FOR 3) "
                                + "FROM `account`",
                        new ToMySQL()
                )
        );
        assertEquals(
                "SELECT LOCATE('a',`name`) FROM `account`",
                translate(
                        "SELECT POSITION('a' IN `name`) FROM `account`",
                        new ToMySQL()
                )
        );
        assertEquals(
                "SELECT TRIM(LEADING 'x' FROM `name`) FROM `account`",
                translate(
                        "SELECT TRIM(LEADING 'x' FROM `name`) "
                                + "FROM `account`",
                        new ToMySQL()
                )
        );
        assertEquals(
                "SELECT LTRIM(\"name\",'x') FROM \"account\"",
                translate(
                        "SELECT TRIM(LEADING 'x' FROM `name`) "
                                + "FROM `account`",
                        new ToSQLite()
                )
        );
        assertEquals(
                "SELECT RTRIM(LTRIM(\"name\")) FROM \"account\"",
                translate(
                        "SELECT TRIM(BOTH FROM `name`) FROM `account`",
                        new ToSQLServer()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT TRIM(LEADING 'x' FROM `name`) "
                                + "FROM `account`",
                        new ToSQLServer()
                )
        );
    }

    @Test
    void parsesParenthesizedQueryExpressions() throws Exception {
        assertEquals(
                "SELECT 1 UNION (SELECT 2)",
                translate("SELECT 1 UNION (SELECT 2)", new ToMySQL())
        );
        assertEquals(
                "SELECT 1 UNION (SELECT 2) UNION SELECT 3",
                translate(
                        "SELECT 1 UNION (SELECT 2) UNION SELECT 3",
                        new ToMySQL()
                )
        );
        assertEquals(
                "(SELECT 1) UNION (SELECT 2)",
                translate(
                        "(SELECT 1) UNION (SELECT 2)",
                        new ToMySQL()
                )
        );
        assertEquals(
                "(SELECT 1) UNION (SELECT 2) INTERSECT (SELECT 3)",
                translate(
                        "(SELECT 1) UNION (SELECT 2) INTERSECT (SELECT 3)",
                        new ToMySQL()
                )
        );
        assertEquals(
                "(SELECT 1) UNION ALL (SELECT \"id\" FROM \"account\")",
                translate(
                        "(SELECT 1) UNION ALL "
                                + "(SELECT `id` FROM `account`)",
                        new ToPostgreSQL()
                )
        );
    }

    @Test
    void rejectsMysqlOnlyExtensionsInOtherDialects() {
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT 0xFF FROM `account`",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `name` SOUNDS LIKE 'alice' FROM `account`",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT 2 MEMBER OF('[1,2]')",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT * FROM `account` PARTITION (`p0`)",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "REPLACE LOW_PRIORITY INTO `account`(`name`)VALUES(?)",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT JSON_VALUE(`payload`,'$.id' "
                                + "RETURNING SIGNED) FROM `account`",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT DATE_ADD(`d`,INTERVAL 1 MICROSECOND)",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `name` INTO @name FROM `account`",
                        new ToPostgreSQL()
                )
        );
    }

    @Test
    void acceptsDdlKeywordsAsContextIdentifiersInDml() throws Exception {
        assertEquals(
                "SELECT list,key AS view,comment "
                        + "FROM account AS engine WHERE list=1",
                translate(
                        "SELECT list,key AS view,comment "
                                + "FROM account AS engine WHERE list=1",
                        new ToMySQL()
                )
        );
    }

    @ParameterizedTest(name = "rejects invalid MySQL expression: {0}")
    @MethodSource("invalidMysqlExpressionSql")
    void rejectsInvalidMysqlExpressionSyntax(String name, String sql) {
        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> parse(sql)
        );
        assertEquals(true, exception.getMessage().contains("SQL语法错误"));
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
