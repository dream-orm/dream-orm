package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

/**
 * SELECT 查询主体解析器。
 * 解析 SELECT、INTO、FROM、WHERE、GROUP、HAVING、WINDOW、ORDER、LIMIT、集合运算及锁定子句。
 */
public class QueryExpr extends SqlExpr {
    //查询抽象树
    private final QueryStatement queryStatement = new QueryStatement();


    public QueryExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.SELECT);
    }

    @Override
    protected Statement exprSelect(ExprInfo exprInfo) throws AntlrException {
        SelectExpr selectExpr = new SelectExpr(exprReader, myFunctionFactory);
        Statement statement = selectExpr.expr();
        queryStatement.setSelectStatement((SelectStatement) statement);
        this.setExprTypes(ExprType.INTO, ExprType.FROM, ExprType.WINDOW, ExprType.UNION, ExprType.INTERSECT, ExprType.EXCEPT, ExprType.FOR, ExprType.LOCK, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprFrom(ExprInfo exprInfo) throws AntlrException {
        FromExpr fromExpr = new FromExpr(exprReader, myFunctionFactory);
        Statement statement = fromExpr.expr();
        queryStatement.setFromStatement((FromStatement) statement);
        setExprTypes(ExprType.INTO, ExprType.WHERE, ExprType.GROUP, ExprType.WINDOW, ExprType.ORDER, ExprType.LIMIT, ExprType.UNION, ExprType.INTERSECT, ExprType.EXCEPT, ExprType.FOR, ExprType.LOCK, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprWhere(ExprInfo exprInfo) throws AntlrException {
        WhereExpr whereExpr = new WhereExpr(exprReader, myFunctionFactory);
        queryStatement.setWhereStatement((WhereStatement) whereExpr.expr());
        setExprTypes(ExprType.INTO, ExprType.GROUP, ExprType.WINDOW, ExprType.ORDER, ExprType.LIMIT, ExprType.UNION, ExprType.INTERSECT, ExprType.EXCEPT, ExprType.FOR, ExprType.LOCK, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprGroup(ExprInfo exprInfo) throws AntlrException {
        GroupExpr groupExpr = new GroupExpr(exprReader, myFunctionFactory);
        queryStatement.setGroupStatement((GroupStatement) groupExpr.expr());
        setExprTypes(ExprType.INTO, ExprType.HAVING, ExprType.WINDOW, ExprType.ORDER, ExprType.LIMIT, ExprType.UNION, ExprType.INTERSECT, ExprType.EXCEPT, ExprType.FOR, ExprType.LOCK, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprHaving(ExprInfo exprInfo) throws AntlrException {
        HavingExpr havingExpr = new HavingExpr(exprReader, myFunctionFactory);
        queryStatement.setHavingStatement((HavingStatement) havingExpr.expr());
        setExprTypes(ExprType.INTO, ExprType.WINDOW, ExprType.ORDER, ExprType.LIMIT, ExprType.UNION, ExprType.INTERSECT, ExprType.EXCEPT, ExprType.FOR, ExprType.LOCK, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprWindow(ExprInfo exprInfo) throws AntlrException {
        WindowExpr windowExpr = new WindowExpr(exprReader, myFunctionFactory);
        queryStatement.setWindowStatement((WindowStatement) windowExpr.expr());
        setExprTypes(ExprType.INTO, ExprType.ORDER, ExprType.LIMIT, ExprType.UNION, ExprType.INTERSECT, ExprType.EXCEPT, ExprType.FOR, ExprType.LOCK, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprOrder(ExprInfo exprInfo) throws AntlrException {
        OrderExpr orderExpr = new OrderExpr(exprReader, myFunctionFactory);
        queryStatement.setOrderStatement((OrderStatement) orderExpr.expr());
        setExprTypes(ExprType.INTO, ExprType.LIMIT, ExprType.UNION, ExprType.INTERSECT, ExprType.EXCEPT, ExprType.FOR, ExprType.LOCK, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprOffSet(ExprInfo exprInfo) throws AntlrException {
        return exprPage(exprInfo);
    }

    @Override
    protected Statement exprLimit(ExprInfo exprInfo) throws AntlrException {
        return exprPage(exprInfo);
    }

    private Statement exprPage(ExprInfo exprInfo) throws AntlrException {
        LimitExpr limitExpr = new LimitExpr(exprReader, myFunctionFactory);
        queryStatement.setLimitStatement((LimitStatement) limitExpr.expr());
        setExprTypes(ExprType.INTO, ExprType.UNION, ExprType.INTERSECT, ExprType.EXCEPT, ExprType.FOR, ExprType.LOCK, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprUnion(ExprInfo exprInfo) throws AntlrException {
        return exprSetOperation("UNION");
    }

    @Override
    protected Statement exprIntersect(ExprInfo exprInfo) throws AntlrException {
        return exprSetOperation("INTERSECT");
    }

    @Override
    protected Statement exprExcept(ExprInfo exprInfo) throws AntlrException {
        return exprSetOperation("EXCEPT");
    }

    private Statement exprSetOperation(String operator) throws AntlrException {
        // UNION、INTERSECT、EXCEPT 共用同一套链式解析，保持 MySQL 中从左到右的结合顺序。
        UnionExpr unionExpr = new UnionExpr(
                exprReader,
                myFunctionFactory,
                operator
        );
        UnionStatement unionStatement = (UnionStatement) unionExpr.expr();
        UnionStatement existing = queryStatement.getUnionStatement();
        if (existing == null) {
            queryStatement.setUnionStatement(unionStatement);
        } else {
            appendUnion(existing, unionStatement);
        }
        setExprTypes(
                ExprType.UNION,
                ExprType.INTERSECT,
                ExprType.EXCEPT,
                ExprType.INTO,
                ExprType.FOR,
                ExprType.LOCK,
                ExprType.NIL
        );
        return expr();
    }

    private void appendUnion(
            UnionStatement head,
            UnionStatement next
    ) {
        UnionStatement tail = head;
        while (tail.getNext() != null) {
            tail = tail.getNext();
        }
        tail.setNext(next);
    }

    @Override
    protected Statement exprInto(ExprInfo exprInfo) throws AntlrException {
        // MySQL 允许 SELECT ... INTO 出现在多个子句位置，AST 中统一归并到一个节点。
        if (queryStatement.getSelectIntoStatement() != null) {
            throw new AntlrException("SQL语法错误：SELECT INTO重复定义");
        }
        queryStatement.setSelectIntoStatement(
                (SelectIntoStatement) new SelectIntoExpr(
                        exprReader,
                        myFunctionFactory
                ).expr()
        );
        setExprTypes(
                ExprType.FROM,
                ExprType.WHERE,
                ExprType.GROUP,
                ExprType.HAVING,
                ExprType.WINDOW,
                ExprType.ORDER,
                ExprType.LIMIT,
                ExprType.UNION,
                ExprType.INTERSECT,
                ExprType.EXCEPT,
                ExprType.FOR,
                ExprType.LOCK,
                ExprType.NIL
        );
        return expr();
    }

    @Override
    protected Statement exprFor(ExprInfo exprInfo) throws AntlrException {
        ForUpdateExpr forUpdateExpr = new ForUpdateExpr(exprReader, myFunctionFactory);
        ForUpdateStatement forUpdateStatement = (ForUpdateStatement) forUpdateExpr.expr();
        queryStatement.setForUpdateStatement(forUpdateStatement);
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLock(ExprInfo exprInfo) throws AntlrException {
        LockInShareModeExpr lockExpr =
                new LockInShareModeExpr(exprReader, myFunctionFactory);
        queryStatement.setForUpdateStatement(
                (ForUpdateStatement) lockExpr.expr()
        );
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return queryStatement;
    }
}
