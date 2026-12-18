package com.dream.tests.antlr;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.factory.DefaultMyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToMySQL;
import com.dream.antlr.sql.ToPostgreSQL;
import com.dream.antlr.sql.ToSQL;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.system.compile.DefaultCompileFactory;
import com.dream.system.config.Command;
import com.dream.system.config.Configuration;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.system.dialect.DefaultDialectFactory;
import com.dream.system.inject.factory.DefaultInjectFactory;
import com.dream.system.table.factory.DefaultTableFactory;
import com.dream.system.typehandler.factory.DefaultTypeHandlerFactory;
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
 * MySQL 运维与导入导出语法测试。
 * 覆盖 optimizer hint、版本化注释、查询锁、LOAD DATA 和 SELECT INTO 等运行维护场景。
 */
class SqlMysqlOperationalSyntaxTest {

    private static Stream<Arguments> mysqlOperationalSql() {
        return Stream.of(
                arguments(
                        "load data with all field and line options",
                        "LOAD DATA LOW_PRIORITY LOCAL INFILE '/tmp/account.csv' "
                                + "REPLACE INTO TABLE `account` "
                                + "PARTITION (`p0`,`p1`) "
                                + "CHARACTER SET utf8mb4 "
                                + "FIELDS TERMINATED BY ',' "
                                + "OPTIONALLY ENCLOSED BY '\"' "
                                + "ESCAPED BY '\\\\' "
                                + "LINES STARTING BY '>' TERMINATED BY '\\n' "
                                + "IGNORE 1 LINES "
                                + "(`id`,`name`) SET `age`=?",
                        "LOAD DATA LOW_PRIORITY LOCAL "
                                + "INFILE '/tmp/account.csv' "
                                + "REPLACE INTO TABLE `account` "
                                + "PARTITION (`p0`,`p1`) "
                                + "CHARACTER SET utf8mb4 "
                                + "FIELDS TERMINATED BY ',' "
                                + "OPTIONALLY ENCLOSED BY '\"' "
                                + "ESCAPED BY '\\\\' "
                                + "LINES STARTING BY '>' TERMINATED BY '\\n' "
                                + "IGNORE 1 LINES "
                                + "(`id`,`name`) SET `age`=?"
                ),
                arguments(
                        "load data concurrent implicit columns keyword",
                        "LOAD DATA CONCURRENT INFILE '/tmp/user.txt' "
                                + "IGNORE INTO TABLE `account` "
                                + "COLUMNS ENCLOSED BY '\"' "
                                + "LINES TERMINATED BY '\\n' "
                                + "IGNORE 2 ROWS "
                                + "SET `name`=?,`age`=?",
                        "LOAD DATA CONCURRENT "
                                + "INFILE '/tmp/user.txt' "
                                + "IGNORE INTO TABLE `account` "
                                + "FIELDS ENCLOSED BY '\"' "
                                + "LINES TERMINATED BY '\\n' "
                                + "IGNORE 2 LINES "
                                + "SET `name`=?,`age`=?"
                ),
                arguments(
                        "json table character set and collation",
                        "SELECT `jt`.`name` FROM JSON_TABLE("
                                + "`payload`,'$[*]' COLUMNS("
                                + "`id` INT PATH '$.id',"
                                + "`name` VARCHAR(64) CHARACTER SET utf8mb4 "
                                + "COLLATE utf8mb4_0900_ai_ci PATH '$.name'"
                                + ")) AS `jt`",
                        "SELECT `jt`.`name` FROM JSON_TABLE("
                                + "`payload`,'$[*]' COLUMNS("
                                + "`id` INT PATH '$.id',"
                                + "`name` VARCHAR(64) CHARACTER SET utf8mb4 "
                                + "COLLATE utf8mb4_0900_ai_ci PATH '$.name'"
                                + ")) AS `jt`"
                ),
                arguments(
                        "replace with partition and set",
                        "REPLACE LOW_PRIORITY INTO `account` "
                                + "PARTITION (`p0`) "
                                + "SET `name`=?,`age`=?",
                        "REPLACE LOW_PRIORITY INTO `account` "
                                + "PARTITION (`p0`) "
                                + "SET `name`=?,`age`=?"
                ),
                arguments(
                        "replace value keyword",
                        "REPLACE `account`(`id`,`name`) VALUE(?,?)",
                        "REPLACE INTO `account`(`id`,`name`)VALUES(?,?)"
                ),
                arguments(
                        "insert set row alias",
                        "INSERT INTO `account` SET `name`=?,`age`=? "
                                + "AS new ON DUPLICATE KEY UPDATE `age`=new.age",
                        "INSERT  INTO `account` SET `name`=?,`age`=? "
                                + "AS new ON DUPLICATE KEY UPDATE `age`=new.age"
                ),
                arguments(
                        "select modifiers",
                        "SELECT DISTINCTROW HIGH_PRIORITY STRAIGHT_JOIN "
                                + "SQL_SMALL_RESULT SQL_NO_CACHE `id` "
                                + "FROM `account`",
                        "SELECT DISTINCT HIGH_PRIORITY STRAIGHT_JOIN "
                                + "SQL_SMALL_RESULT SQL_NO_CACHE `id` "
                                + "FROM `account`"
                ),
                arguments(
                        "quantified subquery comparisons",
                        "SELECT `id` FROM `account` WHERE "
                                + "`id` = ANY (SELECT `account_id` "
                                + "FROM `profile` WHERE `age` >= ?) "
                                + "AND `score` > ALL(SELECT `score` "
                                + "FROM `target`) "
                                + "AND `rank` <> SOME (SELECT `rank` "
                                + "FROM `rank_table`)",
                        "SELECT `id` FROM `account` WHERE "
                                + "`id` = ANY (SELECT `account_id` "
                                + "FROM `profile` WHERE `age`>=?) "
                                + "AND `score` > ALL (SELECT `score` "
                                + "FROM `target`) "
                                + "AND `rank` <> SOME (SELECT `rank` "
                                + "FROM `rank_table`)"
                ),
                arguments(
                        "table query shorthand",
                        "TABLE `account` ORDER BY `id` DESC "
                                + "LIMIT 10 OFFSET 5",
                        "SELECT * FROM `account` ORDER BY `id` DESC "
                                + "LIMIT 10 OFFSET 5"
                ),
                arguments(
                        "straight join operator",
                        "SELECT * FROM `account` `a` "
                                + "STRAIGHT_JOIN `profile` `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "LEFT JOIN `audit` `l` "
                                + "ON `l`.`account_id`=`a`.`id`",
                        "SELECT * FROM `account` `a` "
                                + "STRAIGHT_JOIN `profile` `p` "
                                + "ON `a`.`id`=`p`.`account_id` "
                                + "LEFT JOIN `audit` `l` "
                                + "ON `l`.`account_id`=`a`.`id`"
                )
        );
    }

