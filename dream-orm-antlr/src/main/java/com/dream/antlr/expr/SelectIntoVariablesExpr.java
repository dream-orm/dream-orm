package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.SelectIntoStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.UserVariableStatement;

/**
 * SELECT ... INTO @var [, @var ...]。
 */
public class SelectIntoVariablesExpr extends SqlExpr {
    private final SelectIntoStatement selectIntoStatement =
            new SelectIntoStatement();

    public SelectIntoVariablesExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.INVOKER);
    }

    @Override
    protected Statement exprInvoker(ExprInfo exprInfo) throws AntlrException {
        selectIntoStatement.setMode(SelectIntoStatement.Mode.VARIABLES);
        ListColumnStatement targets = new ListColumnStatement(",");
        ExprInfo current = exprInfo;
        while (true) {
            if (current == null
                    || current.getExprType() != ExprType.INVOKER) {
                throw syntaxError(current, "INTO之后需要用户变量");
            }
            push();
            ExprInfo variable = exprReader.getLastInfo();
            if (variable == null
                    || (variable.getExprType() != ExprType.LETTER
                    && variable.getExprType() != ExprType.SINGLE_MARK
                    && variable.getExprType() != ExprType.NUMBER)) {
                throw syntaxError(variable, "@之后需要变量名");
            }
            targets.add(new UserVariableStatement(variable.getInfo()));
            push();
            current = exprReader.getLastInfo();
            if (current != null && current.getExprType() == ExprType.COMMA) {
                push();
                current = exprReader.getLastInfo();
                continue;
            }
            break;
        }
        selectIntoStatement.setTargets(targets);
        return selectIntoStatement;
    }

    private AntlrException syntaxError(ExprInfo exprInfo, String message) {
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
    public Statement nil() {
        return selectIntoStatement;
    }
}
