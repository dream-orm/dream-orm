package com.dream.system.util;

import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.Statement;
import com.dream.system.antlr.invoker.MarkInvoker;

/**
 * SQL 函数 AST 判断工具。
 * 识别节点是否为 InvokerStatement，以及是否使用参数绑定标记函数。
 */
public class InvokerUtil {
    public static boolean isMark(Statement statement) {
        if (InvokerUtil.isInvoker(statement)) {
            InvokerStatement invokerStatement = (InvokerStatement) statement;
            String function = invokerStatement.getFunction();
            return MarkInvoker.FUNCTION.equals(function);
        } else {
            return false;
        }
    }

    public static boolean isInvoker(Statement statement) {
        if (statement == null) {
            return false;
        }
        return statement instanceof InvokerStatement;
    }

}
