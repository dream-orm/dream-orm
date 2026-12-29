package com.dream.antlr.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;
import com.dream.antlr.util.AntlrUtil;

import java.util.List;

/**
 * SQL Server 2008 兼容方言。
 * 在 SQL Server 公共转换规则上使用 ROW_NUMBER 分页，并关闭 2008 不支持的聚合和日期函数。
 */
public class ToSQLServer08 extends ToSQLServer {
    /**
     * SQL Server 2008 不支持 2016 才引入的 DROP ... IF EXISTS DDL 语法。
     */
    @Override
    protected boolean ddlSupportsIfExists() {
        return false;
    }

    @Override
    protected boolean ddlSupportsDropIndexIfExists() {
        return false;
    }

    @Override
    protected boolean ddlSupportsReplaceView() {
        return false;
    }

    @Override
    protected boolean supportsStringAgg() {
        return false;
    }

    @Override
    protected boolean supportsFormatFunction() {
        return false;
    }

    @Override
    protected boolean supportsConcatWs() {
        return false;
    }

    @Override
    protected String toString(QueryStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        LimitStatement limitStatement = statement.getLimitStatement();
        if (limitStatement != null) {
            Statement first;
            Statement second;
            if (limitStatement.isOffset()) {
                first = limitStatement.getSecond();
                second = limitStatement.getFirst();
            } else {
                first = limitStatement.getFirst();
                second = limitStatement.getSecond();
            }
            statement.setLimitStatement(null);
            OrderStatement orderStatement = statement.getOrderStatement();
            if (orderStatement == null) {
                orderStatement = new OrderStatement();
                orderStatement.setStatement(new SymbolStatement.LetterStatement("(select 0)"));
            }
            statement.setOrderStatement(null);
            FuncOverStatement funcOverStatement = new FuncOverStatement();
            funcOverStatement.setFunctionStatement(new FunctionStatement.RowNumberStatement());
            OverStatement overStatement = new OverStatement();
            WindowSpecificationStatement specification =
                    new WindowSpecificationStatement();
            specification.setOrderStatement(orderStatement);
            overStatement.setSpecification(specification);
            funcOverStatement.setOverStatement(overStatement);
            AliasStatement aliasStatement = AntlrUtil.aliasStatement(funcOverStatement, new SymbolStatement.LetterStatement("V_R_N"));
            statement.getSelectStatement().getSelectList().add(aliasStatement);
            ListColumnStatement listColumnStatement = AntlrUtil.listColumnStatement(",", "*");
            ConditionStatement conditionStatement;
            if (second != null) {
                conditionStatement = AntlrUtil.conditionStatement(AntlrUtil.conditionStatement(new SymbolStatement.LetterStatement("V_R_N"), new OperStatement.LEQStatement(), second), new OperStatement.ANDStatement(), AntlrUtil.conditionStatement(new SymbolStatement.LetterStatement("V_R_N"), new OperStatement.GTStatement(), first));
            } else {
                conditionStatement = AntlrUtil.conditionStatement(new SymbolStatement.LetterStatement("V_R_N"), new OperStatement.LEQStatement(), first);
            }
            statement = AntlrUtil.queryStatement(listColumnStatement, AntlrUtil.aliasStatement(new BraceStatement(statement), new SymbolStatement.LetterStatement("V_T")), conditionStatement);
        }
        return super.toString(statement, assist, invokerList);
    }
}
