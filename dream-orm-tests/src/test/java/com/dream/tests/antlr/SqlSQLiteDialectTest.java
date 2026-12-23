package com.dream.tests.antlr;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToSQLite;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.ArgInvoker;
import com.dream.util.common.ObjectWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * SQLite 方言测试。
 * 覆盖标识符、分页、集合、窗口、日期、字符串、JSON 和基础 DML 的等价转换。
 */
class SqlSQLiteDialectTest {

    private static Stream<Arguments> translatedSql() {
        return Stream.of(
                arguments(
                        "identifiers and limit offset",
                        "SELECT `a`.`name` FROM `account` AS `a` LIMIT 5,10",
                        "SELECT \"a\".\"name\" FROM \"account\" AS \"a\" LIMIT 10 OFFSET 5"
                ),
                arguments(
                        "null safe equality and casts",
                        "SELECT `a`<=>`b`,CAST(`a` AS SIGNED),CAST(`a` AS CHAR),"
                                + "CAST(`a` AS JSON) FROM `account`",
                        "SELECT \"a\" IS \"b\",CAST(\"a\" AS INTEGER),"
                                + "CAST(\"a\" AS TEXT),JSON(\"a\") FROM \"account\""
                ),
                arguments(
                        "MySQL literals",
                        "SELECT X'FF',B'1010',0xFF,0b1010,_utf8mb4'中文',N'国家'",
                        "SELECT X'FF',X'0A',255,10,'中文','国家'"
                ),
                arguments(
                        "insert ignore and replace",
                        "INSERT IGNORE INTO `account`(`id`,`name`)VALUES(1,'a')",
                        "INSERT OR IGNORE INTO \"account\"(\"id\",\"name\")"
                                + "VALUES(1,'a')"
                ),
                arguments(
                        "basic replace",
                        "REPLACE INTO `account`(`id`,`name`)VALUES(1,'a')",
                        "REPLACE INTO \"account\"(\"id\",\"name\")"
                                + "VALUES(1,'a')"
                ),
                arguments(
                        "binary and binary collation",
                        "SELECT BINARY `name` FROM `account` "
                                + "WHERE `name` COLLATE utf8mb4_bin='A'",
                        "SELECT CAST(\"name\" AS BLOB) FROM \"account\" "
                                + "WHERE \"name\" COLLATE BINARY='A'"
                )
        );
    }

    private static Stream<Arguments> unsupportedSql() {
        return Stream.of(
                arguments(
                        "on duplicate key",
                        "INSERT INTO account(id,name)VALUES(1,'a') "
                                + "ON DUPLICATE KEY UPDATE name='b'"
                ),
                arguments(
                        "insert set",
                        "INSERT INTO account SET name='a'"
                ),
                arguments(
                        "replace modifier",
                        "REPLACE LOW_PRIORITY INTO account(id)VALUES(1)"
                ),
                arguments(
                        "update join",
                        "UPDATE account a JOIN profile p ON p.id=a.id SET a.name=p.name"
                ),
                arguments(
                        "delete limit",
                        "DELETE FROM account WHERE id>0 LIMIT 1"
                ),
                arguments(
                        "for update",
                        "SELECT id FROM account FOR UPDATE"
                ),
                arguments(
                        "for share",
                        "SELECT id FROM account FOR SHARE SKIP LOCKED"
                ),
                arguments(
                        "lateral",
                        "SELECT * FROM account a,LATERAL(SELECT 1) l"
                ),
                arguments(
                        "json value",
                        "SELECT JSON_VALUE(payload,'$.id') FROM account"
                ),
                arguments(
                        "json table",
                        "SELECT * FROM JSON_TABLE(payload,'$[*]' COLUMNS(id INT PATH '$.id')) jt"
                ),
                arguments(
                        "match against",
                        "SELECT id FROM article WHERE MATCH(title) AGAINST('x')"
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
                        "unsigned cast",
                        "SELECT CAST(id AS UNSIGNED) FROM account"
                ),
                arguments(
                        "convert using",
                        "SELECT CONVERT(name USING utf8mb4) FROM account"
                ),
                arguments(
                        "regexp",
                        "SELECT id FROM account WHERE name REGEXP '^a'"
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
                        "str to date",
                        "SELECT STR_TO_DATE(name,'%Y-%m-%d') FROM account"
                ),
                arguments(
                        "reverse",
                        "SELECT REVERSE(name) FROM account"
                ),
                arguments(
                        "seeded rand",
                        "SELECT RAND(7)"
                ),
                arguments(
                        "group concat distinct separator",
                        "SELECT GROUP_CONCAT(DISTINCT name SEPARATOR '|') FROM account"
                ),
                arguments(
                        "inline base window",
                        "SELECT SUM(amount) OVER(w ORDER BY id) FROM account "
                                + "WINDOW w AS (PARTITION BY dept_id)"
                ),
                arguments(
                        "quantified comparison",
                        "SELECT id FROM account WHERE id=ANY(SELECT id FROM profile)"
                ),
                arguments(
                        "composite interval",
                        "SELECT DATE_ADD(created_at,INTERVAL '1 2' DAY_HOUR) FROM account"
                )
        );
    }

