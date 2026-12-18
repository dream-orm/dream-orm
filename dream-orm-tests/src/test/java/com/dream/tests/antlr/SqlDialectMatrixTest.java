package com.dream.tests.antlr;

import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * 跨数据库方言矩阵测试。
 * 参数化验证同一 MySQL 风格 SQL 在各目标方言中的转换结果、拒绝行为与关键函数语义。
 */
class SqlDialectMatrixTest {

    private static Stream<Arguments> queryDialects() {
        return Stream.of(
                arguments(new ToMySQL(),
                        "SELECT `a`.`name`,IFNULL(`a`.`age`,0) FROM `account` AS `a` "
                                + "WHERE `a`.`active`=1 AND `a`.`name` LIKE 'd%' "
                                + "ORDER BY `a`.`age` DESC LIMIT 5,10"),
                arguments(new ToDoris(),
                        "SELECT `a`.`name`,IFNULL(`a`.`age`,0) FROM `account` AS `a` "
                                + "WHERE `a`.`active`=1 AND `a`.`name` LIKE 'd%' "
                                + "ORDER BY `a`.`age` DESC LIMIT 5,10"),
                arguments(new ToStarRocks(),
                        "SELECT `a`.`name`,IFNULL(`a`.`age`,0) FROM `account` AS `a` "
                                + "WHERE `a`.`active`=1 AND `a`.`name` LIKE 'd%' "
                                + "ORDER BY `a`.`age` DESC LIMIT 5,10"),
                arguments(new ToSQLite(),
                        "SELECT \"a\".\"name\",IFNULL(\"a\".\"age\",0) FROM \"account\" AS \"a\" "
                                + "WHERE \"a\".\"active\"=1 AND \"a\".\"name\" LIKE 'd%' "
                                + "ORDER BY \"a\".\"age\" DESC LIMIT 10 OFFSET 5"),
                arguments(new ToPostgreSQL(),
                        "SELECT \"a\".\"name\",COALESCE(\"a\".\"age\",0) FROM \"account\" AS \"a\" "
                                + "WHERE \"a\".\"active\"=1 AND \"a\".\"name\" LIKE 'd%' "
                                + "ORDER BY \"a\".\"age\" DESC LIMIT 10 OFFSET 5"),
                arguments(new ToSQLServer(),
                        "SELECT \"a\".\"name\",ISNULL(\"a\".\"age\",0) FROM \"account\" AS \"a\" "
                                + "WHERE \"a\".\"active\"=1 AND \"a\".\"name\" LIKE 'd%' "
                                + "ORDER BY \"a\".\"age\" DESC OFFSET 5 ROWS FETCH NEXT 10 ROWS ONLY"),
                arguments(new ToSQLServer08(),
                        "SELECT * FROM (SELECT \"a\".\"name\",ISNULL(\"a\".\"age\",0),"
                                + "ROW_NUMBER() OVER( ORDER BY \"a\".\"age\" DESC) V_R_N "
                                + "FROM \"account\" AS \"a\" WHERE \"a\".\"active\"=1 "
                                + "AND \"a\".\"name\" LIKE 'd%') V_T "
                                + "WHERE V_R_N<=10 AND V_R_N>5"),
                arguments(new ToOracle(),
                        "SELECT \"a\".\"name\",NVL(\"a\".\"age\",0) FROM \"account\" \"a\" "
                                + "WHERE \"a\".\"active\"=1 AND \"a\".\"name\" LIKE 'd%' "
                                + "ORDER BY \"a\".\"age\" DESC OFFSET 5 ROWS FETCH NEXT 10 ROWS ONLY"),
                arguments(new ToOracle11(),
                        "SELECT * FROM (SELECT ROWNUM V_R_N,V_T.* FROM "
                                + "(SELECT \"a\".\"name\",NVL(\"a\".\"age\",0) FROM \"account\" \"a\" "
                                + "WHERE \"a\".\"active\"=1 AND \"a\".\"name\" LIKE 'd%' "
                                + "ORDER BY \"a\".\"age\" DESC) V_T WHERE ROWNUM<=5+10)  WHERE V_R_N>5"),
                arguments(new ToDM(),
                        "SELECT \"a\".\"name\",IFNULL(\"a\".\"age\",0) FROM \"account\" AS \"a\" "
                                + "WHERE \"a\".\"active\"=1 AND \"a\".\"name\" LIKE 'd%' "
                                + "ORDER BY \"a\".\"age\" DESC LIMIT 5,10"),
                arguments(new ToClickHouse(),
                        "SELECT \"a\".\"name\",IFNULL(\"a\".\"age\",0) FROM \"account\" AS \"a\" "
                                + "WHERE \"a\".\"active\"=1 AND \"a\".\"name\" LIKE 'd%' "
                                + "ORDER BY \"a\".\"age\" DESC LIMIT 5,10")
        );
    }

