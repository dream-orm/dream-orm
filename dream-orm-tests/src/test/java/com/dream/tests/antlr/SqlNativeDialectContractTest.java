package com.dream.tests.antlr;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.sql.*;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.ArgInvoker;
import com.dream.tdengine.sql.ToTdEngine;
import com.dream.tdengine.statement.TdQueryStatement;
import com.dream.util.common.ObjectWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * 原生目标方言翻译契约测试。
 * 对各数据库的输出 SQL、版本能力、NULL 语义、参数顺序和拒绝边界进行精确断言。
 */
class SqlNativeDialectContractTest {

    private static Stream<Arguments> functionContracts() {
        return Stream.of(
                arguments(
                        "postgresql string and null functions",
                        new ToPostgreSQL(),
                        "SELECT LENGTH(`name`),CHAR_LENGTH(`name`),"
                                + "RPAD(`name`,5,'x'),SPACE(3),"
                                + "NULLIF(`a`,`b`),ISNULL(`a`) FROM `t`",
                        "SELECT OCTET_LENGTH(CAST(\"name\" AS TEXT)),"
                                + "LENGTH(CAST(\"name\" AS TEXT)),"
                                + "RPAD(\"name\",5,'x'),REPEAT(' ',3),"
                                + "NULLIF(\"a\",\"b\"),"
                                + "CASE WHEN \"a\" IS NULL THEN 1 ELSE 0 END "
                                + "FROM \"t\""
                ),
                arguments(
                        "postgresql date functions",
                        new ToPostgreSQL(),
                        "SELECT DATEDIFF(`a`,`b`),DATE(`a`),TIMESTAMP(`a`),"
                                + "FROM_UNIXTIME(`n`) FROM `t`",
                        "SELECT CAST(\"a\" AS DATE)-"
                                + "CAST(\"b\" AS DATE),CAST(\"a\" AS DATE),"
                                + "CAST(\"a\" AS TIMESTAMP),"
                                + "TO_TIMESTAMP(\"n\")::TIMESTAMP FROM \"t\""
                ),
                arguments(
                        "postgresql string to date respects date versus timestamp",
                        new ToPostgreSQL(),
                        "SELECT STR_TO_DATE(`s`,'%Y-%m-%d'),"
                                + "STR_TO_DATE(`s`,'%Y-%m-%d %H:%i:%s') FROM `t`",
                        "SELECT TO_DATE(\"s\",'yyyy-mm-dd'),"
                                + "TO_TIMESTAMP(\"s\",'yyyy-mm-dd HH24:mi:SS')::TIMESTAMP "
                                + "FROM \"t\""
                ),
                arguments(
                        "postgresql dynamic interval keeps placeholder outside literal",
                        new ToPostgreSQL(),
                        "SELECT DATE_ADD(`d`,INTERVAL ? DAY) FROM `t`",
                        "SELECT \"d\"+(? * INTERVAL '1 DAY') FROM \"t\""
                ),
                arguments(
                        "postgresql group concat ignores mysql all keyword",
                        new ToPostgreSQL(),
                        "SELECT GROUP_CONCAT(ALL `name` ORDER BY `id` SEPARATOR '|') FROM `t`",
                        "SELECT STRING_AGG(CAST(\"name\" AS TEXT),'|' "
                                + "ORDER BY \"id\") FROM \"t\""
                ),
                arguments(
                        "sqlserver length null and extract functions",
                        new ToSQLServer(),
                        "SELECT ISNULL(`a`),CHAR_LENGTH(`name`),LENGTH(`name`),"
                                + "EXTRACT(YEAR FROM `d`) FROM `t`",
                        "SELECT CASE WHEN \"a\" IS NULL THEN 1 ELSE 0 END,"
                                + "LEN(CONVERT(NVARCHAR(MAX),\"name\")+'x')-1,"
                                + "DATALENGTH(CONVERT(VARCHAR(MAX),\"name\")),"
                                + "DATEPART(yy,\"d\") FROM \"t\""
                ),
                arguments(
                        "sqlserver current and unix date functions",
                        new ToSQLServer(),
                        "SELECT DATE(`d`),TIMESTAMP(`d`),CURDATE(),CURTIME(),"
                                + "UNIX_TIMESTAMP(`d`),FROM_UNIXTIME(`n`) FROM `t`",
                        "SELECT CAST(\"d\" AS DATE),CAST(\"d\" AS DATETIME),"
                                + "CAST(GETDATE() AS DATE),CAST(GETDATE() AS TIME),"
                                + "DATEDIFF(second,'1970-01-01 00:00:00',\"d\"),"
                                + "DATEADD(second,\"n\",'1970-01-01 00:00:00') "
                                + "FROM \"t\""
                ),
                arguments(
                        "sqlserver weekday functions",
                        new ToSQLServer(),
                        "SELECT WEEKDAY(`d`),DAYOFWEEK(`d`),DATEDIFF(`a`,`b`) FROM `t`",
                        "SELECT (DATEPART(weekday,\"d\")+@@DATEFIRST-2)%7,"
                                + "((DATEPART(weekday,\"d\")+@@DATEFIRST-1)%7)+1,"
                                + "DATEDIFF(dd,\"b\",\"a\") FROM \"t\""
                ),
                arguments(
                        "sqlserver date format and parse",
                        new ToSQLServer(),
                        "SELECT DATE_FORMAT(`d`,'%Y-%m-%d %H:%i:%s'),"
                                + "STR_TO_DATE(`s`,'%Y-%m-%d') FROM `t`",
                        "SELECT FORMAT(\"d\",'yyyy-MM-dd HH:mm:ss'),"
                                + "CONVERT(DATE,\"s\",23) FROM \"t\""
                ),
                arguments(
                        "sqlserver group concat",
                        new ToSQLServer(),
                        "SELECT GROUP_CONCAT(ALL `name` ORDER BY `id` SEPARATOR '|') FROM `t`",
                        "SELECT STRING_AGG(\"name\",'|') WITHIN GROUP("
                                + "ORDER BY \"id\") FROM \"t\""
                ),
                arguments(
                        "sqlserver padding handles trailing spaces and multi-character pads",
                        new ToSQLServer(),
                        "SELECT LPAD('abc',5,'xy'),RPAD('abc',5,'xy')",
                        "SELECT CASE WHEN 'abc' IS NULL OR 5 IS NULL OR 'xy' IS NULL "
                                + "THEN NULL WHEN 5<=0 THEN '' WHEN "
                                + "LEN(CONVERT(NVARCHAR(MAX),'abc')+'x')-1>=5 "
                                + "THEN LEFT(CONVERT(NVARCHAR(MAX),'abc'),5) "
                                + "ELSE LEFT(REPLICATE(CONVERT(NVARCHAR(MAX),'xy'),5),"
                                + "5-(LEN(CONVERT(NVARCHAR(MAX),'abc')+'x')-1))"
                                + "+CONVERT(NVARCHAR(MAX),'abc') END,"
                                + "CASE WHEN 'abc' IS NULL OR 5 IS NULL OR 'xy' IS NULL "
                                + "THEN NULL WHEN 5<=0 THEN '' WHEN "
                                + "LEN(CONVERT(NVARCHAR(MAX),'abc')+'x')-1>=5 "
                                + "THEN LEFT(CONVERT(NVARCHAR(MAX),'abc'),5) "
                                + "ELSE CONVERT(NVARCHAR(MAX),'abc')"
                                + "+LEFT(REPLICATE(CONVERT(NVARCHAR(MAX),'xy'),5),"
                                + "5-(LEN(CONVERT(NVARCHAR(MAX),'abc')+'x')-1)) END"
                ),
                arguments(
                        "sqlserver date arithmetic",
                        new ToSQLServer(),
                        "SELECT DATE_ADD('2020-01-01',INTERVAL 1 MONTH),"
                                + "DATE_SUB('2020-01-01',INTERVAL 2 DAY)",
                        "SELECT DATEADD(mm,1,'2020-01-01'),"
                                + "DATEADD(dd,-(2),'2020-01-01')"
                ),
                arguments(
                        "sqlserver dynamic interval",
                        new ToSQLServer(),
                        "SELECT DATE_ADD(`d`,INTERVAL ? DAY) FROM `t`",
                        "SELECT DATEADD(dd,?,\"d\") FROM \"t\""
                ),
                arguments(
                        "oracle locate null and group concat functions",
                        new ToOracle(),
                        "SELECT LENGTH(`name`),CHAR_LENGTH(`name`),"
                                + "LOCATE('a',`name`,2),NULLIF(`a`,`b`),"
                                + "GROUP_CONCAT(`name`) FROM `t`",
                        "SELECT LENGTHB(\"name\"),LENGTH(\"name\"),"
                                + "INSTR(\"name\",'a',2),NULLIF(\"a\",\"b\"),"
                                + "LISTAGG(\"name\",',') WITHIN GROUP(ORDER BY NULL) "
                                + "FROM \"t\""
                ),
                arguments(
                        "oracle calendar functions",
                        new ToOracle(),
                        "SELECT WEEKDAY(`d`),DAYOFWEEK(`d`),DATEDIFF(`a`,`b`),"
                                + "DATE(`a`),TIMESTAMP(`a`) FROM `t`",
                        "SELECT TRUNC(CAST(\"d\" AS DATE))-"
                                + "TRUNC(CAST(\"d\" AS DATE),'IW'),"
                                + "MOD(TRUNC(CAST(\"d\" AS DATE))-"
                                + "TRUNC(CAST(\"d\" AS DATE),'IW')+1,7)+1,"
                                + "TRUNC(CAST(\"a\" AS DATE))-"
                                + "TRUNC(CAST(\"b\" AS DATE)),"
                                + "TRUNC(CAST(\"a\" AS DATE)),"
                                + "CAST(\"a\" AS TIMESTAMP) FROM \"t\""
                ),
                arguments(
                        "oracle group concat and unix time",
                        new ToOracle(),
                        "SELECT GROUP_CONCAT(ALL `name` SEPARATOR '|'),"
                                + "UNIX_TIMESTAMP(`d`),"
                                + "FROM_UNIXTIME(`n`,'%Y-%m-%d') FROM `t`",
                        "SELECT LISTAGG(\"name\",'|') WITHIN GROUP(ORDER BY NULL),"
                                + "ROUND((CAST(\"d\" AS DATE)-"
                                + "TO_DATE('1970-01-01','YYYY-MM-DD'))*86400),"
                                + "TO_CHAR(TO_DATE('1970-01-01 00:00:00',"
                                + "'YYYY-MM-DD HH24:MI:SS')+(\"n\"/86400),"
                                + "'yyyy-mm-dd') FROM \"t\""
                ),
                arguments(
                        "oracle dynamic interval",
                        new ToOracle(),
                        "SELECT DATE_ADD(`d`,INTERVAL ? DAY) FROM `t`",
                        "SELECT \"d\"+NUMTODSINTERVAL(?,'DAY') FROM \"t\""
                ),
                arguments(
                        "dameng locate date format and group concat",
                        new ToDM(),
                        "SELECT LOCATE('a',`name`),GROUP_CONCAT(`name`),"
                                + "DATE_FORMAT(`d`,'%Y-%m-%d %H:%i:%s') FROM `t`",
                        "SELECT INSTR(\"name\",'a'),"
                                + "LISTAGG(\"name\",',') WITHIN GROUP(ORDER BY NULL),"
                                + "TO_CHAR(\"d\",'yyyy-mm-dd HH24:mi:SS') FROM \"t\""
                ),
                arguments(
                        "dameng group concat ignores mysql all keyword",
                        new ToDM(),
                        "SELECT GROUP_CONCAT(ALL `name` SEPARATOR '|') FROM `t`",
                        "SELECT LISTAGG(\"name\",'|') WITHIN GROUP(ORDER BY NULL) FROM \"t\""
                ),
                arguments(
                        "dameng extract returns numeric values",
                        new ToDM(),
                        "SELECT EXTRACT(QUARTER FROM `d`),EXTRACT(WEEK FROM `d`) FROM `t`",
                        "SELECT TO_NUMBER(TO_CHAR(\"d\",'q')),"
                                + "TO_NUMBER(TO_CHAR(\"d\",'ww')) FROM \"t\""
                ),
                arguments(
                        "dameng dynamic interval and date difference",
                        new ToDM(),
                        "SELECT DATEDIFF(`a`,`b`),"
                                + "DATE_ADD(`d`,INTERVAL ? DAY) FROM `t`",
                        "SELECT TRUNC(CAST(\"a\" AS DATE))-"
                                + "TRUNC(CAST(\"b\" AS DATE)),"
                                + "\"d\"+NUMTODSINTERVAL(?,'DAY') FROM \"t\""
                ),
                arguments(
                        "clickhouse string null and calendar functions",
                        new ToClickHouse(),
                        "SELECT LPAD(`name`,5,'x'),RPAD(`name`,5,'x'),SPACE(3),"
                                + "ISNULL(`a`),DATEDIFF(`a`,`b`) FROM `t`",
                        "SELECT leftPadUTF8(toString(\"name\"),5,toString('x')),"
                                + "rightPadUTF8(toString(\"name\"),5,toString('x')),"
                                + "leftPadUTF8(' ',3,' '),isNull(\"a\"),"
                                + "dateDiff('day',\"b\",\"a\") FROM \"t\""
                ),
                arguments(
                        "clickhouse weekday and unix functions",
                        new ToClickHouse(),
                        "SELECT WEEKDAY(`d`),DAYOFWEEK(`d`),DATE(`d`),TIMESTAMP(`d`),"
                                + "UNIX_TIMESTAMP(`d`),FROM_UNIXTIME(`n`) FROM `t`",
                        "SELECT toDayOfWeek(\"d\")-1,"
                                + "(toDayOfWeek(\"d\")%7)+1,toDate(\"d\"),"
                                + "toDateTime(\"d\"),toUnixTimestamp(\"d\"),"
                                + "fromUnixTimestamp(\"n\") FROM \"t\""
                )
        );
    }