    private static Stream<Arguments> invalidMysqlOperationalSql() {
        return Stream.of(
                arguments(
                        "load data missing infile keyword",
                        "LOAD DATA '/tmp/account.csv'"
                ),
                arguments(
                        "load data missing path literal",
                        "LOAD DATA INFILE account INTO TABLE `account`"
                ),
                arguments(
                        "load data missing into",
                        "LOAD DATA INFILE '/tmp/account.csv' TABLE `account`"
                ),
                arguments(
                        "load data invalid field option",
                        "LOAD DATA INFILE '/tmp/account.csv' "
                                + "INTO TABLE `account` FIELDS BOGUS BY ','"
                ),
                arguments(
                        "json table charset missing set",
                        "SELECT * FROM JSON_TABLE(`p`,'$[*]' COLUMNS("
                                + "`name` VARCHAR(20) CHARACTER utf8mb4 PATH '$.name'"
                                + ")) AS `jt`"
                ),
                arguments(
                        "replace set missing assignment",
                        "REPLACE INTO `account` SET"
                ),
                arguments(
                        "quantifier missing parenthesized query",
                        "SELECT `id` FROM `account` WHERE `id` = ANY "
                                + "SELECT `id` FROM `profile`"
                ),
                arguments(
                        "table query with unsupported where",
                        "TABLE `account` WHERE `id`=1"
                )
        );
    }