    private static Stream<Arguments> functionDialects() {
        return Stream.of(
                arguments(new ToMySQL(),
                        "SELECT CHAR_LENGTH(`name`),LCASE(`name`),UCASE(`name`),"
                                + "SUBSTR(`name`,1,2),INSTR(`name`,'a'),IFNULL(`name`,'x') "
                                + "FROM `account`"),
                arguments(new ToDoris(),
                        "SELECT CHAR_LENGTH(`name`),LCASE(`name`),UCASE(`name`),"
                                + "SUBSTR(`name`,1,2),INSTR(`name`,'a'),IFNULL(`name`,'x') "
                                + "FROM `account`"),
                arguments(new ToStarRocks(),
                        "SELECT CHAR_LENGTH(`name`),LCASE(`name`),UCASE(`name`),"
                                + "SUBSTR(`name`,1,2),INSTR(`name`,'a'),IFNULL(`name`,'x') "
                                + "FROM `account`"),
                arguments(new ToSQLite(),
                        "SELECT LENGTH(CAST(\"name\" AS TEXT)),LOWER(\"name\"),UPPER(\"name\"),"
                                + "SUBSTR(CAST(\"name\" AS TEXT),1,2),INSTR(\"name\",'a'),"
                                + "IFNULL(\"name\",'x') FROM \"account\""),
                arguments(new ToPostgreSQL(),
                        "SELECT LENGTH(CAST(\"name\" AS TEXT)),"
                                + "LOWER(\"name\"),UPPER(\"name\"),"
                                + "SUBSTR(CAST(\"name\" AS TEXT),1,2),"
                                + "STRPOS(\"name\",'a'),"
                                + "COALESCE(\"name\",'x') FROM \"account\""),
                arguments(new ToSQLServer(),
                        "SELECT LEN(CONVERT(NVARCHAR(MAX),\"name\")+'x')-1,"
                                + "LOWER(\"name\"),UPPER(\"name\"),"
                                + "SUBSTRING(CONVERT(NVARCHAR(MAX),\"name\"),1,2),"
                                + "CHARINDEX('a',\"name\"),"
                                + "ISNULL(\"name\",'x') FROM \"account\""),
                arguments(new ToOracle(),
                        "SELECT LENGTH(\"name\"),LOWER(\"name\"),UPPER(\"name\"),"
                                + "SUBSTR(\"name\",1,2),INSTR(\"name\",'a'),"
                                + "NVL(\"name\",'x') FROM \"account\""),
                arguments(new ToDM(),
                        "SELECT LENGTH(\"name\"),LCASE(\"name\"),UCASE(\"name\"),"
                                + "SUBSTR(\"name\",1,2),INSTR(\"name\",'a'),"
                                + "IFNULL(\"name\",'x') FROM \"account\""),
                arguments(new ToClickHouse(),
                        "SELECT CHAR_LENGTH(\"name\"),"
                                + "lowerUTF8(toString(\"name\")),"
                                + "upperUTF8(toString(\"name\")),"
                                + "substringUTF8(toString(\"name\"),1,2),"
                                + "positionUTF8(\"name\",'a'),"
                                + "IFNULL(\"name\",'x') FROM \"account\"")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("queryDialects")
    void translatesACompleteQueryForEverySupportedDialect(ToSQL dialect, String expected)
            throws AntlrException {
        String sql = "SELECT `a`.`name`,IFNULL(`a`.`age`,0) FROM `account` AS `a` "
                + "WHERE `a`.`active`=1 AND `a`.`name` LIKE 'd%' "
                + "ORDER BY `a`.`age` DESC LIMIT 5,10";

        assertEquals(expected, translate(sql, dialect));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("functionDialects")
    void translatesTheCorePortableFunctionSet(ToSQL dialect, String expected)
            throws AntlrException {
        String sql = "SELECT CHAR_LENGTH(`name`),LCASE(`name`),UCASE(`name`),"
                + "SUBSTR(`name`,1,2),INSTR(`name`,'a'),IFNULL(`name`,'x') FROM `account`";

        assertEquals(expected, translate(sql, dialect));
    }

    @Test
    void emptyStatementsRenderAsAnEmptyString() throws Exception {
        assertEquals("", new ToMySQL().toStr(null, null, null));
    }

    private String translate(String sql, ToSQL dialect) throws AntlrException {
        PackageStatement statement = (PackageStatement) new PackageExpr(new ExprReader(sql), null).expr();
        return dialect.toStr(statement, null, null);
    }
}
