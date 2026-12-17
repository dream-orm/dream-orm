package com.dream.tests.flex;

import com.dream.antlr.config.Assist;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToMySQL;
import com.dream.flex.def.*;
import com.dream.flex.factory.DefaultFlexDeleteFactory;
import com.dream.flex.factory.DefaultFlexInsertFactory;
import com.dream.flex.factory.DefaultFlexUpdateFactory;
import com.dream.flex.invoker.TakeMarkInvoker;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.MarkInvoker;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlexMutationDefinitionTest {

    @Test
    void updateBuilderSupportsColumnValuesAndConditions() throws Exception {
        UpdateTableDef updateTable = new DefaultFlexUpdateFactory().newUpdateTableDef();
        UpdateColumnDef updateColumns = updateTable.update(FunctionDef.table("account"));
        UpdateDef update = updateColumns
                .set(FunctionDef.column("name"), FunctionDef.column("backup_name"))
                .set(FunctionDef.column("updated_by"), "system")
                .where(FunctionDef.column("id").eq(7));

        String sql = render(update);

        assertTrue(sql.startsWith("UPDATE `account` SET "));
        assertTrue(sql.contains("`name`=`backup_name`"));
        assertTrue(sql.contains("`updated_by`=?"));
        assertTrue(sql.contains("`id`=?"));
    }

    @Test
    void updateBuilderSupportsMapsAndSubqueries() throws Exception {
        Map<ColumnDef, Object> values = new LinkedHashMap<>();
        values.put(FunctionDef.column("age"), 30);
        UpdateColumnDef columns = new DefaultFlexUpdateFactory()
                .newUpdateTableDef()
                .update(FunctionDef.table("account"));
        columns.setMap(values);
        columns.set(FunctionDef.column("score"),
                FunctionDef.select(FunctionDef.column("max_score"))
                        .from(FunctionDef.table("score")));
        UpdateDef update = columns.where(FunctionDef.column("id").eq(1));

        String sql = render(update);

        assertTrue(sql.contains("`age`=?"), sql);
        assertTrue(sql.contains("`score`=(SELECT `max_score` FROM `score` )"), sql);
    }

    @Test
    void deleteBuilderSupportsTablesAndConditions() throws Exception {
        DeleteTableDef builder = new DefaultFlexDeleteFactory().newDeleteTableDef();
        DeleteWhereDef withWhere = builder.delete(FunctionDef.table("account"));
        DeleteDef delete = withWhere.where(
                FunctionDef.column("age").lt(18).and(FunctionDef.column("active").eq(0))
        );

        String sql = render(delete);

        assertTrue(sql.startsWith("DELETE FROM `account` WHERE "));
        assertTrue(sql.contains("`age`<?"));
        assertTrue(sql.contains("`active`=?"));
    }

    @Test
    void insertBuilderSupportsColumnsAndPositionalValues() throws Exception {
        InsertIntoTableDef table = new DefaultFlexInsertFactory().newInsertIntoTableDef();
        InsertIntoColumnsDef columns = table.insertInto(FunctionDef.table("account"));
        InsertIntoValuesDef values = columns.columns(
                FunctionDef.column("name"),
                FunctionDef.column("age")
        );
        InsertDef insert = values.values("Alice", 28);

        String sql = render(insert);

        assertTrue(sql.startsWith("INSERT  INTO `account`(`name`,`age`)VALUES"));
        assertEquals(2, count(sql, '?'));
    }

    @Test
    void insertBuilderSupportsMapAndRowListForms() throws Exception {
        Map<ColumnDef, Object> map = new LinkedHashMap<>();
        map.put(FunctionDef.column("name"), "Alice");
        map.put(FunctionDef.column("age"), 28);
        InsertIntoColumnsDef columns = new DefaultFlexInsertFactory()
                .newInsertIntoTableDef()
                .insertInto(FunctionDef.table("account"));
        InsertDef fromMap = columns.valuesMap(map);

        InsertIntoValuesDef rows = new DefaultFlexInsertFactory()
                .newInsertIntoTableDef()
                .insertInto(FunctionDef.table("account"))
                .columns(
                        FunctionDef.column("name"),
                        FunctionDef.column("age")
                );
        InsertDef fromList = rows.valuesList(
                Arrays.asList("Alice", "Bob"),
                value -> new Object[]{value, 30}
        );

        String mapSql = render(fromMap);
        String listSql = render(fromList);

        assertTrue(mapSql.contains("`name`,`age`"));
        assertEquals(2, count(mapSql, '?'));
        assertEquals(4, count(listSql, '?'));
        assertTrue(listSql.contains("),("), listSql);
    }

    @Test
    void insertBuilderSupportsQueryValues() throws Exception {
        InsertIntoValuesDef columns = new DefaultFlexInsertFactory()
                .newInsertIntoTableDef()
                .insertInto(FunctionDef.table("account"))
                .columns(FunctionDef.column("name"));
        InsertDef insert = columns.values(
                FunctionDef.select(FunctionDef.column("name"))
                        .from(FunctionDef.table("legacy_account"))
        );

        String sql = render(insert);

        assertTrue(sql.contains("INSERT  INTO `account`(`name`)"));
        assertTrue(sql.contains("SELECT `name` FROM `legacy_account`"));
    }

    private String render(UpdateDef update) throws Exception {
        return renderStatement(update.statement());
    }

    private String render(DeleteDef delete) throws Exception {
        return renderStatement(delete.statement());
    }

    private String render(InsertDef insert) throws Exception {
        return renderStatement(insert.statement());
    }

    private String renderStatement(Statement statement) throws Exception {
        DefaultInvokerFactory factory = new DefaultInvokerFactory();
        factory.addInvoker(TakeMarkInvoker.FUNCTION, TakeMarkInvoker::new);
        List<Invoker> invokers = new ArrayList<>();
        invokers.add(factory.getInvoker(TakeMarkInvoker.FUNCTION));
        invokers.add(factory.getInvoker(MarkInvoker.FUNCTION));
        return new ToMySQL().toStr(
                statement,
                new Assist(factory, null),
                invokers
        );
    }

    private int count(String value, char expected) {
        int count = 0;
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) == expected) {
                count++;
            }
        }
        return count;
    }
}
