package com.dream.tests.tdengine;

import com.dream.antlr.sql.ToSQL;
import com.dream.flex.def.ColumnDef;
import com.dream.flex.def.FunctionDef;
import com.dream.tdengine.def.TdFunctionDef;
import com.dream.tdengine.sql.ToTdEngine;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class TdFunctionDefTest {
    private final ToSQL toSQL = new ToTdEngine();

    private static Stream<Arguments> tdFunctions() {
        return Stream.of(
                function("database", TdFunctionDef::database, "DATABASE()"),
                function("client-version", TdFunctionDef::client_version, "CLIENT_VERSION()"),
                function("server-version", TdFunctionDef::server_version, "SERVER_VERSION()"),
                function("server-status", TdFunctionDef::server_status, "SERVER_STATUS()"),
                function("today", TdFunctionDef::today, "TODAY()"),
                function("timezone", TdFunctionDef::timezone, "TIMEZONE()"),
                function("current-user", TdFunctionDef::current_user, "CURRENT_USER()"),
                function("iso8601", () -> TdFunctionDef.to_iso8601("ts"), "TO_ISO8601(ts)"),
                function("iso8601-timezone", () -> TdFunctionDef.to_iso8601("ts", "UTC"),
                        "TO_ISO8601(ts,'UTC')"),
                function("json", () -> TdFunctionDef.to_json("payload"), "TO_JSON(payload)"),
                function("timediff",
                        () -> TdFunctionDef.timediff_1s("started", FunctionDef.column("finished")),
                        "TIMEDIFF(started,`finished`,1s)"),
                function("timediff-days",
                        () -> TdFunctionDef.timediff_1d(FunctionDef.column("a"),
                                FunctionDef.column("b")),
                        "TIMEDIFF(`a`,`b`,1d)"),
                function("timediff-default",
                        () -> TdFunctionDef.timediff("a", FunctionDef.column("b")),
                        "TIMEDIFF(a,`b`)"),
                function("percentile-default",
                        () -> TdFunctionDef.apercentile_default("latency", 95),
                        "APERCENTILE(latency,95,'default')"),
                function("percentile-tdigest",
                        () -> TdFunctionDef.apercentile_tDigest("latency", 99),
                        "APERCENTILE(latency,99,'t-digest')"),
                function("elapsed", () -> TdFunctionDef.elapsed("duration", "1s"),
                        "ELAPSED(duration,1s)"),
                function("elapsed-minute", () -> TdFunctionDef.elapsed_1m("duration"),
                        "ELAPSED(duration,1m)"),
                function("least-squares", () -> TdFunctionDef.leastsquares("value", 1D, 2D),
                        "LEASTSQUARES(value,1.0,2.0)"),
                function("spread", () -> TdFunctionDef.spread("temperature"),
                        "SPREAD(temperature)"),
                function("stddev", () -> TdFunctionDef.stddev("temperature"),
                        "STDDEV(temperature)"),
                function("hyperloglog", () -> TdFunctionDef.hyperloglog("user_id"),
                        "HYPERLOGLOG(user_id)"),
                function("bottom", () -> TdFunctionDef.bottom("value", 5), "BOTTOM(value,5)"),
                function("first", () -> TdFunctionDef.first("value"), "FIRST(value)"),
                function("last", () -> TdFunctionDef.last("value"), "LAST(value)"),
                function("last-row", () -> TdFunctionDef.last_row("value"), "LAST_ROW(value)"),
                function("mode", () -> TdFunctionDef.mode("value"), "MODE(value)"),
                function("sample", () -> TdFunctionDef.sample("value", 10), "SAMPLE(value,10)"),
                function("tail", () -> TdFunctionDef.tail("value", 5), "TAIL(value,5)"),
                function("tail-offset", () -> TdFunctionDef.tail("value", 5, 2),
                        "TAIL(value,5,2)"),
                function("top", () -> TdFunctionDef.top("value", 5), "TOP(value,5)"),
                function("unique", () -> TdFunctionDef.unique("value"), "UNIQUE(value)"),
                function("csum", () -> TdFunctionDef.csum("value"), "CSUM(value)")
        );
    }

    private static Arguments function(String name, Supplier<ColumnDef> definition, String expected) {
        return arguments(name, definition, expected);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tdFunctions")
    void buildsTdEngineFunctions(String name, Supplier<ColumnDef> definition,
                                 String expected) throws Exception {
        ColumnDef column = definition.get();
        assertEquals(expected, toSQL.toStr(column.getStatement(), null, null));
    }
}
