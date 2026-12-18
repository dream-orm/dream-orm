package com.dream.tests.flex;

import com.dream.antlr.smt.*;
import com.dream.antlr.sql.ToMySQL;
import com.dream.antlr.sql.ToPostgreSQL;
import com.dream.flex.def.*;
import com.dream.flex.def.defaults.DefaultQueryDef;
import com.dream.flex.factory.DefaultFlexQueryFactory;
import com.dream.flex.statement.TakeMarkInvokerStatement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class FlexDefinitionTest {

    private static Stream<Arguments> functions() {
        return Stream.of(
                arguments(FunctionDef.ascii("name"), "ASCII(`name`)"),
                arguments(FunctionDef.length("name"), "LENGTH(`name`)"),
                arguments(FunctionDef.concat("first", "last"), "CONCAT(`first`,`last`)"),
                arguments(FunctionDef.coalesce("name", "unknown"), "COALESCE(`name`,`unknown`)"),
                arguments(FunctionDef.lower("name"), "LOWER(`name`)"),
                arguments(FunctionDef.upper("name"), "UPPER(`name`)"),
                arguments(FunctionDef.substr(FunctionDef.column("name"), 1, 2),
                        "SUBSTR(`name`,1,2)")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("functions")
    void buildsPortableFunctionColumns(ColumnDef column, String expected)
            throws Exception {
        assertEquals(expected, new ToMySQL().toStr(column.getStatement(), null, null));
    }

    @Test
    void buildsQualifiedColumnsAliasesAndSortDirections() throws Exception {
        ColumnDef qualified = new ColumnDef(new TableDef("account", "a"), "name");
        ColumnDef aliased = FunctionDef.col("age").as("years");

        assertEquals("`a`.`name`", sql(qualified.getStatement()));
        assertEquals("age `years`", sql(aliased.getStatement()));
        assertEquals("age ASC", sql(FunctionDef.col("age").asc().getStatement()));
        assertEquals("age DESC", sql(FunctionDef.col("age").desc().getStatement()));
        assertEquals("\"a\".\"name\"",
                new ToPostgreSQL().toStr(
                        new ColumnDef(new TableDef("account", "a"), "name").getStatement(),
                        null,
                        null
                ));
    }

    @Test
    void buildsEveryComparisonAndRangeOperation() {
        assertOperation(FunctionDef.col("age").eq(18), OperStatement.EQStatement.class, 18);
        assertOperation(FunctionDef.col("age").neq(18), OperStatement.NEQStatement.class, 18);
        assertOperation(FunctionDef.col("age").lt(18), OperStatement.LTStatement.class, 18);
        assertOperation(FunctionDef.col("age").leq(18), OperStatement.LEQStatement.class, 18);
        assertOperation(FunctionDef.col("age").gt(18), OperStatement.GTStatement.class, 18);
        assertOperation(FunctionDef.col("age").geq(18), OperStatement.GEQStatement.class, 18);
    }

    @Test
    void buildsInAndBetweenOperationsWithTypedParameterMetadata() {
        ConditionDef in = FunctionDef.column("status").in("ACTIVE", "PENDING");
        ConditionStatement inCondition = (ConditionStatement) in.getStatement();
        assertInstanceOf(OperStatement.INStatement.class, inCondition.getOper());
        BraceStatement values = (BraceStatement) inCondition.getRight();
        ListColumnStatement valueList = (ListColumnStatement) values.getStatement();
        assertEquals(2, valueList.getColumnList().length);
        assertEquals("ACTIVE", ((TakeMarkInvokerStatement) valueList.getColumnList()[0]).getValue());
        assertEquals("status", ((TakeMarkInvokerStatement) valueList.getColumnList()[0]).getColumn());

        ConditionDef between = FunctionDef.col("age").between(18, 65);
        ConditionStatement betweenCondition = (ConditionStatement) between.getStatement();
        assertInstanceOf(OperStatement.BETWEENStatement.class, betweenCondition.getOper());
        ConditionStatement range = (ConditionStatement) betweenCondition.getRight();
        assertEquals(18, ((TakeMarkInvokerStatement) range.getLeft()).getValue());
        assertEquals(65, ((TakeMarkInvokerStatement) range.getRight()).getValue());
    }

    @Test
    void supportsNullChecksAndCollectionFilters() {
        ConditionStatement isNull = (ConditionStatement) FunctionDef.col("deleted_at").isNull().getStatement();
        assertInstanceOf(OperStatement.ISStatement.class, isNull.getOper());
        assertEquals("deleted_at IS NULL", render(isNull));

        ConditionStatement notNull = (ConditionStatement) FunctionDef.col("deleted_at").isNotNull().getStatement();
        assertEquals("deleted_at IS  NOT NULL", render(notNull));

        ConditionDef like = FunctionDef.column("name").like("dream");
        ConditionStatement likeCondition = (ConditionStatement) like.getStatement();
        assertInstanceOf(OperStatement.LIKEStatement.class, likeCondition.getOper());
        assertInstanceOf(com.dream.antlr.smt.FunctionStatement.ConcatStatement.class,
                likeCondition.getRight());
    }

    @Test
    void combinesConditionsAndDropsInactiveBranches() throws Exception {
        ColumnDef a = FunctionDef.col("a");
        ColumnDef b = FunctionDef.col("b");
        ColumnDef c = FunctionDef.col("c");
        ColumnDef d = FunctionDef.col("d");
        ColumnDef e = FunctionDef.col("e");
        ColumnDef f = FunctionDef.col("f");
        ConditionDef combined = a.eq(b).and(c.eq(d)).or(e.eq(f));
        ConditionDef inactive = a.eq(b).when(false);
        ConditionDef kept = a.eq(b).when(true);

        assertEquals("a=b AND c=d OR e=f", sql(combined.getStatement()));
        assertNull(inactive.getStatement());
        assertSame(kept.getStatement(), inactive.and(kept).getStatement());
        assertSame(kept.getStatement(), kept.and(inactive).getStatement());
        assertNotNull(combined.getStatement());
    }

    @Test
    void assemblesACompleteQueryFromChainedDefinitions() throws Exception {
        DefaultQueryDef query = new DefaultQueryDef(new DefaultFlexQueryFactory());
        FromDef from = query.select(false,
                FunctionDef.column("name").as("display_name"),
                FunctionDef.coalesce("age", "0").as("age_value"));
        WhereDef where = from.from(new TableDef("account", "a"));
        HavingDef having = where.where(
                FunctionDef.col("a").eq(FunctionDef.col("b"))
        );
        LimitDef limited = having.orderBy(FunctionDef.column("age").desc());
        QueryDef finished = ((ForUpdateDef) ((UnionDef) limited)).forUpdate();

        assertEquals(
                "SELECT `name` `display_name`,COALESCE(`age`,`0`) `age_value` "
                        + "FROM `account` `a` WHERE a=b ORDER BY `age` DESC FOR UPDATE",
                sql(finished.statement())
        );
    }

    @Test
    void buildsJoinTreesWithAndWithoutExplicitConditions() throws Exception {
        TableDef joined = new TableDef("account", "a")
                .leftJoin("profile", "profile.account_id", "account.id")
                .innerJoin(FunctionDef.table("role"))
                .on(FunctionDef.col("role.id").eq(FunctionDef.col("account.role_id")));

        String joinSql = sql(joined.getJoinList());
        assertEquals(
                "LEFT JOIN `profile`  ON `profile.account_id`=`account.id` "
                        + "INNER JOIN `role`  ON role.id=account.role_id",
                joinSql
        );
    }

    @Test
    void buildsStandardJoinFormsIncludingNaturalFullAndUsing()
            throws Exception {
        assertEquals(
                "CROSS JOIN `tenant` ",
                sql(new TableDef("account")
                        .crossJoin("tenant")
                        .getJoinList())
        );
        assertEquals(
                "INNER JOIN `profile`  "
                        + "USING (`tenant_id`,`account_id`)",
                sql(new TableDef("account")
                        .join("profile")
                        .using("tenant_id", "account_id")
                        .getJoinList())
        );
        assertEquals(
                "FULL JOIN `profile`  ON profile.id=account.id",
                sql(new TableDef("account")
                        .fullJoin("profile")
                        .on(
                                FunctionDef.col("profile.id").eq(
                                        FunctionDef.col("account.id")
                                )
                        )
                        .getJoinList())
        );
        assertEquals(
                "NATURAL JOIN `profile`  "
                        + "NATURAL LEFT JOIN `role` ",
                sql(new TableDef("account")
                        .naturalJoin("profile")
                        .naturalLeftJoin("role")
                        .getJoinList())
        );
    }

    @Test
    void buildsChainedStandardSetOperations() throws Exception {
        QueryDef unionDef = (QueryDef) FunctionDef.select("id").from("a");
        QueryDef second = (QueryDef) FunctionDef.select("id").from("b");
        QueryDef third = (QueryDef) FunctionDef.select("id").from("c");
        QueryDef fourth = (QueryDef) FunctionDef.select("id").from("d");

        UnionDef operations = (UnionDef) unionDef;
        operations.union(second)
                .intersect(third)
                .exceptAll(fourth);

        assertEquals(
                "SELECT `id` FROM `a`  "
                        + "UNION SELECT `id` FROM `b`  "
                        + "INTERSECT SELECT `id` FROM `c`  "
                        + "EXCEPT ALL SELECT `id` FROM `d` ",
                sql(unionDef.statement())
        );
    }

    @Test
    void buildsStandardAndRecursiveCteQueries() throws Exception {
        QueryDef cte = flexQuery("account", "id");
        QueryDef main = (QueryDef) FunctionDef.select("id").from("active");
        QueryDef withQuery = FunctionDef.with("active", cte)
                .query(main);

        assertEquals(
                "WITH `active` AS "
                        + "(SELECT `id` FROM `account` )"
                        + "SELECT `id` FROM `active` ",
                sql(withQuery.flexStatement())
        );

        QueryDef recursiveCte =
                (QueryDef) FunctionDef.select(FunctionDef.col(1))
                        .from("dual");
        QueryDef recursiveMain =
                (QueryDef) FunctionDef.select("n").from("seq");
        QueryDef recursive = FunctionDef.withRecursive(
                "seq",
                new String[]{"n"},
                recursiveCte
        ).query(recursiveMain);

        assertEquals(
                "WITH RECURSIVE `seq`(`n`) AS "
                        + "(SELECT 1 FROM `dual` )"
                        + "SELECT `n` FROM `seq` ",
                sql(recursive.flexStatement())
        );
    }

    private QueryDef flexQuery(String table, String column) {
        return (QueryDef) FunctionDef.select(column).from(table);
    }

    private void assertOperation(
            ConditionDef condition,
            Class<? extends OperStatement> operator,
            Object expectedValue
    ) {
        ConditionStatement statement = (ConditionStatement) condition.getStatement();
        assertInstanceOf(operator, statement.getOper());
        TakeMarkInvokerStatement mark = (TakeMarkInvokerStatement) statement.getRight();
        assertEquals(expectedValue, mark.getValue());
        assertEquals("age", mark.getColumn());
    }

    private String sql(Statement statement) throws Exception {
        return new ToMySQL().toStr(statement, null, null);
    }

    private String render(Statement statement) {
        try {
            return sql(statement);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