    private static Stream<Arguments> dmlContracts() {
        return Stream.of(
                arguments(
                        "postgresql insert",
                        new ToPostgreSQL(),
                        "INSERT INTO `account`(`id`,`name`)VALUES(?,?)",
                        "INSERT INTO \"account\"(\"id\",\"name\")VALUES(?,?)"
                ),
                arguments(
                        "sqlserver update",
                        new ToSQLServer(),
                        "UPDATE `account` SET `name`=? WHERE `id`=?",
                        "UPDATE \"account\" SET \"name\"=? WHERE \"id\"=?"
                ),
                arguments(
                        "oracle multi-row insert",
                        new ToOracle(),
                        "INSERT INTO `account`(`id`,`name`)VALUES(?,?),(?,?)",
                        "INSERT ALL INTO \"account\"(\"id\",\"name\")VALUES(?,?) "
                                + "INTO \"account\"(\"id\",\"name\")VALUES(?,?) "
                                + "SELECT 1 FROM DUAL"
                ),
                arguments(
                        "dameng delete",
                        new ToDM(),
                        "DELETE FROM `account` WHERE `id`=?",
                        "DELETE FROM \"account\" WHERE \"id\"=?"
                ),
                arguments(
                        "clickhouse query",
                        new ToClickHouse(),
                        "SELECT `a`.`id` FROM `a` INNER JOIN `b` "
                                + "ON `a`.`id`=`b`.`a_id` "
                                + "WHERE `a`.`active`=? ORDER BY `a`.`id` LIMIT 10",
                        "SELECT \"a\".\"id\" FROM \"a\" INNER JOIN \"b\" "
                                + "ON \"a\".\"id\"=\"b\".\"a_id\" "
                                + "WHERE \"a\".\"active\"=? "
                                + "ORDER BY \"a\".\"id\" LIMIT 10"
                )
        );
    }

