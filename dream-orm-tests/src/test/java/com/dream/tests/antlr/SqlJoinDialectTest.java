package com.dream.tests.antlr;

import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.*;
import com.dream.tdengine.sql.ToTdEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * NATURAL JOIN 与 JOIN USING 的方言边界测试。
 */
class SqlJoinDialectTest {

    private static final String NATURAL_SQL =
            "SELECT * FROM `account` NATURAL LEFT JOIN `profile`";
    private static final String USING_SQL =
            "SELECT * FROM `account` JOIN `profile` "
                    + "USING (`account_id`, `tenant_id`)";

    private static Stream<Arguments> supportedDialects() {
        return Stream.of(
                arguments(
                        new ToMySQL(),
                        "SELECT * FROM `account` NATURAL LEFT JOIN `profile`",
                        "SELECT * FROM `account` INNER JOIN `profile` "
                                + "USING (`account_id`,`tenant_id`)"
                ),
                arguments(
                        new ToPostgreSQL(),
                        "SELECT * FROM \"account\" NATURAL LEFT JOIN \"profile\"",
                        "SELECT * FROM \"account\" INNER JOIN \"profile\" "
                                + "USING (\"account_id\",\"tenant_id\")"
                ),
                arguments(
                        new ToSQLite(),
                        "SELECT * FROM \"account\" NATURAL LEFT JOIN \"profile\"",
                        "SELECT * FROM \"account\" INNER JOIN \"profile\" "
                                + "USING (\"account_id\",\"tenant_id\")"
                ),
                arguments(
                        new ToOracle(),
                        "SELECT * FROM \"account\" NATURAL LEFT JOIN \"profile\"",
                        "SELECT * FROM \"account\" INNER JOIN \"profile\" "
                                + "USING (\"account_id\",\"tenant_id\")"
                ),
                arguments(
                        new ToClickHouse(),
                        "SELECT * FROM \"account\" NATURAL LEFT JOIN \"profile\"",
                        "SELECT * FROM \"account\" INNER JOIN \"profile\" "
                                + "USING (\"account_id\",\"tenant_id\")"
                )
        );
    }

    private static Stream<ToSQL> unsupportedDialects() {
        return Stream.of(
                new ToSQLServer(),
                new ToSQLServer08(),
                new ToDM(),
                new ToDoris(),
                new ToStarRocks(),
                new ToIoTDB(),
                new ToTdEngine()
        );
    }

    private static Stream<ToSQL> naturalFullDialects() {
        return Stream.of(
                new ToPostgreSQL(),
                new ToSQLite(),
                new ToOracle(),
                new ToClickHouse()
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("supportedDialects")
    void rendersNaturalJoinAndUsingForSupportedDialects(
            ToSQL dialect,
            String naturalExpected,
            String usingExpected
    ) throws Exception {
        assertEquals(naturalExpected, translate(NATURAL_SQL, dialect));
        assertEquals(usingExpected, translate(USING_SQL, dialect));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unsupportedDialects")
    void rejectsJoinExtensionsOutsideDialectBoundary(ToSQL dialect) {
        assertThrows(
                AntlrException.class,
                () -> translate(NATURAL_SQL, dialect)
        );
        assertThrows(
                AntlrException.class,
                () -> translate(USING_SQL, dialect)
        );
    }

    @Test
    void mysqlRejectsNaturalFullJoin() {
        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT * FROM account NATURAL FULL JOIN profile",
                        new ToMySQL()
                )
        );
        assertTrue(exception.getMessage().contains("NATURAL FULL JOIN"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("naturalFullDialects")
    void rendersNaturalFullJoinForSupportedDialects(ToSQL dialect) throws Exception {
        assertEquals(
                "SELECT * FROM \"account\" NATURAL FULL JOIN \"profile\"",
                translate(
                        "SELECT * FROM `account` NATURAL FULL JOIN `profile`",
                        dialect
                )
        );
    }

    @Test
    void clonePreservesNaturalAndUsingJoinState() throws Exception {
        PackageStatement natural = parse(NATURAL_SQL);
        PackageStatement using = parse(USING_SQL);

        assertEquals(
                "SELECT * FROM `account` NATURAL LEFT JOIN `profile`",
                new ToMySQL().toStr(natural.clone(), null, null)
        );
        assertEquals(
                "SELECT * FROM \"account\" INNER JOIN \"profile\" "
                        + "USING (\"account_id\",\"tenant_id\")",
                new ToPostgreSQL().toStr(using.clone(), null, null)
        );
    }

    private String translate(String sql, ToSQL dialect) throws Exception {
        return dialect.toStr(parse(sql), null, null);
    }

    private PackageStatement parse(String sql) throws Exception {
        return (PackageStatement) new PackageExpr(
                new ExprReader(sql),
                null
        ).expr();
    }
}
