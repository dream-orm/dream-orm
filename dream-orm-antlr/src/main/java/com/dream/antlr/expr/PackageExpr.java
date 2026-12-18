package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.BraceStatement;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.UnionStatement;

/**
 * SQL 解析入口。
 * 识别完整语句或多条语句，将输入解析为 PackageStatement 并作为方言翻译的根 AST。
 */
public class PackageExpr extends SqlExpr {
    private final PackageStatement statement = new PackageStatement();

    public PackageExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(
                ExprType.LBRACE,
                ExprType.INVOKER,
                ExprType.SELECT,
                ExprType.INSERT,
                ExprType.UPDATE,
                ExprType.DELETE,
                ExprType.CREATE,
                ExprType.ALTER,
                ExprType.DROP,
                ExprType.RENAME,
                ExprType.TRUNCATE,
                ExprType.LOAD,
                ExprType.TABLE,
                ExprType.WITH,
                ExprType.REPLACE,
                ExprType.VALUES,
                ExprType.ACC
        );
    }

    private static Statement parseQueryExpression(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) throws AntlrException {
        Statement result = parseQueryTerm(exprReader, myFunctionFactory);
        if (isSetOperator(exprReader.getLastInfo())) {
            result = new QuerySetExpr(
                    exprReader,
                    myFunctionFactory,
                    result
            ).expr();
        }
        return result;
    }

    private static Statement parseQueryTerm(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        ExprType type = current == null
                ? ExprType.ERR
                : current.getExprType();
        if (type == ExprType.LBRACE) {
            exprReader.push();
            Statement inner = parseQueryExpression(
                    exprReader,
                    myFunctionFactory
            );
            ExprInfo close = exprReader.getLastInfo();
            if (close == null || close.getExprType() != ExprType.RBRACE) {
                throw querySyntaxError(
                        exprReader,
                        close,
                        "括号查询缺少右括号"
                );
            }
            exprReader.push();
            return new BraceStatement(inner);
        }
        if (type == ExprType.SELECT) {
            return new QueryExpr(exprReader, myFunctionFactory).expr();
        }
        if (type == ExprType.WITH) {
            return new WithExpr(exprReader, myFunctionFactory).expr();
        }
        if (type == ExprType.VALUES) {
            return new TableValueExpr(exprReader, myFunctionFactory).expr();
        }
        throw querySyntaxError(
                exprReader,
                current,
                "此处需要查询表达式"
        );
    }

    private static boolean isSetOperator(ExprInfo exprInfo) {
        if (exprInfo == null) {
            return false;
        }
        ExprType type = exprInfo.getExprType();
        return type == ExprType.UNION
                || type == ExprType.INTERSECT
                || type == ExprType.EXCEPT;
    }

    private static AntlrException querySyntaxError(
            ExprReader exprReader,
            ExprInfo exprInfo,
            String message
    ) {
        int position = exprInfo == null ? -1 : exprInfo.getStart();
        return new AntlrException(
                AntlrException.format(
                        "SQL语法错误：" + message,
                        exprReader.getSource(),
                        position
                ),
                exprReader.getSource(),
                position
        );
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        statement.setStatement(
                parseQueryExpression(exprReader, myFunctionFactory)
        );
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprInvoker(ExprInfo exprInfo) throws AntlrException {
        InvokerExpr invokerExpr = new InvokerExpr(exprReader, myFunctionFactory);
        statement.setStatement(invokerExpr.expr());
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprSelect(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprInsert(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprUpdate(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprDelete(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprCreate(ExprInfo exprInfo) throws AntlrException {
        return exprDDL();
    }

    @Override
    protected Statement exprAlter(ExprInfo exprInfo) throws AntlrException {
        return exprDDL();
    }

    @Override
    protected Statement exprDrop(ExprInfo exprInfo) throws AntlrException {
        return exprDDL();
    }

    @Override
    protected Statement exprRename(ExprInfo exprInfo) throws AntlrException {
        return exprDDL();
    }

    @Override
    protected Statement exprTruncate(ExprInfo exprInfo) throws AntlrException {
        return exprDDL();
    }

    @Override
    protected Statement exprLoad(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprTable(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprWith(ExprInfo exprInfo) throws AntlrException {
        WithExpr withExpr = new WithExpr(exprReader, myFunctionFactory);
        statement.setStatement(withExpr.expr());
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprReplace(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprValues(ExprInfo exprInfo) throws AntlrException {
        statement.setStatement(
                new TableValueExpr(exprReader, myFunctionFactory).expr()
        );
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    protected Statement exprDML(ExprInfo exprInfo) throws AntlrException {
        DMLExpr dmlExpr = new DMLExpr(exprReader, myFunctionFactory);
        statement.setStatement(dmlExpr.expr());
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    protected Statement exprDDL() throws AntlrException {
        DdlExpr ddlExpr = new DdlExpr(exprReader, myFunctionFactory);
        statement.setStatement(ddlExpr.expr());
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprSemicolon(ExprInfo exprInfo) throws AntlrException {
        push();
        statement.setSemicolon(true);
        setExprTypes(ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprAcc(ExprInfo exprInfo) throws AntlrException {
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement nil() {
        return statement;
    }

    /**
     * 以括号查询为左操作数的顶层集合运算解析器。
     */
    private static final class QuerySetExpr extends SqlExpr {
        private Statement left;
        private String pendingOperator;
        private boolean pendingAll;

        private QuerySetExpr(
                ExprReader exprReader,
                MyFunctionFactory myFunctionFactory,
                Statement left
        ) {
            super(exprReader, myFunctionFactory);
            this.left = left;
            setExprTypes(
                    ExprType.UNION,
                    ExprType.INTERSECT,
                    ExprType.EXCEPT
            );
        }

        @Override
        protected Statement exprUnion(ExprInfo exprInfo)
                throws AntlrException {
            return exprSet("UNION");
        }

        @Override
        protected Statement exprIntersect(ExprInfo exprInfo)
                throws AntlrException {
            return exprSet("INTERSECT");
        }

        @Override
        protected Statement exprExcept(ExprInfo exprInfo)
                throws AntlrException {
            return exprSet("EXCEPT");
        }

        private Statement exprSet(String operator) throws AntlrException {
            push();
            pendingAll = false;
            ExprInfo current = exprReader.getLastInfo();
            if (current != null && current.getExprType() == ExprType.ALL) {
                pendingAll = true;
                push();
            } else if (current != null
                    && current.getExprType() == ExprType.DISTINCT) {
                push();
            }
            pendingOperator = operator;
            setExprTypes(
                    ExprType.LBRACE,
                    ExprType.SELECT,
                    ExprType.WITH,
                    ExprType.VALUES
            );
            return expr();
        }

        @Override
        protected Statement exprLBrace(ExprInfo exprInfo)
                throws AntlrException {
            return finish(parseQueryTerm(exprReader, myFunctionFactory));
        }

        @Override
        protected Statement exprSelect(ExprInfo exprInfo)
                throws AntlrException {
            return finish(parseQueryTerm(exprReader, myFunctionFactory));
        }

        @Override
        protected Statement exprWith(ExprInfo exprInfo)
                throws AntlrException {
            return finish(parseQueryTerm(exprReader, myFunctionFactory));
        }

        @Override
        protected Statement exprValues(ExprInfo exprInfo)
                throws AntlrException {
            return finish(parseQueryTerm(exprReader, myFunctionFactory));
        }

        private Statement finish(Statement right) throws AntlrException {
            UnionStatement unionStatement = new UnionStatement();
            unionStatement.setLeft(left);
            unionStatement.setOperator(pendingOperator);
            unionStatement.setAll(pendingAll);
            unionStatement.setStatement(right);
            left = unionStatement;
            ExprInfo current = exprReader.getLastInfo();
            if (current != null
                    && (current.getExprType() == ExprType.UNION
                    || current.getExprType() == ExprType.INTERSECT
                    || current.getExprType() == ExprType.EXCEPT)) {
                setExprTypes(
                        ExprType.UNION,
                        ExprType.INTERSECT,
                        ExprType.EXCEPT
                );
            } else {
                setExprTypes(ExprType.NIL);
            }
            return expr();
        }

        @Override
        protected Statement nil() {
            return left;
        }
    }
}