    private static Stream<ToSQL> doubleQuoteDialects() {
        return Stream.of(
                new ToSQLite(),
                new ToPostgreSQL(),
                new ToSQLServer(),
                new ToOracle(),
                new ToDM(),
                new ToClickHouse()
        );
    }

    private static Stream<ToSQL> nonMysqlSqlDialects() {
        return Stream.of(
                new ToPostgreSQL(),
                new ToSQLServer(),
                new ToSQLServer08(),
                new ToOracle(),
                new ToOracle11(),
                new ToDM(),
                new ToClickHouse(),
                new ToTdEngine(),
                new ToIoTDB()
        );
    }

    private static Stream<Arguments> locatePositionDialects() {
        return Stream.of(
                arguments(new ToSQLServer(), "MSSQLServer"),
                arguments(new ToOracle(), "Oracle"),
                arguments(new ToDM(), "Oracle")
        );
    }

    private static Stream<Arguments> truncateFormulaDialects() {
        return Stream.of(
                arguments(new ToSQLServer(), "MSSQLServer"),
                arguments(new ToPostgreSQL(), "PostgreSQL"),
                arguments(new ToOracle(), "Oracle"),
                arguments(new ToDM(), "Oracle")
        );
    }

    private static Stream<Arguments> substringPositionDialects() {
        return Stream.of(
                arguments(new ToSQLServer(), "MSSQLServer", false),
                arguments(new ToOracle(), "Oracle", true),
                arguments(new ToDM(), "Oracle", true)
        );
    }

    private static Stream<ToSQL> nonMysqlRelationalDialects() {
        return Stream.of(
                new ToPostgreSQL(),
                new ToSQLServer(),
                new ToSQLServer08(),
                new ToOracle(),
                new ToOracle11(),
                new ToDM(),
                new ToClickHouse()
        );
    }