    @ParameterizedTest(name = "SQLite translation: {0}")
    @MethodSource("translatedSql")
    void translatesSqliteSyntax(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input));
    }

    @ParameterizedTest(name = "SQLite rejects: {0}")
    @MethodSource("unsupportedSql")
    void rejectsSyntaxThatSqliteCannotPreserve(String name, String sql) {
        assertThrows(AntlrException.class, () -> translate(sql));
    }

    @Test
    void executesStringFunctionsWithMysqlSemantics() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            Object[] row = queryRow(
                    connection,
                    "SELECT LCASE('AbC'),UCASE('AbC'),"
                            + "CHAR_LENGTH('中文'),LENGTH('中文'),"
                            + "CONCAT('a',NULL,'b'),"
                            + "CONCAT_WS('-','a',NULL,'b',''),"
                            + "LEFT('abcdef',2),RIGHT('abcdef',2),"
                            + "SUBSTR('abcdef',2,3),SUBSTR('abcdef',0,2),"
                            + "SUBSTR('abcdef',-2,2),REPEAT('ab',3),SPACE(2),"
                            + "LPAD('abc',5,'0'),RPAD('abc',5,'x'),"
                            + "FIND_IN_SET('b','a,foo,b,c'),"
                            + "STRCMP('a','b'),LOCATE('b','abc'),"
                            + "LOCATE('b','abcabc',3),ASCII('A')"
            );

            assertEquals("abc", row[0]);
            assertEquals("ABC", row[1]);
            assertEquals(2L, number(row[2]));
            assertEquals(6L, number(row[3]));
            assertNull(row[4]);
            assertEquals("a-b-", row[5]);
            assertEquals("ab", row[6]);
            assertEquals("ef", row[7]);
            assertEquals("bcd", row[8]);
            assertEquals("", row[9]);
            assertEquals("ef", row[10]);
            assertEquals("ababab", row[11]);
            assertEquals("  ", row[12]);
            assertEquals("00abc", row[13]);
            assertEquals("abcxx", row[14]);
            assertEquals(3L, number(row[15]));
            assertEquals(-1L, number(row[16]));
            assertEquals(2L, number(row[17]));
            assertEquals(5L, number(row[18]));
            assertEquals(65L, number(row[19]));
            assertEquals(
                    "b|a",
                    queryRow(
                            connection,
                            "SELECT GROUP_CONCAT(name ORDER BY name DESC SEPARATOR '|') "
                                    + "FROM (SELECT 'a' name UNION ALL SELECT 'b') t"
                    )[0]
            );
        }
    }

    @Test
    void executesNumericOperatorsAndFunctions() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            Object[] row = queryRow(
                    connection,
                    "SELECT 7 DIV 2,1/2,5.5%2,5 XOR 0,5 XOR 3,5 ^ 3,"
                            + "MOD(5.5,2),TRUNCATE(-1.987,2),COT(1),"
                            + "LOG(EXP(1)),POW(2,3),RAND() BETWEEN 0 AND 1"
            );

            assertEquals(3L, number(row[0]));
            assertEquals(0.5d, decimal(row[1]), 0.0000001d);
            assertEquals(1.5d, decimal(row[2]), 0.0000001d);
            assertEquals(1L, number(row[3]));
            assertEquals(0L, number(row[4]));
            assertEquals(6L, number(row[5]));
            assertEquals(1.5d, decimal(row[6]), 0.0000001d);
            assertEquals(-1.98d, decimal(row[7]), 0.0000001d);
            assertEquals(1.0d / Math.tan(1.0d), decimal(row[8]), 0.0000001d);
            assertEquals(1.0d, decimal(row[9]), 0.0000001d);
            assertEquals(8.0d, decimal(row[10]), 0.0000001d);
            assertEquals(1L, number(row[11]));
        }
    }

    @Test
    void executesDateFunctionsAndIntervals() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            Object[] row = queryRow(
                    connection,
                    "SELECT DATE_ADD('2024-01-31',INTERVAL 1 MONTH),"
                            + "DATE_SUB('2024-03-31',INTERVAL 1 MONTH),"
                            + "DATE_ADD('2024-01-01',INTERVAL 1 DAY),"
                            + "DATE_ADD('2024-01-01 00:00:00',INTERVAL 1 HOUR),"
                            + "DATEDIFF('2024-01-03','2024-01-01'),"
                            + "DAY('2024-02-03 04:05:06'),"
                            + "DAYOFWEEK('2024-01-07'),WEEKDAY('2024-01-01'),"
                            + "WEEKOFYEAR('2021-01-01'),QUARTER('2024-05-01'),"
                            + "DATE_FORMAT('2024-02-03 04:05:06','%Y-%m-%d %H:%i:%s'),"
                            + "LAST_DAY('2024-02-03'),"
                            + "UNIX_TIMESTAMP(FROM_UNIXTIME(1234567890))"
            );

            assertEquals("2024-02-29", row[0]);
            assertEquals("2024-02-29", row[1]);
            assertEquals("2024-01-02", row[2]);
            assertEquals("2024-01-01 01:00:00", row[3]);
            assertEquals(2L, number(row[4]));
            assertEquals(3L, number(row[5]));
            assertEquals(1L, number(row[6]));
            assertEquals(0L, number(row[7]));
            assertEquals(53L, number(row[8]));
            assertEquals(2L, number(row[9]));
            assertEquals("2024-02-03 04:05:06", row[10]);
            assertEquals("2024-02-29", row[11]);
            assertEquals(1234567890L, number(row[12]));
        }
    }

    @Test
    void executesJsonFunctionsAndOperators() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            Object[] row = queryRow(
                    connection,
                    "SELECT JSON_OBJECT('id',1,'ok',1=1),JSON_ARRAY(1,2),"
                            + "JSON_EXTRACT('{\"a\":2}','$.a'),"
                            + "JSON_UNQUOTE('\"text\"'),"
                            + "'{\"a\":{\"b\":\"x\"}}'->>'$.a.b'"
            );

            assertEquals("{\"id\":1,\"ok\":1}", row[0]);
            assertEquals("[1,2]", row[1]);
            assertEquals(2L, number(row[2]));
            assertEquals("text", row[3]);
            assertEquals("x", row[4]);
        }
    }

    @Test
    void executesRecursiveCteWindowsAndSetOperations() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            Object[][] rows = queryRows(
                    connection,
                    "WITH RECURSIVE seq(n) AS ("
                            + "SELECT 1 UNION ALL "
                            + "SELECT n+1 FROM seq WHERE n<3"
                            + ") SELECT n,SUM(n) OVER("
                            + "ORDER BY n GROUPS BETWEEN 1 PRECEDING AND CURRENT ROW"
                            + ") FROM seq ORDER BY n"
            );

            assertEquals(3, rows.length);
            assertEquals(1L, number(rows[0][0]));
            assertEquals(1L, number(rows[0][1]));
            assertEquals(2L, number(rows[1][0]));
            assertEquals(3L, number(rows[1][1]));
            assertEquals(3L, number(rows[2][0]));
            assertEquals(5L, number(rows[2][1]));
            assertEquals(
                    1L,
                    number(queryRow(
                            connection,
                            "SELECT COUNT(*) FROM ("
                                    + "SELECT 1 UNION SELECT 2 INTERSECT SELECT 2"
                                    + ")"
                    )[0])
            );
        }
    }

    @Test
    void executesSqliteDmlForms() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
             Statement statement = connection.createStatement()) {
            statement.execute(
                    "CREATE TABLE account("
                            + "id INTEGER PRIMARY KEY,"
                            + "name TEXT,"
                            + "amount NUMERIC"
                            + ")"
            );

            execute(
                    connection,
                    "INSERT IGNORE INTO account(id,name,amount)VALUES(1,'first',10)"
            );
            execute(
                    connection,
                    "INSERT IGNORE INTO account(id,name,amount)VALUES(1,'ignored',99)"
            );
            assertEquals(
                    "first",
                    queryRow(connection, "SELECT name FROM account WHERE id=1")[0]
            );

            execute(
                    connection,
                    "REPLACE INTO account(id,name,amount)VALUES(1,'replaced',20)"
            );
            Object[] replaced = queryRow(
                    connection,
                    "SELECT name,amount FROM account WHERE id=1"
            );
            assertEquals("replaced", replaced[0]);
            assertEquals(20L, number(replaced[1]));

            execute(
                    connection,
                    "INSERT INTO account(id,name,amount)VALUES(2,'second',30)"
            );
            execute(
                    connection,
                    "UPDATE account SET amount=amount+5 WHERE id=2"
            );
            assertEquals(
                    35L,
                    number(queryRow(
                            connection,
                            "SELECT amount FROM account WHERE id=2"
                    )[0])
            );
            execute(connection, "DELETE FROM account WHERE id=2");
            assertEquals(
                    1L,
                    number(queryRow(
                            connection,
                            "SELECT COUNT(*) FROM account"
                    )[0])
            );
        }
    }

    @Test
    void keepsPlaceholderAndScannedParameterCountsAligned() throws Exception {
        String sql = "SELECT FIND_IN_SET(@arg(needle),@arg(list)),"
                + "CONCAT_WS(@arg(sep),@arg(first),NULL,@arg(last)),"
                + "DATE_ADD(@arg(dateValue),INTERVAL 1 DAY),"
                + "LPAD(@arg(padValue),@arg(padLength),@arg(padText)),"
                + "LOCATE(@arg(haystackNeedle),@arg(haystack),@arg(position)),"
                + "SUBSTR(@arg(text),@arg(start),@arg(subLength)),"
                + "REPEAT(@arg(repeatValue),@arg(repeatCount))";
        PackageStatement statement = parse(sql);
        Map<String, Object> values = new HashMap<>();
        values.put("needle", "b");
        values.put("list", "a,b");
        values.put("sep", "-");
        values.put("first", "x");
        values.put("last", "y");
        values.put("dateValue", "2024-01-01");
        values.put("padValue", "abc");
        values.put("padLength", 5);
        values.put("padText", "0");
        values.put("haystackNeedle", "b");
        values.put("haystack", "abcabc");
        values.put("position", 3);
        values.put("text", "abcdef");
        values.put("start", 2);
        values.put("subLength", 3);
        values.put("repeatValue", "x");
        values.put("repeatCount", 3);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(values));
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);

        String rendered = new ToSQLite().toStr(statement, assist, null);
        ArgInvoker marks = (ArgInvoker) assist.getInvoker(
                ArgInvoker.FUNCTION
        );

        assertEquals(count(rendered, '?'), marks.getParamInfoList().size());
        assertFalse(rendered.contains("@arg"));

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
             PreparedStatement preparedStatement = connection.prepareStatement(rendered)) {
            for (int i = 0; i < marks.getParamInfoList().size(); i++) {
                preparedStatement.setObject(
                        i + 1,
                        marks.getParamInfoList().get(i).getParamValue()
                );
            }
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                assertTrue(resultSet.next());
                assertEquals(2L, number(resultSet.getObject(1)));
                assertEquals("x-y", resultSet.getObject(2));
                assertEquals("2024-01-02", resultSet.getObject(3));
                assertEquals("00abc", resultSet.getObject(4));
                assertEquals(5L, number(resultSet.getObject(5)));
                assertEquals("bcd", resultSet.getObject(6));
                assertEquals("xxx", resultSet.getObject(7));
            }
        }
    }

    private Object[] queryRow(Connection connection, String mysql)
            throws Exception {
        Object[][] rows = queryRows(connection, mysql);
        assertEquals(1, rows.length);
        return rows[0];
    }

    private Object[][] queryRows(Connection connection, String mysql)
            throws Exception {
        String sql = translate(mysql);
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            int columns = resultSet.getMetaData().getColumnCount();
            List<Object[]> rows = new ArrayList<>();
            while (resultSet.next()) {
                Object[] row = new Object[columns];
                for (int column = 0; column < columns; column++) {
                    row[column] = resultSet.getObject(column + 1);
                }
                rows.add(row);
            }
            return rows.toArray(new Object[0][]);
        }
    }

    private void execute(Connection connection, String mysql)
            throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.execute(translate(mysql));
        }
    }

    private String translate(String sql) throws Exception {
        return new ToSQLite().toStr(parse(sql), null, null);
    }

    private PackageStatement parse(String sql) throws Exception {
        return (PackageStatement) new PackageExpr(
                new ExprReader(sql),
                null
        ).expr();
    }

    private int count(String value, char target) {
        int count = 0;
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) == target) {
                count++;
            }
        }
        return count;
    }

    private long number(Object value) {
        return ((Number) value).longValue();
    }

    private double decimal(Object value) {
        return ((Number) value).doubleValue();
    }
}
