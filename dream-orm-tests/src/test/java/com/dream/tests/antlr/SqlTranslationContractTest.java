package com.dream.tests.antlr;

import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class SqlTranslationContractTest {

    private static Stream<Arguments> ifNullDialects() {
        return Stream.of(
                arguments(new ToMySQL(),
                        "SELECT IFNULL(`name`,'anonymous') FROM `account`"),
                arguments(new ToPostgreSQL(),
                        "SELECT COALESCE(\"name\",'anonymous') FROM \"account\""),
                arguments(new ToSQLServer(),
                        "SELECT ISNULL(\"name\",'anonymous') FROM \"account\""),
                arguments(new ToOracle(),
                        "SELECT NVL(\"name\",'anonymous') FROM \"account\"")
        );
    }

    private static Stream<Arguments> limitDialects() {
        return Stream.of(
                arguments(new ToMySQL(),
                        "SELECT `name` FROM `account` LIMIT 5,10"),
                arguments(new ToPostgreSQL(),
                        "SELECT \"name\" FROM \"account\" LIMIT 10 OFFSET 5")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("ifNullDialects")
    void translatesIfNullAndIdentifiers(ToSQL dialect, String expectedSql) throws AntlrException {
        String mysqlSql = "SELECT IFNULL(`name`,'anonymous') FROM `account`";

        assertEquals(expectedSql, translate(mysqlSql, dialect));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("limitDialects")
    void translatesMysqlOffsetAndLimit(ToSQL dialect, String expectedSql) throws AntlrException {
        String mysqlSql = "SELECT `name` FROM `account` LIMIT 5,10";

        assertEquals(expectedSql, translate(mysqlSql, dialect));
    }

    private String translate(String sql, ToSQL dialect) throws AntlrException {
        PackageStatement statement = (PackageStatement) new PackageExpr(new ExprReader(sql), null).expr();
        return dialect.toStr(statement, null, null);
    }
}
