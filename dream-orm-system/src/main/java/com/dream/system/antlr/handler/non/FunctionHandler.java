package com.dream.system.antlr.handler.non;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.FunctionStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * 动态函数表达式处理器。
 * 检查函数参数渲染结果，只要某个参数因动态条件被消去为空，就把整个函数表达式输出为空，交由上层条件继续裁剪。
 */
public class FunctionHandler extends AbstractHandler {
    private static final NullFlag NULL_FLAG = new NullFlag();

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        assist.setCustom(NullFlag.class, null);
        return statement;
    }

    @Override
    protected Handler[] handlerBound() {
        return new Handler[]{new ParamListHandler()};
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof FunctionStatement;
    }

    @Override
    protected String handlerAfter(Statement statement, Assist assist, String sql, int life) throws AntlrException {
        if (assist.getCustom(NullFlag.class) != null) {
            assist.setCustom(NullFlag.class, null);
            return "";
        } else {
            return super.handlerAfter(statement, assist, sql, life);
        }
    }

    /**
     * 监测函数子表达式是否被消去的辅助处理器。
     */
    public static class ParamListHandler extends AbstractHandler {

        @Override
        protected String handlerAfter(Statement statement, Assist assist, String sql, int life) throws AntlrException {
            if ("".equals(sql)) {
                assist.setCustom(NullFlag.class, NULL_FLAG);
                return "";
            }
            return sql;
        }

        @Override
        protected boolean interest(Statement statement, Assist assist) {
            return true;
        }
    }

    /**
     * 标记当前函数存在空参数的内部状态对象。
     */
    private static class NullFlag {

    }
}
