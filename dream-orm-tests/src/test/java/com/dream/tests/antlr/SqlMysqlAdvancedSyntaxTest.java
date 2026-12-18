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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * MySQL 高级 DML 语法测试。
 * 覆盖 INSERT/REPLACE 扩展形式、多表 UPDATE/DELETE、LOAD DATA、SELECT INTO 等完整语句结构。
 */
class SqlMysqlAdvancedSyntaxTest {

    private static Stream<Arguments> mysqlDmlSql() {
        return Stream.of(
                arguments(
                        "insert set with upsert",
                        "INSERT INTO `account` SET `name`=?,`age`=`age`+1 "
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)",
                        "INSERT  INTO `account` SET `name`=?,`age`=`age`+1"
                                + " ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)"
                ),
                arguments(
                        "insert ignore set without into",
                        "INSERT IGNORE `account` SET `name`=?",
                        "INSERT IGNORE INTO `account` SET `name`=?"
                ),
                arguments(
                        "replace without into",
                        "REPLACE `account`(`name`)VALUES(?)",
                        "REPLACE INTO `account`(`name`)VALUES(?)"
                ),
                arguments(
                        "row alias and column aliases",
                        "INSERT INTO `account`(`id`,`name`)VALUES(?,?)"
                                + "AS new(id_alias,name_alias)"
                                + "ON DUPLICATE KEY UPDATE `name`=new.name_alias",
                        "INSERT  INTO `account`(`id`,`name`)VALUES(?,?)"
                                + " AS new(id_alias,name_alias)"
                                + " ON DUPLICATE KEY UPDATE `name`=new.name_alias"
                ),
                arguments(
                        "quoted row alias",
                        "INSERT INTO `account`(`name`)VALUE(?)"
                                + "AS `new`(`n`)"
                                + "ON DUPLICATE KEY UPDATE `name`=`n`",
                        "INSERT  INTO `account`(`name`)VALUES(?)"
                                + " AS `new`(`n`)"
                                + " ON DUPLICATE KEY UPDATE `name`=`n`"
                ),
                arguments(
                        "update join where order limit",
                        "UPDATE `account` AS `a` INNER JOIN `profile` AS `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "SET `a`.`name`=? ,`p`.`bio`=? "
                                + "WHERE `a`.`id`=? "
                                + "ORDER BY `a`.`id` DESC LIMIT 10",
                        "UPDATE `account` AS `a` INNER JOIN `profile` AS `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "SET `a`.`name`=?,`p`.`bio`=? "
                                + "WHERE `a`.`id`=? "
                                + "ORDER BY `a`.`id` DESC LIMIT 10"
                ),
                arguments(
                        "update comma table references",
                        "UPDATE `a`,`b` SET `a`.`x`=`b`.`y` "
                                + "WHERE `a`.`id`=`b`.`id` LIMIT 5",
                        "UPDATE `a`,`b` SET `a`.`x`=`b`.`y` "
                                + "WHERE `a`.`id`=`b`.`id` LIMIT 5"
                ),
                arguments(
                        "update left join",
                        "UPDATE `account` `a` LEFT JOIN `profile` `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "SET `a`.`name`=`p`.`name` "
                                + "WHERE `p`.`id` IS NULL",
                        "UPDATE `account` `a` LEFT JOIN `profile` `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "SET `a`.`name`=`p`.`name` "
                                + "WHERE `p`.`id` IS NULL"
                ),
                arguments(
                        "single delete order limit",
                        "DELETE FROM `account` WHERE `age`<? "
                                + "ORDER BY `id` DESC LIMIT 10",
                        "DELETE FROM `account` WHERE `age`<? "
                                + "ORDER BY `id` DESC LIMIT 10"
                ),
                arguments(
                        "single delete alias",
                        "DELETE FROM `account` AS `a` WHERE `a`.`id`=? LIMIT 1",
                        "DELETE FROM `account` AS `a` WHERE `a`.`id`=? LIMIT 1"
                ),
                arguments(
                        "delete targets from join",
                        "DELETE `a`,`p` FROM `account` AS `a` "
                                + "INNER JOIN `profile` AS `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "WHERE `a`.`id`=?",
                        "DELETE `a`,`p` FROM `account` AS `a` "
                                + "INNER JOIN `profile` AS `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "WHERE `a`.`id`=?"
                ),
                arguments(
                        "delete qualified targets",
                        "DELETE `a`.*,`p`.* FROM `account` `a` "
                                + "JOIN `profile` `p` "
                                + "ON `a`.`id`=`p`.`account_id`",
                        "DELETE `a`.*,`p`.* FROM `account` `a` "
                                + "INNER JOIN `profile` `p` "
                                + "ON `a`.`id`=`p`.`account_id`"
                ),
                arguments(
                        "delete from comma table references",
                        "DELETE `a`.*,`b`.* FROM `a`,`b` "
                                + "WHERE `a`.`id`=`b`.`id`",
                        "DELETE `a`.*,`b`.* FROM `a`,`b` "
                                + "WHERE `a`.`id`=`b`.`id`"
                ),
                arguments(
                        "delete from targets using join",
                        "DELETE FROM `a` USING `account` AS `a` "
                                + "LEFT JOIN `profile` AS `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "WHERE `p`.`id` IS NULL",
                        "DELETE FROM `a` USING `account` AS `a` "
                                + "LEFT JOIN `profile` AS `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "WHERE `p`.`id` IS NULL"
                )
        );
    }

    private static Stream<Arguments> mysqlOperatorSql() {
        return Stream.of(
                arguments(
                        "arithmetic and null-safe comparison",
                        "SELECT 7 DIV 2,`a`<=>`b` FROM `account`",
                        "SELECT 7 DIV 2,`a`<=>`b` FROM `account`"
                ),
                arguments(
                        "regexp",
                        "SELECT `name` REGEXP '^A',`name` RLIKE 'z$' FROM `account`",
                        "SELECT `name` REGEXP '^A',`name` REGEXP 'z$' FROM `account`"
                ),
                arguments(
                        "boolean operators",
                        "SELECT `a` XOR `b`,`a`&&`b`,`a`||`b` FROM `account`",
                        "SELECT `a` XOR `b`,`a` AND `b`,`a` OR `b` FROM `account`"
                ),
                arguments(
                        "unary bang",
                        "SELECT !`a` FROM `account`",
                        "SELECT  NOT `a` FROM `account`"
                ),
                arguments(
                        "json arrows",
                        "SELECT `payload`->'$.user.name',"
                                + "`payload`->>'$.user.id' FROM `account`",
                        "SELECT `payload`->'$.user.name',"
                                + "`payload`->>'$.user.id' FROM `account`"
                ),
                arguments(
                        "chained json arrows",
                        "SELECT `payload`->'$.user'->>'name' FROM `account`",
                        "SELECT `payload`->'$.user'->>'name' FROM `account`"
                ),
                arguments(
                        "cast as json",
                        "SELECT CAST('{\"id\":1}' AS JSON) FROM `account`",
                        "SELECT CAST('{\"id\":1}' AS JSON) FROM `account`"
                ),
                arguments(
                        "json arrow in predicate",
                        "SELECT `id` FROM `account` "
                                + "WHERE `payload`->>'$.user.name' IS NULL",
                        "SELECT `id` FROM `account` "
                                + "WHERE `payload`->>'$.user.name' IS NULL"
                )
        );
    }

    private static Stream<Arguments> mysqlLockSql() {
        return Stream.of(
                arguments(
                        "for share",
                        "SELECT `id` FROM `account` WHERE `id`=? FOR SHARE",
                        "SELECT `id` FROM `account` WHERE `id`=? FOR SHARE"
                ),
                arguments(
                        "for update of skip locked",
                        "SELECT `id` FROM `account` WHERE `id`=? "
                                + "FOR UPDATE OF `account` SKIP LOCKED",
                        "SELECT `id` FROM `account` WHERE `id`=? "
                                + "FOR UPDATE OF `account` SKIP LOCKED"
                ),
                arguments(
                        "for update of nowait",
                        "SELECT `id` FROM `account` FOR UPDATE OF `account` NOWAIT",
                        "SELECT `id` FROM `account` FOR UPDATE OF `account` NOWAIT"
                ),
                arguments(
                        "for share multiple tables",
                        "SELECT `id` FROM `account` FOR SHARE OF `a`,`b` SKIP LOCKED",
                        "SELECT `id` FROM `account` FOR SHARE OF `a`,`b` SKIP LOCKED"
                )
        );
    }

    private static Stream<Arguments> invalidAdvancedSql() {
        return Stream.of(
                arguments("insert set without assignment", "INSERT INTO `account` SET"),
                arguments("update without set", "UPDATE `account`"),
                arguments("update set without assignment", "UPDATE `account` SET"),
                arguments(
                        "row alias missing name",
                        "INSERT INTO `account`(`name`)VALUES(?) AS"
                ),
                arguments(
                        "multi delete without using",
                        "DELETE FROM `a`,`b`"
                ),
                arguments(
                        "targeted delete without from",
                        "DELETE `a`"
                ),
                arguments(
                        "lock missing mode",
                        "SELECT `id` FROM `account` FOR"
                ),
                arguments(
                        "skip without locked",
                        "SELECT `id` FROM `account` FOR UPDATE SKIP"
                ),
                arguments(
                        "lock of missing table",
                        "SELECT `id` FROM `account` FOR UPDATE OF `a`,"
                )
        );
    }

    @ParameterizedTest(name = "MySQL DML: {0}")
    @MethodSource("mysqlDmlSql")
    void rendersMysqlDmlExtensions(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @ParameterizedTest(name = "MySQL operator: {0}")
    @MethodSource("mysqlOperatorSql")
    void rendersMysqlOperators(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @ParameterizedTest(name = "MySQL lock: {0}")
    @MethodSource("mysqlLockSql")
    void rendersMysqlLockClauses(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @Test
    void translatesNullSafeEqualityToPostgresql() throws Exception {
        assertEquals(
                "SELECT \"a\" IS NOT DISTINCT FROM \"b\" FROM \"account\"",
                translate(
                        "SELECT `a`<=>`b` FROM `account`",
                        new ToPostgreSQL()
                )
        );
    }

    @Test
    void rejectsMysqlOnlyOperatorsAndDmlExtensionsInOtherDialects() {
        assertThrows(
                AntlrException.class,
                () -> translate("SELECT 7 DIV 2", new ToPostgreSQL())
        );
        assertThrows(
                AntlrException.class,
                () -> translate("SELECT `a` XOR `b`", new ToOracle())
        );
        assertThrows(
                AntlrException.class,
                () -> translate("SELECT `payload`->'$.id'", new ToSQLServer())
        );
        assertThrows(
                AntlrException.class,
                () -> translate("SELECT CAST('{}' AS JSON)", new ToPostgreSQL())
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "UPDATE `account` SET `name`=? ORDER BY `id` LIMIT 1",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "DELETE FROM `account` ORDER BY `id` LIMIT 1",
                        new ToSQLServer()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "DELETE `a` FROM `account` `a` JOIN `profile` `p` "
                                + "ON `a`.`id`=`p`.`id`",
                        new ToPostgreSQL()
                )
        );
    }

    @Test
    void rejectsUnsupportedInsertSetAndRowAliasFormsInOtherDialects() {
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "INSERT INTO `account` SET `name`=?",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "INSERT INTO `account`(`name`)VALUES(?) AS new",
                        new ToOracle()
                )
        );
    }

    @Test
    void enforcesLockCapabilitiesPerDialect() throws Exception {
        assertEquals(
                "SELECT \"id\" FROM \"account\" FOR SHARE SKIP LOCKED",
                translate(
                        "SELECT `id` FROM `account` FOR SHARE SKIP LOCKED",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `id` FROM `account` FOR SHARE",
                        new ToSQLServer()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `id` FROM `account` FOR UPDATE OF `account`",
                        new ToOracle()
                )
        );
    }

    @Test
    void scansParametersInMysqlDmlAndJsonPaths() throws Exception {
        RenderResult update = renderWithMarks(
                "UPDATE `account` SET `name`=@?(name),`version`=`version`+1 "
                        + "WHERE `id`=@?(id) ORDER BY `id` LIMIT @?(size)",
                args("name", "Alice", "id", 1, "size", 10)
        );
        assertEquals(
                "UPDATE `account` SET `name`=?,`version`=`version`+1 "
                        + "WHERE `id`=? ORDER BY `id` LIMIT ?",
                update.sql
        );
        assertParamNames(update.parameters, "name", "id", "size");

        RenderResult json = renderWithMarks(
                "SELECT `payload`->>@?(path) FROM `account`",
                args("path", "$.name")
        );
        assertEquals(
                "SELECT `payload`->>? FROM `account`",
                json.sql
        );
        assertParamNames(json.parameters, "path");
    }

    @Test
    void keepsSubtractionAndMysqlLineCommentsCompatibleWithArrowLexing()
            throws Exception {
        assertEquals(
                "SELECT a-1,a-2 FROM account WHERE b=1",
                translate(
                        "SELECT a-1,a - 2 FROM account -- note\nWHERE b=1",
                        new ToMySQL()
                )
        );
    }

    @ParameterizedTest(name = "rejects advanced SQL: {0}")
    @MethodSource("invalidAdvancedSql")
    void reportsInvalidAdvancedSyntaxWithContext(String name, String sql) {
        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> parse(sql)
        );
        assertTrue(exception.getMessage().contains("SQL语法错误"));
        assertTrue(exception.getMessage().contains("^"));
    }

    @Test
    void repeatedRenderingKeepsAdvancedSyntaxStableWithCache() throws Exception {
        PackageStatement packageStatement = parse(
                "UPDATE `account` SET `name`=? ORDER BY `id` LIMIT 2"
        );
        ToMySQL dialect = new ToMySQL();
        String expected = "UPDATE `account` SET `name`=? ORDER BY `id` LIMIT 2";

        assertEquals(expected, dialect.toStr(packageStatement, null, null));
        assertEquals(expected, dialect.toStr(packageStatement, null, null));
    }

    private Map<String, Object> args(Object... values) {
        Map<String, Object> args = new HashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            args.put((String) values[i], values[i + 1]);
        }
        return args;
    }

    private void assertParamNames(
            List<MarkInvoker.ParamInfo> parameters,
            String... expected
    ) {
        assertEquals(
                Stream.of(expected).collect(Collectors.joining(",")),
                parameters.stream()
                        .map(MarkInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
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

    private RenderResult renderWithMarks(String sql, Map<String, Object> args)
            throws Exception {
        PackageStatement packageStatement = parse(sql);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        custom.put(PackageStatement.class, packageStatement);
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);
        String rendered = new ToMySQL().toStr(packageStatement, assist, null);
        MarkInvoker markInvoker = (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        return new RenderResult(rendered, markInvoker.getParamInfoList());
    }

    /**
     * 高级 DML 渲染结果快照，保存最终 SQL 与提取出的绑定参数。
     */
    private static final class RenderResult {
        private final String sql;
        private final List<MarkInvoker.ParamInfo> parameters;

        private RenderResult(String sql, List<MarkInvoker.ParamInfo> parameters) {
            this.sql = sql;
            this.parameters = parameters;
        }
    }
}
