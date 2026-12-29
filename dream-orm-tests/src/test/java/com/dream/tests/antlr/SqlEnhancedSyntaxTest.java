package com.dream.tests.antlr;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;
import com.dream.antlr.sql.*;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.ArgInvoker;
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
 * MySQL 增强语法解析测试。
 * 覆盖 CTE、窗口、集合运算、JSON、全文匹配、查询锁和复杂表达式的解析与通用渲染。
 */
class SqlEnhancedSyntaxTest {

    private static Stream<Arguments> mysqlUpsertSql() {
        return Stream.of(
                arguments(
                        "values and VALUES(column)",
                        "INSERT INTO `account`(`id`,`name`,`age`)VALUES(?,?,?)"
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`),`age`=`age`+1",
                        "INSERT  INTO `account`(`id`,`name`,`age`)VALUES(?,?,?)"
                                + " ON DUPLICATE KEY UPDATE `name`=VALUES(`name`),`age`=`age`+1"
                ),
                arguments(
                        "ignore and optional into",
                        "INSERT IGNORE `account`(`name`)VALUE(?)"
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)",
                        "INSERT IGNORE INTO `account`(`name`)VALUES(?)"
                                + " ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)"
                ),
                arguments(
                        "value keyword separated from brace",
                        "INSERT INTO `account`(`name`)VALUE (?)"
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)",
                        "INSERT  INTO `account`(`name`)VALUES(?)"
                                + " ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)"
                ),
                arguments(
                        "optional into and omitted column list",
                        "INSERT `account`VALUES(?)"
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)",
                        "INSERT  INTO `account` VALUES(?)"
                                + " ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)"
                ),
                arguments(
                        "table named value",
                        "INSERT value(a)VALUES(?)",
                        "INSERT  INTO value(a)VALUES(?)"
                ),
                arguments(
                        "insert select",
                        "INSERT INTO `account`(`id`,`name`)SELECT `id`,`name` FROM `source`"
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)",
                        "INSERT  INTO `account`(`id`,`name`)SELECT `id`,`name` FROM `source`"
                                + " ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)"
                ),
                arguments(
                        "multi row insert",
                        "INSERT INTO `account`(`id`,`name`)VALUES(1,'a'),(2,'b')"
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)",
                        "INSERT  INTO `account`(`id`,`name`)VALUES(1,'a'),(2,'b')"
                                + " ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)"
                )
        );
    }

    private static Stream<Arguments> invalidUpsertSql() {
        return Stream.of(
                arguments(
                        "missing duplicate",
                        "INSERT INTO `account`(`name`)VALUES(?)"
                                + "ON KEY UPDATE `name`=?"
                ),
                arguments(
                        "missing key",
                        "INSERT INTO `account`(`name`)VALUES(?)"
                                + "ON DUPLICATE UPDATE `name`=?"
                ),
                arguments(
                        "missing update",
                        "INSERT INTO `account`(`name`)VALUES(?)"
                                + "ON DUPLICATE KEY `name`=?"
                ),
                arguments(
                        "missing assignments",
                        "INSERT INTO `account`(`name`)VALUES(?)"
                                + "ON DUPLICATE KEY UPDATE"
                )
        );
    }

    private static Stream<Arguments> unsupportedUpsertDialects() {
        return Stream.of(
                arguments(new ToPostgreSQL()),
                arguments(new ToSQLServer()),
                arguments(new ToOracle()),
                arguments(new ToDM()),
                arguments(new ToClickHouse()),
                arguments(new ToIoTDB())
        );
    }

    private static Stream<Arguments> windowFrameSql() {
        return Stream.of(
                arguments(
                        "rows between",
                        "SELECT SUM(amount) OVER(PARTITION BY dept_id "
                                + "ORDER BY created_at ROWS BETWEEN 6 PRECEDING AND CURRENT ROW) "
                                + "FROM account",
                        "SELECT SUM(amount) OVER(PARTITION BY dept_id "
                                + "ORDER BY created_at ROWS BETWEEN 6 PRECEDING AND CURRENT ROW) "
                                + "FROM account"
                ),
                arguments(
                        "range unbounded",
                        "SELECT SUM(amount) OVER(ORDER BY created_at "
                                + "RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) "
                                + "FROM account",
                        "SELECT SUM(amount) OVER( ORDER BY created_at "
                                + "RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) "
                                + "FROM account"
                ),
                arguments(
                        "rows single bound",
                        "SELECT AVG(amount) OVER(ORDER BY created_at ROWS 6 PRECEDING) "
                                + "FROM account",
                        "SELECT AVG(amount) OVER( ORDER BY created_at ROWS 6 PRECEDING) "
                                + "FROM account"
                ),
                arguments(
                        "current row to unbounded following",
                        "SELECT SUM(amount) OVER(ORDER BY created_at "
                                + "ROWS BETWEEN CURRENT ROW AND UNBOUNDED FOLLOWING) "
                                + "FROM account",
                        "SELECT SUM(amount) OVER( ORDER BY created_at "
                                + "ROWS BETWEEN CURRENT ROW AND UNBOUNDED FOLLOWING) "
                                + "FROM account"
                ),
                arguments(
                        "expression offsets",
                        "SELECT SUM(amount) OVER(ORDER BY created_at "
                                + "ROWS BETWEEN 1+1 PRECEDING AND 2 FOLLOWING) "
                                + "FROM account",
                        "SELECT SUM(amount) OVER( ORDER BY created_at "
                                + "ROWS BETWEEN 1+1 PRECEDING AND 2 FOLLOWING) "
                                + "FROM account"
                )
        );
    }

    private static Stream<Arguments> invalidWindowFrameSql() {
        return Stream.of(
                arguments(
                        "following start",
                        "SELECT SUM(amount) OVER(ORDER BY created_at "
                                + "ROWS 1 FOLLOWING) FROM account"
                ),
                arguments(
                        "unbounded following start",
                        "SELECT SUM(amount) OVER(ORDER BY created_at "
                                + "ROWS BETWEEN UNBOUNDED FOLLOWING AND CURRENT ROW) FROM account"
                ),
                arguments(
                        "missing and",
                        "SELECT SUM(amount) OVER(ORDER BY created_at "
                                + "ROWS BETWEEN 1 PRECEDING CURRENT ROW) FROM account"
                )
        );
    }

    @ParameterizedTest(name = "MySQL upsert: {0}")
    @MethodSource("mysqlUpsertSql")
    void rendersMysqlUpsertSyntax(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @Test
    void upsertProducesStructuredAstNodes() throws Exception {
        PackageStatement packageStatement = parse(
                "INSERT INTO `account`(`name`)VALUES(?)"
                        + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)"
        );

        InsertStatement insertStatement =
                assertInstanceOf(InsertStatement.class, packageStatement.getStatement());
        assertInstanceOf(
                InsertStatement.DuplicateKeyUpdateStatement.class,
                insertStatement.getUpsert()
        );
    }

    @Test
    void valuesReferenceRejectsInvalidArgumentShapes() {
        AntlrException empty = assertThrows(
                AntlrException.class,
                () -> parse(
                        "INSERT INTO `account`(`name`)VALUES(?)"
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES()"
                )
        );
        assertTrue(empty.getMessage().contains("VALUES()仅支持一个字段"));

        AntlrException multiple = assertThrows(
                AntlrException.class,
                () -> parse(
                        "INSERT INTO `account`(`name`)VALUES(?)"
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES(`a`,`b`)"
                )
        );
        assertTrue(multiple.getMessage().contains("VALUES()仅支持一个字段"));
    }

    @ParameterizedTest(name = "rejects invalid upsert: {0}")
    @MethodSource("invalidUpsertSql")
    void rejectsIncompleteUpsertSyntax(String name, String sql) {
        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> parse(sql)
        );
        assertTrue(exception.getMessage().contains("SQL语法错误"));
        assertTrue(exception.getMessage().contains("^"));
    }

    @ParameterizedTest(name = "{0} rejects MySQL-only upsert semantics")
    @MethodSource("unsupportedUpsertDialects")
    void rejectsUpsertInsteadOfSilentlyGeneratingInvalidSql(ToSQL dialect) {
        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> translate(
                        "INSERT INTO `account`(`id`,`name`)VALUES(?,?)"
                                + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)",
                        dialect
                )
        );
        assertTrue(exception.getMessage().contains("ON DUPLICATE KEY UPDATE"));
    }

    @ParameterizedTest(name = "MySQL window frame: {0}")
    @MethodSource("windowFrameSql")
    void rendersWindowFrames(String name, String input, String expected)
            throws Exception {
        assertEquals(expected, translate(input, new ToMySQL()));
    }

    @Test
    void windowFramesTranslateForDialectsThatSupportThem() throws Exception {
        String mysqlSql = "SELECT SUM(`amount`) OVER(ORDER BY `created_at` "
                + "ROWS BETWEEN 6 PRECEDING AND CURRENT ROW) FROM `account`";

        assertEquals(
                "SELECT SUM(\"amount\") OVER( ORDER BY \"created_at\" "
                        + "ROWS BETWEEN 6 PRECEDING AND CURRENT ROW) FROM \"account\"",
                translate(mysqlSql, new ToPostgreSQL())
        );
        assertEquals(
                "SELECT SUM(\"amount\") OVER( ORDER BY \"created_at\" "
                        + "ROWS BETWEEN 6 PRECEDING AND CURRENT ROW) FROM \"account\"",
                translate(mysqlSql, new ToSQLServer())
        );
        assertEquals(
                "SELECT SUM(\"amount\") OVER( ORDER BY \"created_at\" "
                        + "ROWS BETWEEN 6 PRECEDING AND CURRENT ROW) FROM \"account\"",
                translate(mysqlSql, new ToOracle())
        );
    }

    @Test
    void groupsFrameIsStructuredAndOnlyRenderedWhereSupported() throws Exception {
        String sql = "SELECT SUM(`amount`) OVER(ORDER BY `created_at` "
                + "GROUPS BETWEEN 1 PRECEDING AND 1 FOLLOWING) FROM `account`";
        PackageStatement packageStatement = parse(sql);
        FuncOverStatement funcOverStatement =
                assertInstanceOf(FuncOverStatement.class, findSumOver(packageStatement));
        OverStatement overStatement =
                (OverStatement) funcOverStatement.getOverStatement();
        WindowFrameStatement frameStatement =
                assertInstanceOf(
                        WindowFrameStatement.class,
                        overStatement.getSpecification().getFrameStatement()
                );
        assertEquals(WindowFrameStatement.Unit.GROUPS, frameStatement.getUnit());

        assertEquals(
                "SELECT SUM(\"amount\") OVER( ORDER BY \"created_at\" "
                        + "GROUPS BETWEEN 1 PRECEDING AND 1 FOLLOWING) FROM \"account\"",
                translate(sql, new ToPostgreSQL())
        );
        assertThrows(AntlrException.class, () -> translate(sql, new ToMySQL()));
        assertThrows(AntlrException.class, () -> translate(sql, new ToSQLServer()));
        assertThrows(AntlrException.class, () -> translate(sql, new ToOracle()));
    }

    @Test
    void overCallAndWindowSpecificationUseSeparateAstNodes() throws Exception {
        PackageStatement packageStatement = parse(
                "SELECT SUM(amount) OVER(w1 PARTITION BY dept_id "
                        + "ORDER BY created_at ROWS 2 PRECEDING) "
                        + "FROM account WINDOW w1 AS (ORDER BY id)"
        );
        OverStatement overStatement = (OverStatement)
                ((FuncOverStatement) findSumOver(packageStatement))
                        .getOverStatement();

        assertNull(overStatement.getWindowName());
        WindowSpecificationStatement inlineSpecification =
                assertInstanceOf(
                        WindowSpecificationStatement.class,
                        overStatement.getSpecification()
                );
        assertEquals(
                "w1",
                ((SymbolStatement) inlineSpecification.getBaseWindowName())
                        .getValue()
        );
        assertNotNull(inlineSpecification.getPartitionStatement());
        assertNotNull(inlineSpecification.getOrderStatement());
        assertInstanceOf(
                WindowFrameStatement.class,
                inlineSpecification.getFrameStatement()
        );

        QueryStatement queryStatement =
                (QueryStatement) packageStatement.getStatement();
        ListColumnStatement windows = (ListColumnStatement)
                queryStatement.getWindowStatement().getWindowList();
        NamedWindowStatement namedWindow =
                (NamedWindowStatement) windows.getColumnList()[0];
        assertNotSame(
                inlineSpecification,
                namedWindow.getSpecification()
        );
        assertNotNull(namedWindow.getSpecification().getOrderStatement());
    }

    @Test
    void rejectsBaseWindowReferenceWhenDialectDoesNotSupportNamedWindows() {
        assertThrows(
                AntlrException.class,
                () -> translate(
                        "SELECT SUM(amount) OVER(w ORDER BY amount) FROM account",
                        new ToSQLServer()
                )
        );
    }

    @Test
    void rejectsBaseWindowNameAfterPartitionClause() {
        assertThrows(
                AntlrException.class,
                () -> parse(
                        "SELECT SUM(amount) OVER(PARTITION BY dept_id w) "
                                + "FROM account"
                )
        );
    }

    @ParameterizedTest(name = "rejects invalid window frame: {0}")
    @MethodSource("invalidWindowFrameSql")
    void rejectsInvalidWindowFrames(String name, String sql) {
        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> parse(sql)
        );
        assertTrue(exception.getMessage().contains("SQL语法错误"));
        assertTrue(exception.getMessage().contains("^"));
    }

    @Test
    void rendersCoreMysqlJsonFunctionsWithoutLosingStringArguments() throws Exception {
        String sql = "SELECT JSON_EXTRACT(`payload`,'$.user.id'),"
                + "JSON_UNQUOTE(JSON_EXTRACT(`payload`,'$.name')),"
                + "JSON_OBJECT('id',`id`,'name',`name`),"
                + "JSON_ARRAY(`id`,`name`),JSON_ARRAYAGG(`name`),"
                + "JSON_OBJECT(),JSON_ARRAY() FROM `account`";

        assertEquals(
                "SELECT JSON_EXTRACT(`payload`,'$.user.id'),"
                        + "JSON_UNQUOTE(JSON_EXTRACT(`payload`,'$.name')),"
                        + "JSON_OBJECT('id',`id`,'name',`name`),"
                        + "JSON_ARRAY(`id`,`name`),JSON_ARRAYAGG(`name`),"
                        + "JSON_OBJECT(),JSON_ARRAY() FROM `account`",
                translate(sql, new ToMySQL())
        );
    }

    @Test
    void translatesJsonConstructionFunctionsToPostgresql() throws Exception {
        String sql = "SELECT JSON_OBJECT('id',`id`),JSON_ARRAY(`id`,`name`),"
                + "JSON_ARRAYAGG(`name`) FROM `account`";

        assertEquals(
                "SELECT JSON_BUILD_OBJECT('id',\"id\"),"
                        + "JSON_BUILD_ARRAY(\"id\",\"name\"),"
                        + "JSON_AGG(\"name\") FROM \"account\"",
                translate(sql, new ToPostgreSQL())
        );
    }

    @Test
    void rejectsJsonFunctionsWhoseSemanticsCannotBePreservedExactly() {
        String extract = "SELECT JSON_EXTRACT(`payload`,'$.name') FROM `account`";
        String unquote = "SELECT JSON_UNQUOTE(`payload`) FROM `account`";
        String object = "SELECT JSON_OBJECT('id',`id`) FROM `account`";

        assertThrows(AntlrException.class, () -> translate(extract, new ToPostgreSQL()));
        assertThrows(AntlrException.class, () -> translate(unquote, new ToPostgreSQL()));
        assertThrows(AntlrException.class, () -> translate(object, new ToSQLServer()));
        assertThrows(AntlrException.class, () -> translate(object, new ToOracle()));
    }

    @Test
    void scansParametersInsideUpsertAssignmentsAndWindowOffsets() throws Exception {
        String upsertSql = "INSERT INTO `account`(`name`)VALUES(@arg(name))"
                + "ON DUPLICATE KEY UPDATE `name`=@arg(name),`age`=`age`+@arg(increment)";
        Map<String, Object> args = new HashMap<>();
        args.put("name", "Alice");
        args.put("increment", 2);
        RenderResult upsert = renderWithMarks(upsertSql, args);

        assertEquals(
                "INSERT  INTO `account`(`name`)VALUES(?)"
                        + " ON DUPLICATE KEY UPDATE `name`=?,`age`=`age`+?",
                upsert.sql
        );
        assertEquals(3, upsert.parameters.size());
        assertEquals("name", upsert.parameters.get(0).getParamName());
        assertEquals("Alice", upsert.parameters.get(0).getParamValue());
        assertEquals(
                "increment",
                upsert.parameters.get(2).getParamName(),
                upsert.parameters.stream()
                        .map(ArgInvoker.ParamInfo::getParamName)
                        .collect(Collectors.joining(","))
        );
        assertEquals(2, upsert.parameters.get(2).getParamValue());

        args.put("order_shift", 0);
        RenderResult window = renderWithMarks(
                "SELECT SUM(amount) OVER(ORDER BY created_at+@arg(order_shift) "
                        + "ROWS BETWEEN @arg(lookback) PRECEDING AND CURRENT ROW) FROM account",
                args
        );
        assertEquals(
                "SELECT SUM(amount) OVER( ORDER BY created_at+? "
                        + "ROWS BETWEEN ? PRECEDING AND CURRENT ROW) FROM account",
                window.sql
        );
        assertEquals(2, window.parameters.size());
        assertEquals("order_shift", window.parameters.get(0).getParamName());
        assertEquals("lookback", window.parameters.get(1).getParamName());
    }

    @Test
    void repeatedRenderingKeepsNewSyntaxStableWithStatementCache() throws Exception {
        PackageStatement packageStatement = parse(
                "INSERT INTO `account`(`id`,`name`)VALUES(1,'a')"
                        + "ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)"
        );
        ToMySQL dialect = new ToMySQL();
        String expected = "INSERT  INTO `account`(`id`,`name`)VALUES(1,'a')"
                + " ON DUPLICATE KEY UPDATE `name`=VALUES(`name`)";

        assertEquals(expected, dialect.toStr(packageStatement, null, null));
        assertEquals(expected, dialect.toStr(packageStatement, null, null));

        PackageStatement window = parse(
                "SELECT SUM(`amount`) OVER(ORDER BY `created_at` "
                        + "ROWS BETWEEN 6 PRECEDING AND CURRENT ROW) FROM `account`"
        );
        String expectedWindow = "SELECT SUM(`amount`) OVER( ORDER BY `created_at` "
                + "ROWS BETWEEN 6 PRECEDING AND CURRENT ROW) FROM `account`";
        assertEquals(expectedWindow, dialect.toStr(window, null, null));
        assertEquals(expectedWindow, dialect.toStr(window, null, null));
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

    private RenderResult renderWithMarks(String sql, Map<String, Object> args) throws Exception {
        PackageStatement packageStatement = parse(sql);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        custom.put(PackageStatement.class, packageStatement);
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);
        String rendered = new ToMySQL().toStr(packageStatement, assist, null);
        ArgInvoker argInvoker = (ArgInvoker) assist.getInvoker(ArgInvoker.FUNCTION);
        return new RenderResult(rendered, argInvoker.getParamInfoList());
    }

    private Statement findSumOver(PackageStatement packageStatement) {
        // 解析结果固定为 SELECT 表达式，便于精确验证 GROUPS 节点。
        com.dream.antlr.smt.SelectStatement selectStatement =
                (com.dream.antlr.smt.SelectStatement)
                        ((com.dream.antlr.smt.QueryStatement) packageStatement.getStatement())
                                .getSelectStatement();
        com.dream.antlr.smt.ListColumnStatement selectList =
                (com.dream.antlr.smt.ListColumnStatement) selectStatement.getSelectList();
        return selectList.getColumnList()[0];
    }

    /**
     * 增强语法渲染结果快照，保存最终 SQL 与提取出的绑定参数。
     */
    private static final class RenderResult {
        private final String sql;
        private final List<ArgInvoker.ParamInfo> parameters;

        private RenderResult(String sql, List<ArgInvoker.ParamInfo> parameters) {
            this.sql = sql;
            this.parameters = parameters;
        }
    }
}
