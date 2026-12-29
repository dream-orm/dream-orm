package com.dream.tests.system.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.sql.ToMySQL;
import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.*;
import com.dream.system.config.Configuration;
import com.dream.system.table.factory.DefaultTableFactory;
import com.dream.tests.fixtures.db.Account;
import com.dream.util.common.ObjectWrapper;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class DynamicSqlInvokerTest {
    private final ToMySQL toSQL = new ToMySQL();

    @Test
    void registersCanonicalFunctionNames() {
        DefaultInvokerFactory factory = new DefaultInvokerFactory();

        assertNotNull(factory.getInvoker(ArgInvoker.FUNCTION));
        assertNotNull(factory.getInvoker(RemoveNullInvoker.FUNCTION));
        assertNotNull(factory.getInvoker(RemoveEmptyInvoker.FUNCTION));
        assertNotNull(factory.getInvoker(RawInvoker.FUNCTION));
        assertNotNull(factory.getInvoker(InsertMapInvoker.FUNCTION));
        assertNotNull(factory.getInvoker(InsertMapsInvoker.FUNCTION));
    }

    @Test
    void foreachExpandsACollectionIntoPositionalParameters() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("ids", Arrays.asList(3, 5, 8));
        List<Invoker> active = new ArrayList<>();
        Assist assist = assist(args);

        String sql = new ForEachInvoker().invoke(
                AntlrUtil.invokerStatement(ForEachInvoker.FUNCTION,
                        new SymbolStatement.LetterStatement("ids")),
                assist,
                toSQL,
                active
        );

        assertEquals("?,?,?", sql);
        assertTrue(active.isEmpty());
        ArgInvoker argInvoker = argInvoker(assist);
        assertEquals(3, argInvoker.getParamInfoList().size());
        assertEquals("ids.0", argInvoker.getParamInfoList().get(0).getParamName());
        assertEquals(8, argInvoker.getParamInfoList().get(2).getParamValue());
    }

    @Test
    void foreachSupportsArraysAndTheIndexItemForm() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("ids", new Integer[]{10, 20});
        assertEquals("?,?", foreach("ids", args));

        List<Invoker> active = new ArrayList<>();
        Map<String, Object> itemArgs = new HashMap<>();
        itemArgs.put("names", Arrays.asList("first", "second"));
        String sql = new ForEachInvoker().invoke(
                invoker(ForEachInvoker.FUNCTION,
                        new SymbolStatement.LetterStatement("names"),
                        invoker(RawInvoker.FUNCTION,
                                new SymbolStatement.LetterStatement("item"))),
                assist(itemArgs),
                toSQL,
                active
        );
        assertEquals("first,second", sql);
        assertFalse(itemArgs.containsKey("index"));
        assertFalse(itemArgs.containsKey("item"));
    }

    @Test
    void foreachRejectsInvalidArgumentsAndMissingOrScalarValues() throws Exception {
        ForEachInvoker invoker = new ForEachInvoker();
        assertThrows(AntlrException.class, () -> invoke(
                invoker,
                invoker(ForEachInvoker.FUNCTION),
                assist(new HashMap<>())
        ));
        assertThrows(AntlrException.class, () -> invoke(
                invoker,
                invoker(ForEachInvoker.FUNCTION,
                        literal("a"), literal("b"), literal("c")),
                assist(new HashMap<>())
        ));

        Map<String, Object> scalar = new HashMap<>();
        scalar.put("ids", "not-a-collection");
        AntlrException exception = assertThrows(AntlrException.class,
                () -> foreach("ids", scalar));
        assertTrue(exception.getMessage().contains("不是集合或数组"));

        assertNull(foreach("missing", new HashMap<>()));
    }

    @Test
    void betweenCreatesTwoRangeParametersAndValidatesArityAndSize() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("range", Arrays.asList(18, 65));
        Assist assist = assist(args);

        String sql = new BetweenInvoker().invoke(
                invoker(BetweenInvoker.FUNCTION,
                        new SymbolStatement.LetterStatement("age"),
                        new SymbolStatement.LetterStatement("range")),
                assist,
                toSQL,
                new ArrayList<>()
        );

        assertTrue(sql.startsWith("age BETWEEN "));
        assertEquals(2, argInvoker(assist).getParamInfoList().size());

        assertThrows(AntlrException.class, () -> new BetweenInvoker().invoke(
                invoker(BetweenInvoker.FUNCTION, literal("age")),
                assist(args),
                toSQL,
                new ArrayList<>()
        ));
        args.put("range", Collections.singletonList(1));
        AntlrException size = assertThrows(AntlrException.class, () -> between(args));
        assertEquals("集合数量必须是2", size.getMessage());

        args.put("range", "invalid");
        assertThrows(AntlrException.class, () -> between(args));
    }

    @Test
    void rawWritesConfiguredSqlAndRejectsWrongArity() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("where", "tenant_id=1");
        RawInvoker invoker = new RawInvoker();

        String sql = invoker.invoke(
                invoker(RawInvoker.FUNCTION, literal("where")),
                assist(args),
                toSQL,
                new ArrayList<>()
        );

        assertEquals("tenant_id=1", sql);
        args.put("where", null);
        assertEquals("", invoker.invoke(
                invoker(RawInvoker.FUNCTION, literal("where")),
                assist(args),
                toSQL,
                new ArrayList<>()
        ));
        AntlrException arity = assertThrows(AntlrException.class, () -> invoker.invoke(
                invoker(RawInvoker.FUNCTION, literal("a"), literal("b")),
                assist(args),
                toSQL,
                new ArrayList<>()
        ));
        assertEquals("函数@raw参数个数错误", arity.getMessage());
    }

    @Test
    void removeNullAndRemoveEmptyOnlyTreatTheirOwnEmptyValuesAsEmpty() throws Exception {
        RemoveNullInvoker removeNull = new RemoveNullInvoker();
        RemoveEmptyInvoker removeEmpty = new RemoveEmptyInvoker();
        assertTrue(removeNull.isEmpty(null));
        assertFalse(removeNull.isEmpty(""));
        assertTrue(removeEmpty.isEmpty(null));
        assertTrue(removeEmpty.isEmpty(""));
        assertFalse(removeEmpty.isEmpty("value"));

        InvokerStatement empty = AntlrUtil.invokerStatement(RemoveNullInvoker.FUNCTION);
        empty.setParamStatement(null);
        assertEquals("1=1", removeNull.invoke(empty, assist(new HashMap<>()), toSQL, new ArrayList<>()));

        InvokerStatement value = invoker(RemoveNullInvoker.FUNCTION, literal("1=1"));
        assertEquals("1=1", removeNull.invoke(value, assist(new HashMap<>()), toSQL, new ArrayList<>()));
    }

    @Test
    void insertInvokerMapsAnAnnotatedObjectToTableColumns() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("view", new Account("Alice", 28));
        Assist assist = assist(args);
        InvokerStatement statement = invoker(
                InsertInvoker.FUNCTION,
                new SymbolStatement.LetterStatement("view")
        );

        String sql = new InsertInvoker().invoke(
                statement,
                assist,
                toSQL,
                new ArrayList<>()
        );

        assertEquals("INSERT  INTO `account`(`id`,`name`,`age`)VALUES(?,?,?)", sql);
        assertEquals(ArgInvoker.ParamInfo.class, argInvoker(assist).getParamInfoList().get(0).getClass());
        assertEquals("view.id", argInvoker(assist).getParamInfoList().get(0).getParamName());
    }

    @Test
    void insertInvokerRejectsMissingUnboundAndUnregisteredObjects() {
        Map<String, Object> args = new HashMap<>();
        DreamRunTimeException missing = assertThrows(DreamRunTimeException.class, () -> insert(args, "view"));
        assertEquals("插入对象不能为空", missing.getMessage());

        args.put("view", new UnboundView());
        DreamRunTimeException unbound = assertThrows(DreamRunTimeException.class, () -> insert(args, "view"));
        assertTrue(unbound.getMessage().contains("未绑定表"));

        args.put("view", new MissingTable());
        DreamRunTimeException unregistered = assertThrows(DreamRunTimeException.class, () -> insert(args, "view"));
        assertTrue(unregistered.getMessage().contains("未在TableFactory注册"));
    }

    @Test
    void insertMapUsesMetadataColumnsAndReportsShapeErrors() throws Exception {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("name", "Alice");
        row.put("age", 28);
        Map<String, Object> args = new HashMap<>();
        args.put("row", row);
        Assist assist = assist(args);

        String sql = insertMap(assist, "account", "row");
        assertEquals("INSERT  INTO `account`(`name`,`age`)VALUES(?,?)", sql);

        assertThrows(DreamRunTimeException.class,
                () -> insertMap(args, "account"));
        args.put("row", "not-a-map");
        DreamRunTimeException type = assertThrows(DreamRunTimeException.class,
                () -> insertMap(args, "account", "row"));
        assertEquals("插入对象必须为Map", type.getMessage());

        row.put("missing", "value");
        args.put("row", row);
        DreamRunTimeException column = assertThrows(DreamRunTimeException.class,
                () -> insertMap(args, "account", "row"));
        assertTrue(column.getMessage().contains("不存在字段missing"));
    }

    @Test
    void insertMapsCreatesOneParameterGroupPerRowAndValidatesInputs() throws Exception {
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("name", "Alice");
        first.put("age", 28);
        Map<String, Object> second = new LinkedHashMap<>();
        second.put("name", "Bob");
        second.put("age", 35);
        Map<String, Object> args = new HashMap<>();
        args.put("rows", Arrays.asList(first, second));
        Assist assist = assist(args);

        String sql = insertMaps(assist, "account", "rows");
        assertEquals(
                "INSERT  INTO `account`(`name`,`age`)VALUES(?,?),(?,?)",
                sql
        );
        assertEquals(4, argInvoker(assist).getParamInfoList().size());
        assertEquals("rows.1.age", argInvoker(assist).getParamInfoList().get(3).getParamName());

        args.put("rows", "not-a-collection");
        DreamRunTimeException type = assertThrows(DreamRunTimeException.class,
                () -> insertMaps(args, "account", "rows"));
        assertEquals("插入对象必须为集合", type.getMessage());

        Map<String, Object> invalid = new LinkedHashMap<>();
        invalid.put("unknown", 1);
        args.put("rows", Collections.singletonList(invalid));
        assertThrows(DreamRunTimeException.class, () -> insertMaps(args, "account", "rows"));
        assertThrows(DreamRunTimeException.class, () -> insertMaps(args, "account"));
    }

    private String foreach(String property, Map<String, Object> args) throws Exception {
        return new ForEachInvoker().invoke(
                invoker(ForEachInvoker.FUNCTION, new SymbolStatement.LetterStatement(property)),
                assist(args),
                toSQL,
                new ArrayList<>()
        );
    }

    private String between(Map<String, Object> args) throws Exception {
        return new BetweenInvoker().invoke(
                invoker(BetweenInvoker.FUNCTION,
                        new SymbolStatement.LetterStatement("age"),
                        new SymbolStatement.LetterStatement("range")),
                assist(args),
                toSQL,
                new ArrayList<>()
        );
    }

    private String insert(Map<String, Object> args, String property) throws Exception {
        return new InsertInvoker().invoke(
                invoker(InsertInvoker.FUNCTION, new SymbolStatement.LetterStatement(property)),
                assist(args),
                toSQL,
                new ArrayList<>()
        );
    }

    private String insertMap(Map<String, Object> args, String table, String property) throws Exception {
        return insertMap(assist(args), table, property);
    }

    private String insertMap(Map<String, Object> args, String table) throws Exception {
        return insertMap(args, table, null);
    }

    private String insertMap(Assist assist, String table, String property) throws Exception {
        Statement[] params = property == null
                ? new Statement[]{literal(table)}
                : new Statement[]{literal(table), literal(property)};
        return new InsertMapInvoker().invoke(
                AntlrUtil.invokerStatement(InsertMapInvoker.FUNCTION, params),
                assist,
                toSQL,
                new ArrayList<>()
        );
    }

    private String insertMaps(Map<String, Object> args, String table, String property) throws Exception {
        return insertMaps(assist(args), table, property);
    }

    private String insertMaps(Map<String, Object> args, String table) throws Exception {
        return insertMaps(args, table, null);
    }

    private String insertMaps(Assist assist, String table, String property) throws Exception {
        Statement[] params = property == null
                ? new Statement[]{literal(table)}
                : new Statement[]{literal(table), literal(property)};
        return new InsertMapsInvoker().invoke(
                AntlrUtil.invokerStatement(InsertMapsInvoker.FUNCTION, params),
                assist,
                toSQL,
                new ArrayList<>()
        );
    }

    private InvokerStatement invoker(String function, Statement... parameters) {
        return AntlrUtil.invokerStatement(function, parameters);
    }

    private SymbolStatement.LetterStatement literal(String value) {
        return new SymbolStatement.LetterStatement(value);
    }

    private Assist assist(Map<String, Object> args) {
        Configuration configuration = new Configuration();
        DefaultTableFactory tableFactory = new DefaultTableFactory();
        tableFactory.addTableInfo(Account.class);
        configuration.setTableFactory(tableFactory);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        custom.put(Configuration.class, configuration);
        return new Assist(new DefaultInvokerFactory(), custom);
    }

    private ArgInvoker argInvoker(Map<String, Object> args) {
        return argInvoker(assist(args));
    }

    private ArgInvoker argInvoker(Assist assist) {
        return (ArgInvoker) assist.getInvoker(ArgInvoker.FUNCTION);
    }

    private String invoke(Invoker invoker, InvokerStatement statement, Assist assist) throws Exception {
        return invoker.invoke(statement, assist, toSQL, new ArrayList<>());
    }

    private static class UnboundView {
    }

    @com.dream.system.annotation.Table("missing_in_factory")
    private static class MissingTable {
    }
}
