package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * MySQL {@code LOAD DATA [LOW_PRIORITY | CONCURRENT] [LOCAL] INFILE} 解析器。
 *
 * <p>语句主流程、优先级、LOCAL、INFILE、冲突策略、表选择、字符集、字段格式、
 * 行格式、忽略行数和 SET 赋值均通过 {@code setExprTypes(...)} 状态分发解析，
 * 不再按单词文本判断语法关键字。</p>
 */
public class LoadDataExpr extends SqlExpr {
    private final LoadDataStatement loadDataStatement =
            new LoadDataStatement();
    private ExprType optionSection;
    private boolean tableParsed;
    private boolean partitionParsed;
    private boolean characterSetParsed;
    private boolean characterSetPending;
    private boolean ignoreParsed;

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
        setExprTypes(ExprType.DATA);
        return expr();
    }

    @Override
    protected Statement exprData(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(
                ExprType.LOW_PRIORITY,
                ExprType.CONCURRENT,
                ExprType.LOCAL,
                ExprType.INFILE
        );
        return expr();
    }

    @Override
    protected Statement exprLowPriority(ExprInfo exprInfo)
            throws AntlrException {
        loadDataStatement.setPriority(
                exprInfo.getInfo().toUpperCase(Locale.ROOT)
        );
        return parseOptionalLocalAndInfile();
    }

    @Override
    protected Statement exprConcurrent(ExprInfo exprInfo)
            throws AntlrException {
        loadDataStatement.setPriority(
                exprInfo.getInfo().toUpperCase(Locale.ROOT)
        );
        return parseOptionalLocalAndInfile();
    }

    private Statement parseOptionalLocalAndInfile() throws AntlrException {
        push();
        setExprTypes(ExprType.LOCAL, ExprType.INFILE);
        return expr();
    }

    @Override
    protected Statement exprLocal(ExprInfo exprInfo) throws AntlrException {
        loadDataStatement.setLocal(true);
        push();
        setExprTypes(ExprType.INFILE);
        return expr();
    }

    @Override
    protected Statement exprInfile(ExprInfo exprInfo) throws AntlrException {
        push();
        loadDataStatement.setInfile(
                parseString("INFILE之后需要文件路径")
        );
        setExprTypes(ExprType.REPLACE, ExprType.IGNORE, ExprType.INTO);
        return expr();
    }

    @Override
    protected Statement exprReplace(ExprInfo exprInfo) throws AntlrException {
        loadDataStatement.setConflictMode("REPLACE");
        push();
        setExprTypes(ExprType.INTO);
        return expr();
    }

    @Override
    protected Statement exprIgnore(ExprInfo exprInfo) throws AntlrException {
        if (!tableParsed) {
            loadDataStatement.setConflictMode("IGNORE");
            push();
            setExprTypes(ExprType.INTO);
            return expr();
        }
        return parseIgnoreLines();
    }

    @Override
    protected Statement exprInto(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.TABLE);
        return expr();
    }

    @Override
    protected Statement exprTable(ExprInfo exprInfo) throws AntlrException {
        push();
        loadDataStatement.setTable(
                parseSymbol("INTO TABLE之后需要表名")
        );
        tableParsed = true;
        setAfterTableTypes();
        return expr();
    }

    @Override
    protected Statement exprPartition(ExprInfo exprInfo)
            throws AntlrException {
        push();
        TablePartitionStatement partition =
                new TablePartitionStatement();
        partition.setTable(loadDataStatement.getTable());
        partition.setPartitions(
                parseBrace("PARTITION之后需要分区列表")
        );
        loadDataStatement.setTable(partition);
        partitionParsed = true;
        setAfterTableTypes();
        return expr();
    }

    @Override
    protected Statement exprCharacter(ExprInfo exprInfo)
            throws AntlrException {
        characterSetPending = true;
        push();
        setExprTypes(ExprType.SET);
        return expr();
    }

    @Override
    protected Statement exprSet(ExprInfo exprInfo) throws AntlrException {
        if (characterSetPending) {
            characterSetPending = false;
            push();
            loadDataStatement.setCharacterSet(
                    parseSymbol("CHARACTER SET之后需要字符集")
            );
            characterSetParsed = true;
            setAfterTableTypes();
            return expr();
        }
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
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprFields(ExprInfo exprInfo) throws AntlrException {
        optionSection = ExprType.FIELDS;
        loadDataStatement.setFieldsSpecified(true);
        push();
        setFieldOptionTypes();
        return expr();
    }

    @Override
    protected Statement exprColumns(ExprInfo exprInfo) throws AntlrException {
        return exprFields(exprInfo);
    }

    @Override
    protected Statement exprLines(ExprInfo exprInfo) throws AntlrException {
        optionSection = ExprType.LINES;
        loadDataStatement.setLinesSpecified(true);
        push();
        setLineOptionTypes();
        return expr();
    }

    @Override
    protected Statement exprTerminated(ExprInfo exprInfo)
            throws AntlrException {
        if (optionSection == ExprType.LINES) {
            requireUnique(
                    loadDataStatement.getLinesTerminatedBy(),
                    current(),
                    "LINES TERMINATED BY重复定义"
            );
            loadDataStatement.setLinesTerminatedBy(
                    parseByString("TERMINATED BY之后需要字符串")
            );
        } else {
            requireUnique(
                    loadDataStatement.getFieldsTerminatedBy(),
                    current(),
                    "FIELDS TERMINATED BY重复定义"
            );
            loadDataStatement.setFieldsTerminatedBy(
                    parseByString("TERMINATED BY之后需要字符串")
            );
        }
        return finishOption();
    }

    @Override
    protected Statement exprOptionally(ExprInfo exprInfo)
            throws AntlrException {
        requireUnique(
                loadDataStatement.getEnclosedBy(),
                current(),
                "ENCLOSED BY重复定义"
        );
        push();
        ExprInfo enclosed = current();
        if (enclosed == null
                || enclosed.getExprType() != ExprType.ENCLOSED) {
            throw syntaxError(enclosed, "OPTIONALLY之后需要ENCLOSED");
        }
        loadDataStatement.setOptionallyEnclosed(true);
        loadDataStatement.setEnclosedBy(
                parseByString("ENCLOSED BY之后需要字符")
        );
        return finishOption();
    }

    @Override
    protected Statement exprEnclosed(ExprInfo exprInfo)
            throws AntlrException {
        requireUnique(
                loadDataStatement.getEnclosedBy(),
                current(),
                "ENCLOSED BY重复定义"
        );
        loadDataStatement.setEnclosedBy(
                parseByString("ENCLOSED BY之后需要字符")
        );
        return finishOption();
    }

    @Override
    protected Statement exprEscaped(ExprInfo exprInfo)
            throws AntlrException {
        requireUnique(
                loadDataStatement.getEscapedBy(),
                current(),
                "ESCAPED BY重复定义"
        );
        loadDataStatement.setEscapedBy(
                parseByString("ESCAPED BY之后需要字符")
        );
        return finishOption();
    }

    @Override
    protected Statement exprStarting(ExprInfo exprInfo)
            throws AntlrException {
        requireUnique(
                loadDataStatement.getLinesStartingBy(),
                current(),
                "LINES STARTING BY重复定义"
        );
        loadDataStatement.setLinesStartingBy(
                parseByString("STARTING BY之后需要字符串")
        );
        return finishOption();
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        loadDataStatement.setColumns(
                parseBrace("LOAD DATA列清单缺少右括号")
        );
        setExprTypes(ExprType.SET, ExprType.NIL);
        return expr();
    }

    private Statement finishOption() throws AntlrException {
        if (optionSection == ExprType.FIELDS) {
            setFieldOptionTypes();
        } else {
            setLineOptionTypes();
        }
        return expr();
    }

    private void setFieldOptionTypes() {
        setExprTypes(
                ExprType.TERMINATED,
                ExprType.OPTIONALLY,
                ExprType.ENCLOSED,
                ExprType.ESCAPED,
                ExprType.LINES,
                ExprType.IGNORE,
                ExprType.LBRACE,
                ExprType.SET,
                ExprType.NIL
        );
    }

    private void setLineOptionTypes() {
        setExprTypes(
                ExprType.STARTING,
                ExprType.TERMINATED,
                ExprType.IGNORE,
                ExprType.LBRACE,
                ExprType.SET,
                ExprType.NIL
        );
    }

    private void setAfterTableTypes() {
        List<ExprType> types = new ArrayList<>();
        if (!partitionParsed) {
            types.add(ExprType.PARTITION);
        }
        if (!characterSetParsed) {
            types.add(ExprType.CHARACTER);
        }
        Collections.addAll(
                types,
                ExprType.FIELDS,
                ExprType.COLUMNS,
                ExprType.LINES,
                ExprType.LBRACE,
                ExprType.SET,
                ExprType.NIL
        );
        if (!ignoreParsed) {
            types.add(ExprType.IGNORE);
        }
        setExprTypes(types.toArray(new ExprType[0]));
    }

    private Statement parseIgnoreLines() throws AntlrException {
        push();
        ExprInfo count = current();
        if (count == null
                || count.getExprType() != ExprType.NUMBER) {
            throw syntaxError(count, "IGNORE之后需要跳过的行数");
        }
        loadDataStatement.setIgnoreLines(
                new SymbolStatement.NumberStatement(count.getInfo())
        );
        push();
        ExprInfo rowUnit = current();
        if (rowUnit == null
                || (rowUnit.getExprType() != ExprType.LINES
                && rowUnit.getExprType() != ExprType.ROWS)) {
            throw syntaxError(rowUnit, "跳过的行数之后需要LINES或ROWS");
        }
        push();
        ignoreParsed = true;
        setAfterTableTypes();
        return expr();
    }

    private Statement parseByString(String message) throws AntlrException {
        push();
        ExprInfo by = current();
        if (by == null || by.getExprType() != ExprType.BY) {
            throw syntaxError(by, "格式选项之后需要BY");
        }
        push();
        return parseString(message);
    }

    private void requireUnique(
            Object value,
            ExprInfo token,
            String message
    ) throws AntlrException {
        if (value != null) {
            throw syntaxError(token, message);
        }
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

    private ExprInfo current() {
        return exprReader.getLastInfo();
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