    private static Stream<ToSQL> legacyPaginationDialects() {
        return Stream.of(new ToOracle11(), new ToSQLServer08());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("functionContracts")
    void translatesDialectFunctionContracts(
            String name,
            ToSQL dialect,
            String mysqlSql,
            String expected
    ) throws Exception {
        assertEquals(expected, translate(mysqlSql, dialect));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("dmlContracts")
    void translatesPortableDmlContracts(
            String name,
            ToSQL dialect,
            String mysqlSql,
            String expected
    ) throws Exception {
        assertEquals(expected, translate(mysqlSql, dialect));
    }

    @Test
    void findInSetParameterIsScannedOnlyForRenderedPlaceholders()
            throws Exception {
        PackageStatement statement = parse(
                "SELECT FIND_IN_SET(@arg(needle),@arg(list)) FROM `account`"
        );
        Map<String, Object> args = new HashMap<>();
        args.put("needle", "a");
        args.put("list", "a,b");
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);

        assertEquals(
                "SELECT CASE WHEN ? IS NULL OR ? IS NULL THEN NULL "
                        + "WHEN CAST(? AS TEXT)='' THEN 0 ELSE COALESCE("
                        + "ARRAY_POSITION(STRING_TO_ARRAY(CAST(? AS TEXT) , ','),"
                        + "CAST(? AS TEXT)),0) END FROM \"account\"",
                new ToPostgreSQL().toStr(statement, assist, null)
        );
        ArgInvoker argInvoker =
                (ArgInvoker) assist.getInvoker(ArgInvoker.FUNCTION);
        assertEquals(
                "needle,list,list,list,needle",
                argInvoker.getParamInfoList().stream()
                        .map(ArgInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
    }

    @Test
    void generatedFindInSetPlaceholdersMatchScannedParameters()
            throws Exception {
        List<ToSQL> dialects = Arrays.asList(
                new ToPostgreSQL(),
                new ToSQLServer(),
                new ToOracle(),
                new ToDM(),
                new ToClickHouse()
        );
        for (ToSQL dialect : dialects) {
            PackageStatement statement = parse(
                    "SELECT FIND_IN_SET(@arg(needle),@arg(list)) FROM `account`"
            );
            Map<String, Object> args = new HashMap<>();
            args.put("needle", "a");
            args.put("list", "a,b");
            Map<Class, Object> custom = new HashMap<>();
            custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
            Assist assist = new Assist(
                    new DefaultInvokerFactory(),
                    custom
            );

            String sql = dialect.toStr(statement, assist, null);
            long placeholderCount = sql.chars()
                    .filter(character -> character == '?')
                    .count();
            ArgInvoker argInvoker =
                    (ArgInvoker) assist.getInvoker(ArgInvoker.FUNCTION);
            assertEquals(
                    placeholderCount,
                    argInvoker.getParamInfoList().size(),
                    dialect.getName() + ": " + sql
            );
        }
    }

    @Test
    void allDialectFormulasKeepPlaceholdersAndScannedParamsAligned()
            throws Exception {
        List<String> sqlList = Arrays.asList(
                "SELECT REPEAT(@arg(value),@arg(count))",
                "SELECT LPAD(@arg(value),@arg(length),@arg(pad))",
                "SELECT RPAD(@arg(value),@arg(length),@arg(pad))",
                "SELECT TRUNCATE(@arg(value),@arg(scale))",
                "SELECT LOCATE(@arg(needle),@arg(value),@arg(position))",
                "SELECT FIND_IN_SET(@arg(needle),@arg(value))",
                "SELECT SUBSTR(@arg(value),@arg(start))",
                "SELECT LAST_DAY(@arg(dayValue))",
                "SELECT WEEKDAY(@arg(dayValue)),DAYOFWEEK(@arg(dayValue))",
                "SELECT DATEDIFF(@arg(firstDay),@arg(secondDay))",
                "SELECT DATE_ADD(@arg(dayValue),INTERVAL @arg(count) DAY)",
                "SELECT @arg(a)&@arg(b),@arg(a)|@arg(b),@arg(a)^@arg(b)",
                "SELECT @arg(a)<<@arg(b),@arg(a)>>@arg(b)",
                "SELECT GROUP_CONCAT(@arg(value) ORDER BY @arg(sort) SEPARATOR @arg(sep))",
                "SELECT DATE_FORMAT(@arg(dayValue),'%Y-%m-%d %H:%i:%s')",
                "SELECT STR_TO_DATE(@arg(value),'%Y-%m-%d')",
                "SELECT CONCAT(@arg(a),@arg(b),@arg(c)),"
                        + "CONCAT_WS(@arg(sep),@arg(a),@arg(b))"
        );
        List<String> mismatches = new ArrayList<>();
        for (ToSQL dialect : sqlDialects()) {
            for (String mysqlSql : sqlList) {
                PackageStatement statement = parse(mysqlSql);
                Map<String, Object> args = new HashMap<>();
                args.put("value", "x");
                args.put("count", 2);
                args.put("length", 5);
                args.put("pad", "p");
                args.put("scale", 1);
                args.put("needle", "a");
                args.put("position", 2);
                args.put("start", 2);
                args.put("dayValue", "2020-01-01");
                args.put("firstDay", "2020-01-02");
                args.put("secondDay", "2020-01-01");
                args.put("sort", "x");
                args.put("sep", "|");
                args.put("a", "a");
                args.put("b", "b");
                args.put("c", "c");
                Map<Class, Object> custom = new HashMap<>();
                custom.put(
                        ObjectWrapper.class,
                        ObjectWrapper.wrapper(args)
                );
                Assist assist = new Assist(
                        new DefaultInvokerFactory(),
                        custom
                );
                try {
                    String sql = dialect.toStr(statement, assist, null);
                    long placeholderCount = sql.chars()
                            .filter(character -> character == '?')
                            .count();
                    ArgInvoker argInvoker =
                            (ArgInvoker) assist.getInvoker(
                                    ArgInvoker.FUNCTION
                            );
                    if (placeholderCount
                            != argInvoker.getParamInfoList().size()) {
                        mismatches.add(
                                dialect.getName()
                                        + " placeholders="
                                        + placeholderCount
                                        + " params="
                                        + argInvoker.getParamInfoList().size()
                                        + " sql="
                                        + sql
                        );
                    }
                } catch (AntlrException exception) {
                    // 方言明确拒绝的语法不参与参数个数校验。
                }
            }
        }
        assertEquals(Collections.emptyList(), mismatches);
    }

    private List<ToSQL> sqlDialects() {
        return Arrays.asList(
                new ToMySQL(),
                new ToSQLite(),
                new ToPostgreSQL(),
                new ToSQLServer(),
                new ToSQLServer08(),
                new ToOracle(),
                new ToOracle11(),
                new ToDM(),
                new ToClickHouse()
        );
    }

    @ParameterizedTest(name = "escapes quoted identifier: {0}")
    @MethodSource("doubleQuoteDialects")
    void escapesDoubleQuotesInsideIdentifiers(ToSQL dialect) throws Exception {
        assertEquals(
                "SELECT \"a\"\"b\" FROM \"t\"",
                translate("SELECT `a\"b` FROM `t`", dialect)
        );
    }

    @ParameterizedTest(name = "rejects REPLACE INTO: {0}")
    @MethodSource("nonMysqlSqlDialects")
    void rejectsReplaceWithoutConflictTarget(ToSQL dialect) {
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "REPLACE INTO `account`(`id`,`name`)VALUES(?,?)",
                        dialect
                )
        );
    }

    @Test
    void mysqlReplaceRemainsSupported() throws Exception {
        assertEquals(
                "REPLACE INTO `account`(`id`,`name`)VALUES(?,?)",
                translate(
                        "REPLACE INTO `account`(`id`,`name`)VALUES(?,?)",
                        new ToMySQL()
                )
        );
    }

    @Test
    void sqlServerRejectsUnsupportedStrToDateFormat() {
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT STR_TO_DATE(`s`,'%M %d %Y') FROM `t`",
                        new ToSQLServer()
                )
        );
    }

    @Test
    void oracle11RejectsFeaturesAddedAfterOracle11g() {
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT `id` FROM `account` FOR UPDATE SKIP LOCKED",
                        new ToOracle11()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT SUM(`amount`) OVER `w` FROM `account` "
                                + "WINDOW `w` AS (PARTITION BY `dept_id`)",
                        new ToOracle11()
                )
        );
    }

    @Test
    void sqlServerAddsRequiredOrderByForOffsetFetch() throws Exception {
        assertEquals(
                "SELECT \"id\" FROM \"account\" "
                        + "ORDER BY (select 0) OFFSET 0 ROWS FETCH NEXT 10 ROWS ONLY",
                translate(
                        "SELECT `id` FROM `account` LIMIT 10",
                        new ToSQLServer()
                )
        );
    }

    @Test
    void sqlServerUsesExecutableNativeExpressions() throws Exception {
        assertEquals(
                "SELECT CAST(DATEADD(dd,-DATEPART(dd,DATEADD(m,1,'2020-01-31')),"
                        + "DATEADD(m,1,'2020-01-31')) AS DATE),LOG(8)/LOG(2),"
                        + "LOG(8)/LOG(2),(5%2),CASE WHEN 'a' IS NULL OR "
                        + "'b' IS NULL THEN NULL WHEN 'a'<'b' THEN -1 WHEN "
                        + "'a'>'b' THEN 1 ELSE 0 END,RAND(7),"
                        + "CAST('x' AS NVARCHAR(MAX))",
                translate(
                        "SELECT LAST_DAY('2020-01-31'),LOG(2,8),LOG2(8),"
                                + "MOD(5,2),STRCMP('a','b'),RAND(7),"
                                + "CAST('x' AS CHAR)",
                        new ToSQLServer()
                )
        );
        assertEquals(
                "SELECT CASE WHEN \"a\" IS NULL OR \"b\" IS NULL THEN NULL "
                        + "ELSE CONCAT(\"a\",\"b\") END,"
                        + "CONCAT_WS('-',\"a\",\"b\") FROM \"t\"",
                translate(
                        "SELECT CONCAT(`a`,`b`),CONCAT_WS('-',`a`,`b`) FROM `t`",
                        new ToSQLServer()
                )
        );
        assertEquals(
                "SELECT CONVERT(NVARCHAR(MAX),\"d\"),"
                        + "FORMAT(\"d\",'yyyy-MM-dd'),"
                        + "CONVERT(DECIMAL(38,10),\"s\"),"
                        + "CONVERT(DATE,\"s\",23),"
                        + "CONVERT(DATETIME,\"s\",120) FROM \"t\"",
                translate(
                        "SELECT TO_CHAR(`d`),TO_CHAR(`d`,'YYYY-MM-DD'),"
                                + "TO_NUMBER(`s`),"
                                + "TO_DATE(`s`,'YYYY-MM-DD'),"
                                + "TO_TIMESTAMP(`s`,'YYYY-MM-DD HH24:MI:SS') "
                                + "FROM `t`",
                        new ToSQLServer()
                )
        );
    }

    @Test
    void postgresqlUsesNativeTypesNullConcatAndIsoWeek() throws Exception {
        assertEquals(
                "SELECT CAST((TO_CHAR(\"d\",'IW')) AS INTEGER),"
                        + "CLOCK_TIMESTAMP(),LOCALTIME,"
                        + "CAST(\"a\" AS TEXT)||CAST(\"b\" AS TEXT),"
                        + "CAST(\"a\" AS REAL),"
                        + "CAST(\"a\" AS DOUBLE PRECISION),"
                        + "CAST(\"a\" AS DATE),CAST(\"a\" AS TIMESTAMP) "
                        + "FROM \"t\"",
                translate(
                        "SELECT WEEKOFYEAR(`d`),SYSDATE(),CURTIME(),"
                                + "CONCAT(`a`,`b`),CAST(`a` AS FLOAT),"
                                + "CAST(`a` AS DOUBLE),CONVERT(`a`,DATE),"
                                + "CONVERT(`a`,DATETIME) FROM `t`",
                        new ToPostgreSQL()
                )
        );
    }

    @Test
    void oracleAvoidsDecodeNullDriftAndUsesSafeConcat() throws Exception {
        assertEquals(
                "SELECT TO_NUMBER(TO_CHAR(\"d\",'IW')),"
                        + "CASE WHEN \"a\" IS NULL OR \"b\" IS NULL THEN NULL "
                        + "ELSE \"a\"||\"b\" END,"
                        + "CASE WHEN '-' IS NULL THEN NULL ELSE SUBSTR("
                        + "CASE WHEN \"a\" IS NULL THEN '' ELSE '-'||\"a\" END"
                        + "||CASE WHEN \"b\" IS NULL THEN '' ELSE '-'||\"b\" END"
                        + ",LENGTH('-')+1) END FROM \"t\"",
                translate(
                        "SELECT WEEKOFYEAR(`d`),CONCAT(`a`,`b`),"
                                + "CONCAT_WS('-',`a`,`b`) FROM `t`",
                        new ToOracle()
                )
        );
        assertEquals(
                "SELECT CASE \"a\" WHEN 1 THEN 'x' ELSE 'y' END FROM \"t\"",
                translate(
                        "SELECT CASE `a` WHEN 1 THEN 'x' ELSE 'y' END FROM `t`",
                        new ToOracle()
                )
        );
    }

    @Test
    void clickHouseFormatsAndParsesWithMysqlDirectives() throws Exception {
        assertEquals(
                "SELECT formatDateTime(\"d\",'%Y-%m-%d %H:%i:%s'),"
                        + "toDate(parseDateTime(\"s\",'%Y-%m-%d')),"
                        + "formatDateTime(fromUnixTimestamp(\"n\"),'%Y-%m-%d'),"
                        + "toUnixTimestamp(now()),toISOWeek(\"d\") FROM \"t\"",
                translate(
                        "SELECT DATE_FORMAT(`d`,'%Y-%m-%d %H:%i:%s'),"
                                + "STR_TO_DATE(`s`,'%Y-%m-%d'),"
                                + "FROM_UNIXTIME(`n`,'%Y-%m-%d'),"
                                + "UNIX_TIMESTAMP(),WEEKOFYEAR(`d`) FROM `t`",
                        new ToClickHouse()
                )
        );
    }

    @Test
    void clickHouseTranslatesOracleStyleConversions() throws Exception {
        assertEquals(
                "SELECT toString(\"d\"),formatDateTime(\"d\",'%Y-%m-%d'),"
                        + "toDecimal64(\"s\",0),"
                        + "toDate(parseDateTime(\"s\",'%Y-%m-%d')),"
                        + "parseDateTime(\"s\",'%Y-%m-%d %H:%i:%S') FROM \"t\"",
                translate(
                        "SELECT TO_CHAR(`d`),TO_CHAR(`d`,'YYYY-MM-DD'),"
                                + "TO_NUMBER(`s`),TO_DATE(`s`,'YYYY-MM-DD'),"
                                + "TO_TIMESTAMP(`s`,'YYYY-MM-DD HH24:MI:SS') "
                                + "FROM `t`",
                        new ToClickHouse()
                )
        );
    }

    @Test
    void clickHouseGroupConcatKeepsOrderAndNullSemantics() throws Exception {
        String ordered = translate(
                "SELECT GROUP_CONCAT(`name` ORDER BY `id` DESC SEPARATOR '|') FROM `t`",
                new ToClickHouse()
        );
        assertTrue(ordered.startsWith(
                "SELECT if(empty(arrayMap(x -> ifNull(x,''),"
                        + "arrayFilter(x -> isNotNull(x),"
        ));
        assertTrue(ordered.contains(
                "arrayReverseSort(x -> x.2,"
                        + "groupArray((toString(\"name\"),\"id\"))))"
        ));
        assertTrue(ordered.endsWith(",'|')) FROM \"t\""));
        assertBalancedParentheses(ordered);

        assertEquals(
                "SELECT if(empty(arrayMap(x -> ifNull(x,''),"
                        + "arrayFilter(x -> isNotNull(x),"
                        + "groupUniqArray(toString(\"name\"))))),NULL,"
                        + "arrayStringConcat(arrayMap(x -> ifNull(x,''),"
                        + "arrayFilter(x -> isNotNull(x),"
                        + "groupUniqArray(toString(\"name\")))),',')) FROM \"t\"",
                translate(
                        "SELECT GROUP_CONCAT(DISTINCT `name`) FROM `t`",
                        new ToClickHouse()
                )
        );
    }

    @Test
    void dialectSemanticsThatCannotBePreservedFailFast() {
        List<ToSQL> distinctGroupConcatDialects = Arrays.asList(
                new ToSQLServer(),
                new ToOracle(),
                new ToDM()
        );
        for (ToSQL dialect : distinctGroupConcatDialects) {
            assertThrows(
                    AntlrException.class,
                    () -> translate(
                            "SELECT GROUP_CONCAT(DISTINCT `name`) FROM `t`",
                            dialect
                    )
            );
        }

        List<ToSQL> distinctOrderedDialects = Arrays.asList(
                new ToPostgreSQL(),
                new ToClickHouse()
        );
        for (ToSQL dialect : distinctOrderedDialects) {
            assertThrows(
                    AntlrException.class,
                    () -> translate(
                            "SELECT GROUP_CONCAT(DISTINCT `name` "
                                    + "ORDER BY `id`) FROM `t`",
                            dialect
                    )
            );
        }
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT GROUP_CONCAT(`name` ORDER BY `a` ASC,`b` DESC) "
                                + "FROM `t`",
                        new ToClickHouse()
                )
        );

        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT REVERSE(`name`) FROM `t`",
                        new ToOracle()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT CAST(`name` AS TIME) FROM `t`",
                        new ToOracle()
                )
        );

        List<ToSQL> seededRandDialects = Arrays.asList(
                new ToPostgreSQL(),
                new ToOracle(),
                new ToClickHouse()
        );
        for (ToSQL dialect : seededRandDialects) {
            assertThrows(
                    AntlrException.class,
                    () -> translate("SELECT RAND(7)", dialect)
            );
        }

        List<ToSQL> formatDialects = Arrays.asList(
                new ToPostgreSQL(),
                new ToSQLServer(),
                new ToOracle(),
                new ToDM(),
                new ToClickHouse()
        );
        for (ToSQL dialect : formatDialects) {
            assertThrows(
                    AntlrException.class,
                    () -> translate(
                            "SELECT DATE_FORMAT(`d`,`pattern`) FROM `t`",
                            dialect
                    )
            );
        }
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT DATE_FORMAT(`d`,'%Y-%j') FROM `t`",
                        new ToSQLServer()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT TO_NUMBER(`value`,'9,999.99')",
                        new ToSQLServer()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT TO_NUMBER(`value`,'9,999.99')",
                        new ToClickHouse()
                )
        );
    }

    @Test
    void sqlServer08RejectsFunctionsFromNewerVersions() {
        List<String> sqlList = Arrays.asList(
                "SELECT GROUP_CONCAT(`name`) FROM `t`",
                "SELECT DATE_FORMAT(`d`,'%Y-%m-%d') FROM `t`",
                "SELECT FROM_UNIXTIME(`n`,'%Y-%m-%d') FROM `t`",
                "SELECT CONCAT_WS('-',`a`,`b`) FROM `t`"
        );
        for (String sql : sqlList) {
            assertThrows(
                    AntlrException.class,
                    () -> translate(sql, new ToSQLServer08()),
                    sql
            );
        }
    }

    @Test
    void mysqlSeededRandAndPublicFunctionsRemainAvailable() throws Exception {
        assertEquals(
                "SELECT RAND(7)",
                translate("SELECT RAND(7)", new ToMySQL())
        );
        assertEquals(
                "SELECT RAND(7)",
                translate("SELECT RAND(7)", new ToDM())
        );
    }

    @Test
    void locateGuardsNonPositiveSearchPositions() throws Exception {
        List<ToSQL> dialects = Arrays.asList(
                new ToPostgreSQL(),
                new ToSQLServer(),
                new ToOracle(),
                new ToDM(),
                new ToClickHouse()
        );
        for (ToSQL dialect : dialects) {
            String sql = translate(
                    "SELECT LOCATE(?,?,?)",
                    dialect
            );
            assertTrue(sql.contains("<=0 THEN 0"), sql);
            assertBalancedParentheses(sql);
        }
    }

    @ParameterizedTest(name = "locate runtime semantics: {0}")
    @MethodSource("locatePositionDialects")
    void locateRuntimeSemanticsMatchMysql(
            ToSQL dialect,
            String mode
    ) throws Exception {
        String url = "jdbc:h2:mem:locate_" + mode.toLowerCase()
                + "_" + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=" + mode;
        String sql = translate(
                "SELECT LOCATE('b','abc',0),LOCATE('b','abc',-1),"
                        + "LOCATE('b','abc',2),"
                        + "LOCATE(NULL,'abc',2),LOCATE('a',NULL,0)",
                dialect
        );
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue(resultSet.next());
            assertEquals(0, resultSet.getInt(1), sql);
            assertEquals(0, resultSet.getInt(2), sql);
            assertEquals(2, resultSet.getInt(3), sql);
            assertNull(resultSet.getObject(4), sql);
            assertNull(resultSet.getObject(5), sql);
        }
    }

    @Test
    void sqlServerDateArithmeticParametersFollowOutputOrder() throws Exception {
        PackageStatement statement = parse(
                "SELECT DATE_ADD(@arg(dayValue),INTERVAL @arg(count) DAY),"
                        + "DATE_SUB(@arg(dayValue),INTERVAL @arg(count) DAY) FROM `t`"
        );
        Map<String, Object> args = new HashMap<>();
        args.put("dayValue", "2020-01-01");
        args.put("count", 2);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);

        assertEquals(
                "SELECT DATEADD(dd,?,?),DATEADD(dd,-(?),?) FROM \"t\"",
                new ToSQLServer().toStr(statement, assist, null)
        );
        ArgInvoker argInvoker =
                (ArgInvoker) assist.getInvoker(ArgInvoker.FUNCTION);
        assertEquals(
                "count,dayValue,count,dayValue",
                argInvoker.getParamInfoList().stream()
                        .map(ArgInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
    }

    @Test
    void clickHouseGroupConcatParametersFollowOutputOrder() throws Exception {
        PackageStatement statement = parse(
                "SELECT GROUP_CONCAT(@arg(value) ORDER BY @arg(sort) DESC "
                        + "SEPARATOR @arg(sep)) FROM `t`"
        );
        Map<String, Object> args = new HashMap<>();
        args.put("value", "name");
        args.put("sort", "id");
        args.put("sep", "|");
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);

        String sql = new ToClickHouse().toStr(statement, assist, null);
        assertBalancedParentheses(sql);
        ArgInvoker argInvoker =
                (ArgInvoker) assist.getInvoker(ArgInvoker.FUNCTION);
        assertEquals(
                "value,sort,value,sort,sep",
                argInvoker.getParamInfoList().stream()
                        .map(ArgInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
    }

    @ParameterizedTest(name = "truncate negative values: {0}")
    @MethodSource("truncateFormulaDialects")
    void truncateFormulaMatchesMysqlForNegativeValues(
            ToSQL dialect,
            String mode
    ) throws Exception {
        String url = "jdbc:h2:mem:truncate_" + mode.toLowerCase()
                + "_" + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=" + mode;
        String sql = translate(
                "SELECT TRUNCATE(-1.25,1),TRUNCATE(1.25,1),"
                        + "TRUNCATE(123.45,-1),TRUNCATE(-123.45,-1),"
                        + "TRUNCATE(NULL,1)",
                dialect
        );
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue(resultSet.next());
            assertEquals(-1.2d, resultSet.getDouble(1), 0.0000001d);
            assertEquals(1.2d, resultSet.getDouble(2), 0.0000001d);
            assertEquals(120d, resultSet.getDouble(3), 0.0000001d);
            assertEquals(-120d, resultSet.getDouble(4), 0.0000001d);
            assertNull(resultSet.getObject(5));
        }
    }

    @ParameterizedTest(name = "substring position semantics: {0}")
    @MethodSource("substringPositionDialects")
    void substringPositionMatchesMysqlForNegativeAndZeroPositions(
            ToSQL dialect,
            String mode,
            boolean oracleEmptyString
    ) throws Exception {
        String url = "jdbc:h2:mem:substring_" + mode.toLowerCase()
                + "_" + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=" + mode;
        String sql = translate(
                "SELECT SUBSTR('abcdef',-3),SUBSTR('abcdef',-3,2),"
                        + "SUBSTR('abcdef',-9,2),SUBSTR('abcdef',0,2),"
                        + "SUBSTR(NULL,-3)",
                dialect
        );
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue(resultSet.next());
            assertEquals("def", resultSet.getString(1), sql);
            assertEquals("de", resultSet.getString(2), sql);
            if (oracleEmptyString) {
                assertNull(resultSet.getString(3), sql);
                assertNull(resultSet.getString(4), sql);
            } else {
                assertEquals("", resultSet.getString(3), sql);
                assertEquals("", resultSet.getString(4), sql);
            }
            assertNull(resultSet.getString(5), sql);
        }
    }

    @Test
    void findInSetExpressionsMatchMysqlIndexes() throws Exception {
        assertFindInSet(
                new ToSQLServer(),
                "MSSQLServer"
        );
        assertFindInSet(
                new ToOracle(),
                "Oracle"
        );
        assertFindInSet(
                new ToDM(),
                "Oracle"
        );
    }

    private void assertFindInSet(ToSQL dialect, String mode) throws Exception {
        String url = "jdbc:h2:mem:find_" + mode.toLowerCase()
                + "_" + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=" + mode;
        try (Connection connection = DriverManager.getConnection(url, "sa", "")) {
            assertFindInSet(connection, dialect, "a", 1);
            assertFindInSet(connection, dialect, "b", 2);
            assertFindInSet(connection, dialect, "c", 3);
            assertFindInSet(connection, dialect, "z", 0);
            assertFindInSetResult(
                    connection,
                    dialect,
                    "SELECT FIND_IN_SET(NULL,'a,b')",
                    null
            );
            assertFindInSetResult(
                    connection,
                    dialect,
                    "SELECT FIND_IN_SET('a',NULL)",
                    null
            );
            assertFindInSetResult(
                    connection,
                    dialect,
                    "SELECT FIND_IN_SET('a,b','a,b,c')",
                    0
            );
        }
    }

    private void assertFindInSet(
            Connection connection,
            ToSQL dialect,
            String needle,
            int expected
    ) throws Exception {
        String sql = translate(
                "SELECT FIND_IN_SET('" + needle + "','a,b,c')",
                dialect
        );
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue(resultSet.next());
            assertEquals(expected, resultSet.getInt(1), sql);
        }
    }

    private void assertFindInSetResult(
            Connection connection,
            ToSQL dialect,
            String mysqlSql,
            Integer expected
    ) throws Exception {
        String sql = translate(mysqlSql, dialect);
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue(resultSet.next());
            if (expected == null) {
                assertNull(resultSet.getObject(1), sql);
            } else {
                assertEquals(expected.intValue(), resultSet.getInt(1), sql);
            }
        }
    }

    @ParameterizedTest(name = "rejects MySQL-only syntax: {0}")
    @MethodSource("nonMysqlRelationalDialects")
    void relationalDialectsRejectMysqlOnlySyntax(ToSQL dialect) {
        List<String> sqlList = Arrays.asList(
                "INSERT INTO `t`(`a`)VALUES(1) ON DUPLICATE KEY UPDATE `a`=1",
                "INSERT LOW_PRIORITY INTO `t`(`a`)VALUES(1)",
                "UPDATE `t` SET `a`=1 ORDER BY `a` LIMIT 1",
                "DELETE FROM `t` ORDER BY `a` LIMIT 1",
                "SELECT * FROM `t` PARTITION (`p0`)",
                "SELECT `a` INTO @var FROM `t`",
                "LOAD DATA INFILE '/tmp/a.csv' INTO TABLE `t`",
                "SELECT /*+ MAX_EXECUTION_TIME(1) */ `a` FROM `t`",
                "SELECT MATCH(`a`) AGAINST('x') FROM `t`",
                "SELECT * FROM JSON_TABLE(`p`,'$[*]' COLUMNS("
                        + "`a` INT PATH '$')) AS `jt`",
                "SELECT 0xFF"
        );
        for (String sql : sqlList) {
            assertThrows(
                    AntlrException.class,
                    () -> translate(sql, dialect),
                    dialect.getName() + " should reject: " + sql
            );
        }
    }

    @ParameterizedTest(name = "legacy pagination is stable: {0}")
    @MethodSource("legacyPaginationDialects")
    void legacyPaginationRendersStableSql(ToSQL dialect) throws Exception {
        PackageStatement statement = parse(
                "SELECT `name` FROM `account` ORDER BY `id` LIMIT 5,10"
        );
        String first = dialect.toStr(statement, null, null);
        String second = dialect.toStr(statement, null, null);

        assertEquals(first, second);
    }

    @Test
    void tdEngineQueryRendersAndScansParametersInOutputOrder()
            throws Exception {
        PackageStatement parsed = parse(
                "SELECT @arg(selected) FROM `sensor` WHERE `temp`>@arg(threshold)"
        );
        TdQueryStatement tdQuery = copyToTdQuery(
                (QueryStatement) parsed.getStatement()
        );
        Map<String, Object> args = new HashMap<>();
        args.put("selected", "temp");
        args.put("threshold", 20);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);

        assertEquals(
                "SELECT ? FROM `sensor` WHERE `temp`>?",
                new ToTdEngine().toStr(tdQuery, assist, null)
        );
        ArgInvoker argInvoker =
                (ArgInvoker) assist.getInvoker(ArgInvoker.FUNCTION);
        assertEquals(
                "selected,threshold",
                argInvoker.getParamInfoList().stream()
                        .map(ArgInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
    }

    private TdQueryStatement copyToTdQuery(QueryStatement source) {
        TdQueryStatement target = new TdQueryStatement();
        target.setSelectStatement(source.getSelectStatement());
        target.setSelectIntoStatement(source.getSelectIntoStatement());
        target.setFromStatement(source.getFromStatement());
        target.setWhereStatement(source.getWhereStatement());
        target.setGroupStatement(source.getGroupStatement());
        target.setHavingStatement(source.getHavingStatement());
        target.setWindowStatement(source.getWindowStatement());
        target.setOrderStatement(source.getOrderStatement());
        target.setLimitStatement(source.getLimitStatement());
        target.setUnionStatement(source.getUnionStatement());
        target.setForUpdateStatement(source.getForUpdateStatement());
        return target;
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

    private void assertBalancedParentheses(String sql) {
        int depth = 0;
        for (int i = 0; i < sql.length(); i++) {
            char character = sql.charAt(i);
            if (character == '(') {
                depth++;
            } else if (character == ')') {
                depth--;
                assertTrue(depth >= 0, sql);
            }
        }
        assertEquals(0, depth, sql);
    }
}
