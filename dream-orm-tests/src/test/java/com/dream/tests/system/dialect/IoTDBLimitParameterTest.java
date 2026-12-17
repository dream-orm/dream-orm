package com.dream.tests.system.dialect;

import com.dream.antlr.config.Assist;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.LimitStatement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.sql.ToIoTDB;
import com.dream.system.antlr.factory.DefaultInvokerFactory;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.util.common.ObjectWrapper;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class IoTDBLimitParameterTest {

    @Test
    public void testNamedParameterOrder() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("rows", 1);
        args.put("skip", 2);
        Map<Class, Object> custom = new HashMap<>();
        custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
        Assist assist = new Assist(new DefaultInvokerFactory(), custom);

        LimitStatement statement = new LimitStatement();
        statement.setOffset(true);
        statement.setFirst(mark("rows"));
        statement.setSecond(mark("skip"));

        assertEquals("OFFSET ? LIMIT ?", new ToIoTDB().toStr(statement, assist, null));

        MarkInvoker markInvoker = (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        List<MarkInvoker.ParamInfo> params = markInvoker.getParamInfoList();
        assertEquals(2, params.size());
        assertEquals("skip", params.get(0).getParamName());
        assertEquals(Integer.valueOf(2), params.get(0).getParamValue());
        assertEquals("rows", params.get(1).getParamName());
        assertEquals(Integer.valueOf(1), params.get(1).getParamValue());
    }

    private InvokerStatement mark(String name) {
        InvokerStatement invoker = new InvokerStatement();
        invoker.setFunction(MarkInvoker.FUNCTION);
        invoker.setParamStatement(new SymbolStatement.LetterStatement(name));
        return invoker;
    }
}
