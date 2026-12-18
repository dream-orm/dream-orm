package com.dream.tests.flex;

import com.dream.antlr.config.Assist;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.sql.ToMySQL;
import com.dream.flex.config.DataType;
import com.dream.flex.config.DateType;
import com.dream.flex.def.ColumnDef;
import com.dream.flex.def.FunctionDef;
import com.dream.flex.invoker.TakeMarkInvoker;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.MarkInvoker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class FlexFunctionMatrixTest {

    private static Stream<Arguments> stringAndMathFunctions() {
        return Stream.of(
                function("find_in_set", () -> FunctionDef.find_in_set("tags", "a,b"),
                        "FIND_IN_SET(`tags`,'a,b')"),
                function("instr", () -> FunctionDef.instr("name", "x"),
                        "INSTR(`name`,`x`)"),
                function("locate", () -> FunctionDef.locate("x", "name"),
                        "LOCATE(`x`,`name`)"),
                function("locate-position", () -> FunctionDef.locate("x", "name", 2),
                        "LOCATE(`x`,`name`,2)"),
                function("left", () -> FunctionDef.left("name", 3),
                        "LEFT(`name`,3)"),
                function("repeat", () -> FunctionDef.repeat("x", 3),
                        "REPEAT(`x`,3)"),
                function("right", () -> FunctionDef.right("name", 3),
                        "RIGHT(`name`,3)"),
                function("ltrim", () -> FunctionDef.ltrim("name"),
                        "LTRIM(`name`)"),
                function("rtrim", () -> FunctionDef.rtrim("name"),
                        "RTRIM(`name`)"),
                function("trim", () -> FunctionDef.trim("name"),
                        "TRIM(`name`)"),
                function("reverse", () -> FunctionDef.reverse("name"),
                        "REVERSE(`name`)"),
                function("replace", () -> FunctionDef.replace("name", "a", "b"),
                        "REPLACE(`name`,'a','b')"),
                function("strcmp", () -> FunctionDef.strcmp("a", "b"),
                        "STRCMP(`a`,`b`)"),
                function("lcase", () -> FunctionDef.lcase(FunctionDef.column("name")),
                        "LCASE(`name`)"),
                function("upper-column", () -> FunctionDef.upper(FunctionDef.column("name")),
                        "UPPER(`name`)"),
                function("substr-one", () -> FunctionDef.substr("name", 2),
                        "SUBSTR(`name`,2)"),
                function("concat-ws", () -> FunctionDef.concat_ws("-", "first", "last"),
                        "CONCAT_WS('-',`first`,`last`)"),
                function("group-concat", () -> FunctionDef.group_concat("name"),
                        "GROUP_CONCAT(`name`)"),
                function("group-concat-distinct", () -> FunctionDef.group_concat(true, "name"),
                        "GROUP_CONCAT(DISTINCT `name`)"),
                function("group-concat-separator", () -> FunctionDef.group_concat("name", "|"),
                        "GROUP_CONCAT(`name` SEPARATOR '|')"),
                function("abs", () -> FunctionDef.abs("x"), "ABS(`x`)"),
                function("avg", () -> FunctionDef.avg("x"), "AVG(`x`)"),
                function("avg-distinct", () -> FunctionDef.avg(true, FunctionDef.column("x")),
                        "AVG(DISTINCT `x`)"),
                function("sum", () -> FunctionDef.sum("x"), "SUM(`x`)"),
                function("sum-distinct", () -> FunctionDef.sum(true, FunctionDef.column("x")),
                        "SUM(DISTINCT `x`)"),
                function("count-all", FunctionDef::count, "COUNT(*)"),
                function("count", () -> FunctionDef.count("x"), "COUNT(`x`)"),
                function("count-distinct", () -> FunctionDef.count(true, "x"),
                        "COUNT(DISTINCT `x`)"),
                function("ceil", () -> FunctionDef.ceil("x"), "CEIL(`x`)"),
                function("ceiling", () -> FunctionDef.ceiling("x"), "CEILING(`x`)"),
                function("floor", () -> FunctionDef.floor("x"), "FLOOR(`x`)"),
                function("rand", FunctionDef::rand, "RAND()"),
                function("pi", FunctionDef::pi, "PI()"),
                function("max", () -> FunctionDef.max("x"), "MAX(`x`)"),
                function("min", () -> FunctionDef.min("x"), "MIN(`x`)"),
                function("sign", () -> FunctionDef.sign("x"), "SIGN(`x`)"),
                function("truncate", () -> FunctionDef.truncate("x", "y"),
                        "TRUNCATE(`x`,`y`)"),
                function("round", () -> FunctionDef.round("x"), "ROUND(`x`)"),
                function("round-digits", () -> FunctionDef.round("x", "y"),
                        "ROUND(`x`,`y`)"),
                function("pow", () -> FunctionDef.pow("x", "y"), "POW(`x`,`y`)"),
                function("power", () -> FunctionDef.power("x", "y"), "POWER(`x`,`y`)"),
                function("sqrt", () -> FunctionDef.sqrt("x"), "SQRT(`x`)"),
                function("exp", () -> FunctionDef.exp("x"), "EXP(`x`)"),
                function("mod", () -> FunctionDef.mod("x", "y"), "MOD(`x`,`y`)"),
                function("ln", () -> FunctionDef.ln("x"), "LN(`x`)"),
                function("log", () -> FunctionDef.log("x"), "LOG(`x`)"),
                function("log-base", () -> FunctionDef.log("x", "y"), "LOG(`x`,`y`)"),
                function("log2", () -> FunctionDef.log2("x"), "LOG2(`x`)"),
                function("log10", () -> FunctionDef.log10("x"), "LOG10(`x`)"),
                function("sin", () -> FunctionDef.sin("x"), "SIN(`x`)"),
                function("asin", () -> FunctionDef.asin("x"), "ASIN(`x`)"),
                function("cos", () -> FunctionDef.cos("x"), "COS(`x`)"),
                function("acos", () -> FunctionDef.acos("x"), "ACOS(`x`)"),
                function("tan", () -> FunctionDef.tan("x"), "TAN(`x`)"),
                function("atan", () -> FunctionDef.atan("x"), "ATAN(`x`)"),
                function("atan2", () -> FunctionDef.atan2("x", "y"), "ATAN2(`x`,`y`)"),
                function("cot", () -> FunctionDef.cot("x"), "COT(`x`)")
        );
    }

    private static Stream<Arguments> dateFunctions() {
        return Stream.of(
                function("date-add", () -> FunctionDef.date_add("d", 2, DateType.DAY),
                        "DATE_ADD(`d`,INTERVAL 2 DAY)"),
                function("date-sub", () -> FunctionDef.date_sub("d", 1, DateType.MONTH),
                        "DATE_SUB(`d`,INTERVAL 1 MONTH)"),
                function("date-format", () -> FunctionDef.date_format("d", "%Y-%m"),
                        "DATE_FORMAT(`d`,'%Y-%m')"),
                function("str-to-date", () -> FunctionDef.str_to_date("s", "%Y-%m"),
                        "STR_TO_DATE(`s`,'%Y-%m')"),
                function("curdate", FunctionDef::curdate, "CURDATE()"),
                function("datediff", () -> FunctionDef.datediff("a", "b"),
                        "DATEDIFF(`a`,`b`)"),
                function("year", () -> FunctionDef.year("d"), "YEAR(`d`)"),
                function("day", () -> FunctionDef.day("d"), "DAY(`d`)"),
                function("dayofweek", () -> FunctionDef.dayofweek("d"), "DAYOFWEEK(`d`)"),
                function("dayofyear", () -> FunctionDef.dayofyear("d"), "DAYOFYEAR(`d`)"),
                function("weekofyear", () -> FunctionDef.weekofyear("d"), "WEEKOFYEAR(`d`)"),
                function("hour", () -> FunctionDef.hour("d"), "HOUR(`d`)"),
                function("last-day", () -> FunctionDef.last_day("d"), "LAST_DAY(`d`)"),
                function("minute", () -> FunctionDef.minute("d"), "MINUTE(`d`)"),
                function("month", () -> FunctionDef.month("d"), "MONTH(`d`)"),
                function("quarter", () -> FunctionDef.quarter("d"), "QUARTER(`d`)"),
                function("date", () -> FunctionDef.date("d"), "DATE(`d`)"),
                function("second", () -> FunctionDef.second("d"), "SECOND(`d`)"),
                function("now", FunctionDef::now, "NOW()"),
                function("sysdate", FunctionDef::sysdate, "SYSDATE()"),
                function("isnull", () -> FunctionDef.isnull("x"), "ISNULL(`x`)"),
                function("ifnull", () -> FunctionDef.ifnull("x", "0"), "IFNULL(`x`,`0`)"),
                function("lpad", () -> FunctionDef.lpad("x", 3, "0"), "LPAD(`x`,3,'0')"),
                function("rpad", () -> FunctionDef.rpad("x", 3, "0"), "RPAD(`x`,3,0)"),
                function("nullif", () -> FunctionDef.nullif("x", "y"), "NULLIF(`x`,`y`)"),
                function("convert", () -> FunctionDef.convert("x", DataType.SIGNED),
                        "CONVERT(`x`,SIGNED)"),
                function("cast", () -> FunctionDef.cast("x", DataType.DECIMAL),
                        "CAST(`x` AS DECIMAL)"),
                function("space", () -> FunctionDef.space(3), "SPACE(3)"),
                function("unix-timestamp", () -> FunctionDef.unix_timestamp("d"),
                        "UNIX_TIMESTAMP(`d`)"),
                function("from-unixtime", () -> FunctionDef.from_unixtime("n"),
                        "FROM_UNIXTIME(`n`)"),
                function("to-char", () -> FunctionDef.to_char("x"), "CONVERT(`x`,CHAR)"),
                function("to-number", () -> FunctionDef.to_number("x"),
                        "CONVERT(`x`,DECIMAL)"),
                function("char-length", () -> FunctionDef.charLength("name"),
                        "CHAR_LENGTH(`name`)"),
                function("current-date", FunctionDef::currentDate, "CURRENT_DATE()"),
                function("current-time", FunctionDef::currentTime, "CURRENT_TIME()"),
                function("timestamp", () -> FunctionDef.timestamp("d"),
                        "TIMESTAMP(`d`)"),
                function("weekday", () -> FunctionDef.weekday("d"),
                        "WEEKDAY(`d`)"),
                function("json-extract", () -> FunctionDef.jsonExtract("payload", "$.id"),
                        "JSON_EXTRACT(`payload`,'$.id')"),
                function("json-unquote", () -> FunctionDef.jsonUnquote("payload"),
                        "JSON_UNQUOTE(`payload`)"),
                function("json-array-columns",
                        () -> FunctionDef.jsonArray(FunctionDef.column("id"), FunctionDef.column("name")),
                        "JSON_ARRAY(`id`,`name`)"),
                function("json-array-agg", () -> FunctionDef.jsonArrayAgg("name"),
                        "JSON_ARRAYAGG(`name`)")
        );
    }

    private static Arguments function(String name, Supplier<ColumnDef> definition, String expected) {
        return arguments(name, definition, expected);
    }

    @Test
    void bindsJsonValuesAndCanonicalizesJsonObjectKeys() throws Exception {
        Rendered jsonObject = render(FunctionDef.jsonObject(
                "id", FunctionDef.column("id"),
                "status", "ACTIVE"
        ));
        Rendered jsonArray = render(FunctionDef.jsonArray(
                FunctionDef.column("id"),
                7
        ));

        assertEquals("JSON_OBJECT('id',`id`,'status',?)", jsonObject.sql);
        assertEquals(Arrays.asList("ACTIVE"), jsonObject.values);
        assertEquals("JSON_ARRAY(`id`,?)", jsonArray.sql);
        assertEquals(Arrays.asList(7), jsonArray.values);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("stringAndMathFunctions")
    void buildsStringAggregateAndMathFunctions(String name, Supplier<ColumnDef> definition,
                                               String expected) throws Exception {
        assertFunction(definition, expected);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("dateFunctions")
    void buildsDateAndConversionFunctions(String name, Supplier<ColumnDef> definition,
                                          String expected) throws Exception {
        assertFunction(definition, expected);
    }

    private void assertFunction(Supplier<ColumnDef> definition, String expected) throws Exception {
        assertEquals(
                expected,
                new ToMySQL().toStr(definition.get().getStatement(), null, null)
        );
    }

    private Rendered render(ColumnDef columnDef) throws Exception {
        DefaultInvokerFactory factory = new DefaultInvokerFactory();
        factory.addInvoker(TakeMarkInvoker.FUNCTION, TakeMarkInvoker::new);
        List<Invoker> invokers = new ArrayList<>();
        invokers.add(factory.getInvoker(TakeMarkInvoker.FUNCTION));
        invokers.add(factory.getInvoker(MarkInvoker.FUNCTION));
        Assist assist = new Assist(factory, null);
        String sql = new ToMySQL().toStr(columnDef.getStatement(), assist, invokers);
        MarkInvoker markInvoker = (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        List<Object> values = new ArrayList<>();
        for (MarkInvoker.ParamInfo paramInfo : markInvoker.getParamInfoList()) {
            values.add(paramInfo.getParamValue());
        }
        return new Rendered(sql, values);
    }

    private static final class Rendered {
        private final String sql;
        private final List<Object> values;

        private Rendered(String sql, List<Object> values) {
            this.sql = sql;
            this.values = values;
        }
    }
}