    @ParameterizedTest(name = "MySQL operational syntax: {0}")
    @MethodSource("mysqlOperationalSql")
    void rendersMysqlOperationalSyntax(
            String name,
            String input,
            String expected
    ) throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @Test
    void scansLoadDataSetParametersInSqlOrder() throws Exception {
        PackageStatement packageStatement = parse(
                "LOAD DATA INFILE '/tmp/account.csv' INTO TABLE `account` "
                        + "(`id`,`name`) SET "
                        + "`name`=@?(name),`age`=@?(age)"
        );
        Map<String, Object> args = new HashMap<>();
        args.put("name", "Alice");
        args.put("age", 28);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        custom.put(PackageStatement.class, packageStatement);
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);

        assertEquals(
                "LOAD DATA INFILE '/tmp/account.csv' "
                        + "INTO TABLE `account` (`id`,`name`) "
                        + "SET `name`=?,`age`=?",
                new ToMySQL().toStr(packageStatement, assist, null)
        );
        MarkInvoker markInvoker =
                (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        assertEquals(
                "name,age",
                markInvoker.getParamInfoList().stream()
                        .map(MarkInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
    }

    @Test
    void compilesLoadDataAsInsertWithTableMetadata() throws Exception {
        Configuration configuration = new Configuration();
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

        MethodInfo methodInfo = new MethodInfo()
                .setConfiguration(configuration)
                .setId("loadData")
                .setRowType(List.class)
                .setColType(String.class)
                .setSql(
                        "LOAD DATA INFILE '/tmp/account.csv' "
                                + "INTO TABLE `account`(`id`,`name`) "
                                + "SET `age`=@?(age)"
                );
        Map<String, Object> args = new HashMap<>();
        args.put("age", 28);

        MappedStatement statement = dialect.compile(methodInfo, args);

        assertEquals(Command.INSERT, statement.getCommand());
        assertEquals("account", statement.getTableSet().iterator().next());
        assertEquals(
                "LOAD DATA INFILE '/tmp/account.csv' "
                        + "INTO TABLE `account` (`id`,`name`) SET `age`=?",
                statement.getSql()
        );
        assertEquals(28, statement.getMappedParamList().get(0).getParamValue());
    }

    @Test
    void translatesTableQueryShorthandToPortableSelect() throws Exception {
        assertEquals(
                "SELECT * FROM \"account\" LIMIT 10 OFFSET 5",
                translate(
                        "TABLE `account` LIMIT 5,10",
                        new ToPostgreSQL()
                )
        );
    }

    @Test
    void rejectsMysqlOnlyOperationalSyntaxInPostgresql() {
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "LOAD DATA INFILE '/tmp/account.csv' "
                                + "INTO TABLE `account`",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "REPLACE `account` SET `name`=?",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT HIGH_PRIORITY `id` FROM `account`",
                        new ToPostgreSQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT * FROM `account` `a` "
                                + "STRAIGHT_JOIN `profile` `p` "
                                + "ON `a`.`id`=`p`.`account_id`",
                        new ToPostgreSQL()
                )
        );
    }

    @ParameterizedTest(name = "rejects invalid MySQL operational syntax: {0}")
    @MethodSource("invalidMysqlOperationalSql")
    void rejectsInvalidMysqlOperationalSyntax(String name, String sql) {
        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> parse(sql)
        );
        assertTrue(
                exception.getMessage().contains("SQL语法错误"),
                exception.getMessage()
        );
    }

    private PackageStatement parse(String sql) throws AntlrException {
        return (PackageStatement) new PackageExpr(
                new ExprReader(sql),
                null
        ).expr();
    }

    private String translate(String sql, ToSQL dialect)
            throws AntlrException {
        return dialect.toStr(parse(sql), null, null);
    }
}
