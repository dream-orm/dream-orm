package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

import java.util.Locale;

/**
 * MySQL LOAD DATA {@code [LOCAL] INFILE} 解析器。
 */
public class LoadDataExpr extends SqlExpr {
    private final LoadDataStatement loadDataStatement =
            new LoadDataStatement();

    public LoadDataExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.LOAD);
    }

    @Override
    protected Statement exprLoad(ExprInfo exprInfo) throws AntlrException {
        push();
        consumeWord("DATA");

        ExprInfo priority = current();
        if (acceptType(ExprType.LOW_PRIORITY)
                || acceptWord("CONCURRENT")) {
            loadDataStatement.setPriority(
                    priority.getInfo().toUpperCase(Locale.ROOT)
            );
        }
        if (acceptWord("LOCAL")) {
            loadDataStatement.setLocal(true);
        }

        consumeType(ExprType.INFILE, "LOAD DATA之后需要INFILE");
        loadDataStatement.setInfile(parseString("INFILE之后需要文件路径"));

        if (acceptType(ExprType.REPLACE)) {
            loadDataStatement.setConflictMode("REPLACE");
        } else if (acceptType(ExprType.IGNORE)) {
            loadDataStatement.setConflictMode("IGNORE");
        }

        consumeType(ExprType.INTO, "INFILE之后需要INTO TABLE");
        consumeType(ExprType.TABLE, "INTO之后需要TABLE");
        Statement table = parseSymbol("INTO TABLE之后需要表名");
        if (acceptType(ExprType.PARTITION)) {
            TablePartitionStatement partition =
                    new TablePartitionStatement();
            partition.setTable(table);
            partition.setPartitions(parseBrace("PARTITION之后需要分区列表"));
            table = partition;
        }
        loadDataStatement.setTable(table);

        if (isType(ExprType.CHARACTER)) {
            push();
            consumeType(ExprType.SET, "CHARACTER之后需要SET");
            loadDataStatement.setCharacterSet(
                    parseSymbol("CHARACTER SET之后需要字符集")
            );
        }

        parseFieldsOptions();
        parseLinesOptions();
        parseIgnoreLines();

        ExprInfo current = current();
        if (current != null && current.getExprType() == ExprType.LBRACE) {
            loadDataStatement.setColumns(
                    parseBrace("LOAD DATA列清单缺少右括号")
            );
            current = current();
        }
        if (current != null && current.getExprType() == ExprType.SET) {
            push();
            ListColumnStatement assignments =
                    (ListColumnStatement) new ListColumnExpr(
                            exprReader,
                            new ExprInfo(ExprType.COMMA, ","),
                            myFunctionFactory
                    ).expr();
            if (assignments.getColumnList().length == 0) {
                throw syntaxError(
                        current(),
                        "LOAD DATA SET之后需要赋值"
                );
            }
            loadDataStatement.setSetStatement(assignments);
            current = current();
        }
        if (!isEnd()) {
            throw syntaxError(current, "LOAD DATA存在无法解析的选项");
        }
        setExprTypes(ExprType.NIL);
        return expr();
    }

    private void parseFieldsOptions() throws AntlrException {
        ExprInfo current = current();
        if (!isWord(current, "FIELDS")
                && !isWord(current, "COLUMNS")) {
            return;
        }
        loadDataStatement.setFieldsSpecified(true);
        push();
        while (true) {
            current = current();
            if (isType(current, ExprType.TERMINATED)) {
                if (loadDataStatement.getFieldsTerminatedBy() != null) {
                    throw syntaxError(current, "FIELDS TERMINATED BY重复定义");
                }
                push();
                consumeType(ExprType.BY, "TERMINATED之后需要BY");
                loadDataStatement.setFieldsTerminatedBy(
                        parseString("TERMINATED BY之后需要字符串")
                );
            } else if (isType(current, ExprType.OPTIONALLY)) {
                if (loadDataStatement.getEnclosedBy() != null) {
                    throw syntaxError(current, "ENCLOSED BY重复定义");
                }
                push();
                consumeType(ExprType.ENCLOSED, "OPTIONALLY之后需要ENCLOSED");
                consumeType(ExprType.BY, "ENCLOSED之后需要BY");
                loadDataStatement.setOptionallyEnclosed(true);
                loadDataStatement.setEnclosedBy(
                        parseString("ENCLOSED BY之后需要字符")
                );
            } else if (isType(current, ExprType.ENCLOSED)) {
                if (loadDataStatement.getEnclosedBy() != null) {
                    throw syntaxError(current, "ENCLOSED BY重复定义");
                }
                push();
                consumeType(ExprType.BY, "ENCLOSED之后需要BY");
                loadDataStatement.setEnclosedBy(
                        parseString("ENCLOSED BY之后需要字符")
                );
            } else if (isType(current, ExprType.ESCAPED)) {
                if (loadDataStatement.getEscapedBy() != null) {
                    throw syntaxError(current, "ESCAPED BY重复定义");
                }
                push();
                consumeType(ExprType.BY, "ESCAPED之后需要BY");
                loadDataStatement.setEscapedBy(
                        parseString("ESCAPED BY之后需要字符")
                );
            } else {
                return;
            }
        }
    }

    private void parseLinesOptions() throws AntlrException {
        ExprInfo current = current();
        if (!isType(current, ExprType.LINES)) {
            return;
        }
        loadDataStatement.setLinesSpecified(true);
        push();
        while (true) {
            current = current();
            if (isType(current, ExprType.STARTING)) {
                if (loadDataStatement.getLinesStartingBy() != null) {
                    throw syntaxError(current, "LINES STARTING BY重复定义");
                }
                push();
                consumeType(ExprType.BY, "STARTING之后需要BY");
                loadDataStatement.setLinesStartingBy(
                        parseString("LINES STARTING BY之后需要字符串")
                );
            } else if (isType(current, ExprType.TERMINATED)) {
                if (loadDataStatement.getLinesTerminatedBy() != null) {
                    throw syntaxError(current, "LINES TERMINATED BY重复定义");
                }
                push();
                consumeType(ExprType.BY, "TERMINATED之后需要BY");
                loadDataStatement.setLinesTerminatedBy(
                        parseString("LINES TERMINATED BY之后需要字符串")
                );
            } else {
                return;
            }
        }
    }

    private void parseIgnoreLines() throws AntlrException {
        ExprInfo current = current();
        if (current == null
                || current.getExprType() != ExprType.IGNORE) {
            return;
        }
        push();
        current = current();
        if (current == null || current.getExprType() != ExprType.NUMBER) {
            throw syntaxError(current, "IGNORE之后需要跳过的行数");
        }
        loadDataStatement.setIgnoreLines(
                new SymbolStatement.NumberStatement(current.getInfo())
        );
        push();
        current = current();
        if (current == null
                || (current.getExprType() != ExprType.LINES
                && current.getExprType() != ExprType.ROWS)) {
            throw syntaxError(current, "跳过的行数之后需要LINES或ROWS");
        }
        push();
    }

    private Statement parseSymbol(String message) throws AntlrException {
        ExprInfo current = current();
        Statement statement =
                new SymbolExpr(exprReader, myFunctionFactory).expr();
        if (statement == null) {
            throw syntaxError(current, message);
        }
        return statement;
    }

    private Statement parseString(String message) throws AntlrException {
        ExprInfo current = current();
        if (current == null
                || (current.getExprType() != ExprType.STR
                && current.getExprType() != ExprType.JAVA_STR)) {
            throw syntaxError(current, message);
        }
        return parseSymbol(message);
    }

    private Statement parseBrace(String message) throws AntlrException {
        ExprInfo current = current();
        if (current == null || current.getExprType() != ExprType.LBRACE) {
            throw syntaxError(current, message);
        }
        Statement statement =
                new BraceExpr(exprReader, myFunctionFactory).expr();
        if (!(statement instanceof BraceStatement)) {
            throw syntaxError(current, message);
        }
        return statement;
    }

    private boolean acceptWord(String word) throws AntlrException {
        ExprInfo current = current();
        if (!isWord(current, word)) {
            return false;
        }
        push();
        return true;
    }

    private boolean acceptType(ExprType type) throws AntlrException {
        ExprInfo current = current();
        if (current == null || current.getExprType() != type) {
            return false;
        }
        push();
        return true;
    }

    private void consumeWord(String word) throws AntlrException {
        ExprInfo current = current();
        if (!isWord(current, word)) {
            throw syntaxError(current, "此处需要" + word);
        }
        push();
    }

    private void consumeType(ExprType type, String message)
            throws AntlrException {
        ExprInfo current = current();
        if (current == null || current.getExprType() != type) {
            throw syntaxError(current, message);
        }
        push();
    }

    private ExprInfo current() {
        return exprReader.getLastInfo();
    }

    private boolean isType(ExprType expected) {
        return isType(current(), expected);
    }

    private boolean isType(ExprInfo exprInfo, ExprType expected) {
        return exprInfo != null && exprInfo.getExprType() == expected;
    }

    private boolean isEnd() {
        ExprInfo current = current();
        return current == null
                || current.getExprType() == ExprType.SEMICOLON
                || current.getExprType() == ExprType.ACC;
    }

    private boolean isWord(ExprInfo exprInfo, String word) {
        return exprInfo != null
                && word.equalsIgnoreCase(exprInfo.getInfo());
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
        return loadDataStatement;
    }
}
