package com.dream.tests.antlr;

import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToMySQL;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class SqlParserFeatureTest {

    private static Stream<Arguments> sqlFeatures() {
        return Stream.of(
                arguments("a full select",
                        "SELECT DISTINCT a FROM (SELECT 1 a) t "
                                + "LEFT JOIN b ON t.a=b.a WHERE a BETWEEN 1 AND 2 "
                                + "AND b IN (1,2) GROUP BY a HAVING COUNT(*)>0 "
                                + "ORDER BY a DESC LIMIT 10 OFFSET 2 FOR UPDATE",
                        "SELECT DISTINCT a FROM (SELECT 1 a) t "
                                + "LEFT JOIN b ON t.a=b.a WHERE a BETWEEN 1 AND 2 "
                                + "AND b IN (1,2) GROUP BY a HAVING COUNT(*)>0 "
                                + "ORDER BY a DESC LIMIT 10 OFFSET 2 FOR UPDATE"),
                arguments("case when",
                        "SELECT CASE WHEN a>0 THEN 'p' WHEN a<0 THEN 'n' "
                                + "ELSE 'z' END AS sign FROM t",
                        "SELECT CASE  WHEN a>0 THEN 'p' WHEN a<0 THEN 'n' "
                                + "ELSE 'z' END AS sign FROM t"),
                arguments("cast and convert",
                        "SELECT CAST(a AS DECIMAL(10,2)),CONVERT(b,SIGNED) FROM t",
                        "SELECT CAST(a AS DECIMAL(10,2)),CONVERT(b,SIGNED) FROM t"),
                arguments("date arithmetic",
                        "SELECT DATE_ADD(d,INTERVAL 2 DAY),"
                                + "DATE_SUB(d,INTERVAL 1 MONTH),DATEDIFF(a,b) FROM t",
                        "SELECT DATE_ADD(d,INTERVAL 2 DAY),"
                                + "DATE_SUB(d,INTERVAL 1 MONTH),DATEDIFF(a,b) FROM t"),
                arguments("conditional functions",
                        "SELECT IF(a>0,'yes','no'),IFNULL(a,0),"
                                + "NULLIF(a,b),COALESCE(a,b,c) FROM t",
                        "SELECT IF(a>0,'yes','no'),IFNULL(a,0),"
                                + "NULLIF(a,b),COALESCE(a,b,c) FROM t"),
                arguments("date conversion",
                        "SELECT STR_TO_DATE(s,'%Y-%m-%d'),"
                                + "DATE_FORMAT(d,'%Y-%m-%d'),EXTRACT(YEAR FROM d) FROM t",
                        "SELECT STR_TO_DATE(s,'%Y-%m-%d'),"
                                + "DATE_FORMAT(d,'%Y-%m-%d'),EXTRACT(YEAR FROM d) FROM t"),
                arguments("conditions and ordering",
                        "SELECT a FROM t WHERE a LIKE 'x%' AND b IS NOT NULL "
                                + "AND c NOT IN (1,2) ORDER BY a ASC,b DESC",
                        "SELECT a FROM t WHERE a LIKE 'x%' AND b IS  NOT NULL "
                                + "AND c NOT  IN (1,2) ORDER BY a ASC,b DESC"),
                arguments("union", "SELECT a FROM t UNION SELECT a FROM u",
                        "SELECT a FROM t UNION SELECT a FROM u"),
                arguments("union all", "SELECT a FROM t UNION ALL SELECT a FROM u",
                        "SELECT a FROM t UNION ALL SELECT a FROM u"),
                arguments("multi row insert",
                        "INSERT INTO t(a,b)VALUES(1,2),(3,4)",
                        "INSERT  INTO t(a,b)VALUES(1,2),(3,4)"),
                arguments("update", "UPDATE t SET a=1,b=2 WHERE c=3",
                        "UPDATE t SET a=1,b=2 WHERE c=3"),
                arguments("delete", "DELETE FROM t WHERE a=1 AND b=2",
                        "DELETE FROM t WHERE a=1 AND b=2"),
                arguments("aggregates",
                        "SELECT COUNT(*),SUM(DISTINCT a),AVG(a),MIN(a),MAX(a) FROM t",
                        "SELECT COUNT(*),SUM(DISTINCT a),AVG(a),MIN(a),MAX(a) FROM t"),
                arguments("function call with whitespace before parenthesis",
                        "SELECT COUNT ( * ),IFNULL ( a,0 ),CUSTOM_FUNC\t  ( a,b ) FROM t",
                        "SELECT COUNT(*),IFNULL(a,0),CUSTOM_FUNC(a,b) FROM t"),
                arguments("function call with newline before parenthesis",
                        "SELECT SUM\r\n(DISTINCT a),NOW ( ) FROM t",
                        "SELECT SUM(DISTINCT a),NOW() FROM t"),
                arguments("function-like identifiers without call",
                        "SELECT COUNT,SUM FROM t",
                        "SELECT COUNT,SUM FROM t"),
                arguments("natural joins",
                        "SELECT * FROM account NATURAL JOIN profile "
                                + "NATURAL LEFT OUTER JOIN audit "
                                + "NATURAL RIGHT JOIN detail",
                        "SELECT * FROM account NATURAL JOIN profile "
                                + "NATURAL LEFT JOIN audit "
                                + "NATURAL RIGHT JOIN detail"),
                arguments("join using",
                        "SELECT * FROM account JOIN profile USING (account_id, tenant_id) "
                                + "LEFT JOIN audit USING (`id`)",
                        "SELECT * FROM account INNER JOIN profile USING (account_id,tenant_id) "
                                + "LEFT JOIN audit USING (`id`)")
        );
    }

    private static Stream<Arguments> invalidSql() {
        return Stream.of(
                arguments("missing from", "SELECT FROM account"),
                arguments("bad where keyword", "SELECT a FROM t WHERENOT EXISTS(SELECT 1 FROM u)"),
                arguments("unfinished insert", "INSERT INTO t(a,b) VALUES"),
                arguments("natural join with on", "SELECT * FROM a NATURAL JOIN b ON a.id=b.id"),
                arguments("natural join with using", "SELECT * FROM a NATURAL JOIN b USING (id)"),
                arguments("join with on and using",
                        "SELECT * FROM a JOIN b ON a.id=b.id USING (id)"),
                arguments("using without parenthesis",
                        "SELECT * FROM a JOIN b USING id")
        );
    }

    private static String translate(String sql) throws Exception {
        PackageStatement statement = (PackageStatement) new PackageExpr(
                new ExprReader(sql),
                null
        ).expr();
        return new ToMySQL().toStr(statement, null, null);
    }

    @ParameterizedTest(name = "parses {0}")
    @MethodSource("sqlFeatures")
    void parsesAndRendersComplexSql(String name, String input, String expected) throws Exception {
        assertEquals(expected, translate(input));
    }

    @ParameterizedTest(name = "rejects {0}")
    @MethodSource("invalidSql")
    void reportsInvalidSqlWithPositionContext(String name, String sql) {
        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> translate(sql)
        );

        assertTrue(exception.getMessage().contains("SQL语法错误"));
        assertTrue(exception.getMessage().contains("第1行"));
        assertTrue(exception.getMessage().contains("^"));
    }
}
