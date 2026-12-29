package com.dream.mate.util;

import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.*;

/**
 * Mate 模块的 SQL AST 条件拼装工具。
 * 向查询、更新、删除语句追加 WHERE 条件，或向 JOIN 追加 ON 条件，并对原有 OR 条件自动加括号以保持逻辑优先级。
 */
public class MateUtil {
    public static void appendWhere(WhereStatement whereStatement, Statement statement) {
        Statement condition = whereStatement.getStatement();
        condition = groupOrCondition(condition);
        statement = groupOrCondition(statement);
        ConditionStatement conditionStatement = new ConditionStatement();
        conditionStatement.setLeft(condition);
        conditionStatement.setOper(new OperStatement.ANDStatement());
        conditionStatement.setRight(statement);
        whereStatement.setStatement(conditionStatement);
    }

    public static void appendWhere(Statement owner, Statement condition) {
        WhereStatement whereStatement = getWhere(owner);
        if (whereStatement == null) {
            whereStatement = new WhereStatement();
            whereStatement.setStatement(condition);
            setWhere(owner, whereStatement);
        } else {
            appendWhere(whereStatement, condition);
        }
    }

    public static void appendJoinCondition(
            JoinStatement joinStatement,
            Statement condition
    ) throws AntlrException {
        if (joinStatement.isNatural() || joinStatement.getUsing() != null) {
            throw new AntlrException(
                    "NATURAL JOIN和JOIN USING不支持追加治理条件，请改用JOIN ... ON语法"
            );
        }
        Statement joinOn = joinStatement.getOn();
        if (joinOn == null) {
            joinStatement.setOn(condition);
            return;
        }
        joinOn = groupOrCondition(joinOn);
        condition = groupOrCondition(condition);
        ConditionStatement combined = new ConditionStatement();
        combined.setLeft(joinOn);
        combined.setOper(new OperStatement.ANDStatement());
        combined.setRight(condition);
        joinStatement.setOn(combined);
    }

    public static boolean isWhereJoin(JoinStatement joinStatement) {
        return joinStatement instanceof JoinStatement.CommaJoinStatement
                || joinStatement instanceof JoinStatement.CrossJoinStatement
                && joinStatement.getOn() == null;
    }

    private static WhereStatement getWhere(Statement owner) {
        if (owner instanceof QueryStatement) {
            return ((QueryStatement) owner).getWhereStatement();
        }
        if (owner instanceof UpdateStatement) {
            return (WhereStatement) ((UpdateStatement) owner).getWhere();
        }
        if (owner instanceof DeleteStatement) {
            return (WhereStatement) ((DeleteStatement) owner).getWhere();
        }
        throw new IllegalArgumentException(
                "不支持的语句类型：" + owner.getClass().getName()
        );
    }

    private static void setWhere(
            Statement owner,
            WhereStatement whereStatement
    ) {
        if (owner instanceof QueryStatement) {
            ((QueryStatement) owner).setWhereStatement(whereStatement);
        } else if (owner instanceof UpdateStatement) {
            ((UpdateStatement) owner).setWhere(whereStatement);
        } else if (owner instanceof DeleteStatement) {
            ((DeleteStatement) owner).setWhere(whereStatement);
        } else {
            throw new IllegalArgumentException(
                    "不支持的语句类型：" + owner.getClass().getName()
            );
        }
    }

    private static Statement groupOrCondition(Statement condition) {
        if (condition instanceof ConditionStatement
                && ((ConditionStatement) condition).getOper()
                instanceof OperStatement.ORStatement) {
            return new BraceStatement(condition);
        }
        return condition;
    }
}
