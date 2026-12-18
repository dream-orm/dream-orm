package com.dream.tests.flex;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToMySQL;
import com.dream.antlr.sql.ToPostgreSQL;
import com.dream.flex.def.ColumnDef;
import com.dream.flex.def.FunctionDef;
import com.dream.flex.def.QueryDef;
import com.dream.flex.def.WindowDef;
import com.dream.flex.invoker.TakeMarkInvoker;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.dream.flex.def.FunctionDef.column;
import static com.dream.flex.def.FunctionDef.select;
import static org.junit.jupiter.api.Assertions.*;

class FlexWindowDefinitionTest {

    @Test
    void buildsRankingWindowWithPartitionAndOrdering() throws Exception {
        QueryDef query = select(
                column("id"),
                FunctionDef.rowNumber()
                        .over(
                                FunctionDef.window()
                                        .partitionBy(column("dept_id"))
                                        .orderBy(column("salary").desc())
                        )
                        .as("rn")
        ).from("account");

        assertEquals(
                "SELECT `id`,ROW_NUMBER() OVER(PARTITION BY `dept_id` ORDER BY `salary` DESC) `rn` "
                        + "FROM `account` ",
                render(new ToMySQL(), query.statement(), false)
        );
    }

    @Test
    void buildsAggregateWindowWithFrame() throws Exception {
        ColumnDef runningTotal = FunctionDef.sum(column("amount"))
                .over(
                        FunctionDef.window()
                                .partitionBy(column("dept_id"))
                                .orderBy(column("created_at").asc())
                                .rowsBetween(
                                        WindowDef.Bound.unboundedPreceding(),
                                        WindowDef.Bound.currentRow()
                                )
                )
                .as("running_total");

        assertEquals(
                "SUM(`amount`) OVER("
                        + "PARTITION BY `dept_id` ORDER BY `created_at` ASC "
                        + "ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) `running_total`",
                render(new ToMySQL(), runningTotal.getStatement(), false)
        );
    }

    @Test
    void translatesWindowFunctionsToPostgreSql() throws Exception {
        ColumnDef value = FunctionDef.rowNumber()
                .over(
                        FunctionDef.window()
                                .partitionBy(column("dept_id"))
                                .orderBy(column("id").asc())
                )
                .as("rn");

        assertEquals(
                "ROW_NUMBER() OVER(PARTITION BY \"dept_id\" ORDER BY \"id\" ASC) \"rn\"",
                render(new ToPostgreSQL(), value.getStatement(), false)
        );
    }

    @Test
    void buildsStandardRankingAndValueFunctions() throws Exception {
        assertFunction("RANK()", FunctionDef.rank());
        assertFunction("DENSE_RANK()", FunctionDef.denseRank());
        assertFunction("LEAD(`name`,2)", FunctionDef.lead(column("name"), 2));
        assertFunction("LAG(`name`,3)", FunctionDef.lag(column("name"), 3));
        assertFunction("FIRST_VALUE(`name`)", FunctionDef.firstValue(column("name")));
        assertFunction("LAST_VALUE(`name`)", FunctionDef.lastValue(column("name")));
        assertFunction("NTH_VALUE(`name`,2)", FunctionDef.nthValue(column("name"), 2));
        assertFunction("NTILE(4)", FunctionDef.ntile(4));
    }

    @Test
    void bindsLeadDefaultValuesInsteadOfEmbeddingThemInSql() throws Exception {
        Rendered rendered = render(
                FunctionDef.lead(column("name"), 2, "unknown").getStatement()
        );

        assertEquals("LEAD(`name`,2,?)", rendered.sql);
        assertEquals(Arrays.asList("unknown"), rendered.parameterValues);
    }

    @Test
    void validatesWindowArguments() {
        assertThrows(
                DreamRunTimeException.class,
                () -> FunctionDef.window().partitionBy()
        );
        assertThrows(
                DreamRunTimeException.class,
                () -> WindowDef.Bound.preceding(-1)
        );
        assertThrows(
                DreamRunTimeException.class,
                () -> FunctionDef.window().rows(
                        WindowDef.Bound.unboundedFollowing()
                )
        );
        assertThrows(
                DreamRunTimeException.class,
                () -> FunctionDef.ntile(0)
        );
    }

    @Test
    void rejectsGroupsFramesForMySqlAtDialectBoundary() {
        ColumnDef value = FunctionDef.sum(column("amount"))
                .over(
                        FunctionDef.window()
                                .orderBy(column("id").asc())
                                .groupsBetween(
                                        WindowDef.Bound.currentRow(),
                                        WindowDef.Bound.following(1)
                                )
                );

        AntlrException exception = assertThrows(
                AntlrException.class,
                () -> render(new ToMySQL(), value.getStatement(), false)
        );
        assertTrue(exception.getMessage().contains("GROUPS"));
    }

    private void assertFunction(String expected, ColumnDef columnDef) throws Exception {
        assertEquals(expected, render(new ToMySQL(), columnDef.getStatement(), false));
    }

    private Rendered render(Statement statement) throws Exception {
        DefaultInvokerFactory factory = new DefaultInvokerFactory();
        factory.addInvoker(TakeMarkInvoker.FUNCTION, TakeMarkInvoker::new);
        List<Invoker> invokers = new ArrayList<>();
        invokers.add(factory.getInvoker(TakeMarkInvoker.FUNCTION));
        invokers.add(factory.getInvoker(MarkInvoker.FUNCTION));
        Assist assist = new Assist(factory, null);
        String sql = new ToMySQL().toStr(statement, assist, invokers);
        MarkInvoker markInvoker = (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        List<Object> values = new ArrayList<>();
        for (MarkInvoker.ParamInfo paramInfo : markInvoker.getParamInfoList()) {
            values.add(paramInfo.getParamValue());
        }
        return new Rendered(sql, values);
    }

    private String render(
            com.dream.antlr.sql.ToSQL toSQL,
            Statement statement,
            boolean bind
    ) throws Exception {
        if (!bind) {
            return toSQL.toStr(statement, null, null);
        }
        return render(statement).sql;
    }

    private static final class Rendered {
        private final String sql;
        private final List<Object> parameterValues;

        private Rendered(String sql, List<Object> parameterValues) {
            this.sql = sql;
            this.parameterValues = parameterValues;
        }
    }
}
