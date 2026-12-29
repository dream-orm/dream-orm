package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * DDL 解析器公共基类。
 *
 * <p>只提供 DDL 各语句解析器共享的基础能力：读取 token、匹配括号、解析名称、
 * 表达式片段、规范化源码以及生成定位准确的异常。具体语法分发由
 * {@code CreateTableDdlExpr}、{@code DdlAlterOptionExpr}、{@code PartitioningExpr}
 * 等独立解析器通过 {@code setExprTypes(...)} 完成。</p>
 */
public abstract class DdlSupportExpr extends SqlExpr {
    int lastConsumedEnd;

    protected DdlSupportExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
    }

    protected DdlSupportExpr(DdlSupportExpr source) {
        super(source.exprReader, source.myFunctionFactory);
    }

    /**
     * 解析 AS 后面的查询主体，兼容 CTE 与普通 SELECT。
     */
    Statement parseQueryExpression() throws AntlrException {
        consumeType(ExprType.AS);
        if (isType(ExprType.WITH)) {
            return new WithExpr(exprReader, myFunctionFactory).expr();
        }
        return new QueryExpr(exprReader, myFunctionFactory).expr();
    }

    /**
     * 解析括号包围的名称列表，例如视图列清单或派生列清单。
     */
    List<Statement> parseNameList() throws AntlrException {
        expectSymbol(ExprType.LBRACE, "列清单缺少左括号");
        List<Statement> names = new ArrayList<>();
        while (!isSymbol(ExprType.RBRACE)) {
            names.add(parseName());
            if (isSymbol(ExprType.COMMA)) {
                consume();
                if (isSymbol(ExprType.RBRACE)) {
                    throw syntaxError(
                            "列清单之后不能有尾随逗号",
                            current()
                    );
                }
                continue;
            }
            if (!isSymbol(ExprType.RBRACE)) {
                throw syntaxError(
                        "列清单元素之间需要逗号",
                        current()
                );
            }
        }
        expectSymbol(ExprType.RBRACE, "列清单缺少右括号");
        if (names.isEmpty()) {
            throw syntaxError("列清单不能为空", current());
        }
        return names;
    }

    /**
     * 解析 DDL 对象名，支持点号分隔的 schema.table 形式。
     */
    Statement parseName() throws AntlrException {
        if (current() == null || !isIdentifier(current())) {
            throw syntaxError("此处需要标识符", current());
        }
        Statement first = identifier(consume());
        if (!isSymbol(ExprType.DOT)) {
            return first;
        }
        ListColumnStatement parts = new ListColumnStatement(".");
        parts.add(first);
        while (isSymbol(ExprType.DOT)) {
            consume();
            if (current() == null || !isIdentifier(current())) {
                throw syntaxError(
                        "点号之后需要标识符",
                        current()
                );
            }
            parts.add(identifier(consume()));
        }
        return parts;
    }

    private Statement identifier(ExprInfo token) {
        return new SymbolStatement.SingleMarkStatement(token.getInfo());
    }

    private boolean isIdentifier(ExprInfo info) {
        if (info == null) {
            return false;
        }
        ExprType type = info.getExprType();
        return type != ExprType.ACC
                && type != ExprType.SEMICOLON
                && type != ExprType.COMMA
                && type != ExprType.LBRACE
                && type != ExprType.RBRACE
                && type != ExprType.DOT
                && type != ExprType.ERR
                && type != ExprType.LITERAL
                && type != ExprType.NUMBER
                && type != ExprType.INT
                && type != ExprType.FLOAT
                && type != ExprType.DOUBLE;
    }

    /**
     * 捕获以当前左括号开始的完整括号片段，并返回包含括号的原始文本。
     */
    String captureBalancedParentheses() throws AntlrException {
        int start = current().getStart();
        int depth = 0;
        while (!isEnd()) {
            if (isSymbol(ExprType.LBRACE)) {
                depth++;
            } else if (isSymbol(ExprType.RBRACE)) {
                depth--;
                if (depth == 0) {
                    int end = current().getEnd();
                    consume();
                    return rawFragment(start, end);
                }
            }
            consume();
        }
        throw syntaxError("缺少右括号", current());
    }

    /**
     * 解析列表达式并转换为现有表达式 AST。
     */
    Statement parseColumnExpression(String description)
            throws AntlrException {
        if (current() == null || isEnd()) {
            throw syntaxError(description + "不能为空", current());
        }
        ExprInfo startToken = current();
        int start = startToken.getStart();
        consumeExpressionAtom();
        return parseExpressionFragment(
                rawFragment(start, lastConsumedEnd),
                startToken
        );
    }

    /**
     * 将 DDL 中捕获的表达式片段交给普通 SELECT 表达式解析器处理。
     */
    Statement parseExpressionFragment(
            String fragment,
            ExprInfo startToken
    ) throws AntlrException {
        if (fragment == null || fragment.trim().isEmpty()) {
            throw syntaxError("DDL表达式不能为空", startToken);
        }
        PackageStatement packageStatement;
        try {
            packageStatement = (PackageStatement) new PackageExpr(
                    new ExprReader("SELECT " + fragment),
                    myFunctionFactory
            ).expr();
        } catch (AntlrException exception) {
            throw syntaxError(
                    "无法解析DDL表达式：" + fragment,
                    startToken
            );
        }
        Statement root = packageStatement.getStatement();
        if (!(root instanceof QueryStatement)) {
            throw syntaxError(
                    "无法解析DDL表达式：" + fragment,
                    startToken
            );
        }
        SelectStatement selectStatement =
                ((QueryStatement) root).getSelectStatement();
        Statement[] columns =
                selectStatement.getSelectList().getColumnList();
        if (columns.length != 1) {
            throw syntaxError(
                    "无法解析DDL表达式：" + fragment,
                    startToken
            );
        }
        Statement expression = columns[0];
        expression.setQuickValue(null);
        return expression;
    }

    /**
     * 消费一个表达式原子：普通 token、带符号 token 或整个括号表达式。
     */
    ExprInfo consumeExpressionAtom() throws AntlrException {
        if (current() == null || isEnd()) {
            throw syntaxError("表达式不能为空", current());
        }
        if (isSymbol(ExprType.LBRACE)) {
            captureBalancedParentheses();
            return null;
        }
        if (isSymbol(ExprType.SUB) || isSymbol(ExprType.ADD)) {
            consume();
            if (isEnd()) {
                throw syntaxError("正负号之后需要表达式", current());
            }
            return consume();
        }
        ExprInfo token = consume();
        if (isSymbol(ExprType.LBRACE)) {
            captureBalancedParentheses();
        }
        return token;
    }

    void consumeOptionalEquals() throws AntlrException {
        if (isSymbol(ExprType.EQ)) {
            consume();
        }
    }

    ExprInfo consumeToken(String description) throws AntlrException {
        if (current() == null || isEnd()) {
            throw syntaxError(description + "不能为空", current());
        }
        return consume();
    }

    ExprInfo expectToken(String description) throws AntlrException {
        if (current() == null || isEnd()) {
            throw syntaxError("此处需要" + description, current());
        }
        return consume();
    }

    void expectSymbol(ExprType type, String message) throws AntlrException {
        if (!isSymbol(type)) {
            throw syntaxError(message, current());
        }
        consume();
    }

    boolean isType(ExprType type) {
        return current() != null && current().getExprType() == type;
    }

    boolean consumeType(ExprType type) throws AntlrException {
        if (!isType(type)) {
            return false;
        }
        consume();
        return true;
    }

    void expectType(ExprType type) throws AntlrException {
        if (!isType(type)) {
            throw syntaxError(
                    "此处需要" + type.name(),
                    current()
            );
        }
        consume();
    }

    boolean isSymbol(ExprType type) {
        return current() != null && current().getExprType() == type;
    }

    boolean isEnd() {
        return current() == null
                || current().getExprType() == ExprType.ACC
                || current().getExprType() == ExprType.SEMICOLON;
    }

    boolean isPositiveInteger(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return !"0".equals(value);
    }

    ExprInfo consume() throws AntlrException {
        ExprInfo consumed = current();
        if (consumed != null) {
            lastConsumedEnd = consumed.getEnd();
        }
        push();
        return consumed;
    }

    /**
     * 独立解析字符串时初始化首个 token；作为子解析器复用时保持当前游标不变。
     */
    void ensureCurrentToken() throws AntlrException {
        if (current() == null) {
            push();
        }
    }

    ExprInfo current() {
        return exprReader.getLastInfo();
    }

    String upper(ExprInfo token) {
        return token == null || token.getInfo() == null
                ? ""
                : token.getInfo().toUpperCase(Locale.ROOT);
    }

    String normalizeToken(ExprInfo token) {
        return token == null
                ? ""
                : normalizeFragment(token.getStart(), token.getEnd());
    }

    /**
     * 统一空白并转为大写，同时保留字符串和标识符引号内的原有内容。
     */
    String normalizeFragment(int start, int end) {
        String source = exprReader.getSource();
        if (source == null
                || start < 0
                || end > source.length()
                || start >= end) {
            return "";
        }
        String raw = source.substring(start, end).trim();
        StringBuilder builder = new StringBuilder(raw.length());
        boolean quote = false;
        char quoteChar = 0;
        boolean space = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (quote) {
                builder.append(c);
                if (c == quoteChar) {
                    quote = false;
                }
                continue;
            }
            if (c == '\'' || c == '"' || c == '`') {
                if (space && builder.length() > 0) {
                    builder.append(' ');
                }
                space = false;
                quote = true;
                quoteChar = c;
                builder.append(c);
            } else if (Character.isWhitespace(c)) {
                space = true;
            } else {
                if (space && builder.length() > 0) {
                    builder.append(' ');
                }
                space = false;
                builder.append(Character.toUpperCase(c));
            }
        }
        return builder.toString().trim();
    }

    String rawFragment(int start, int end) {
        String source = exprReader.getSource();
        if (source == null
                || start < 0
                || end > source.length()
                || start >= end) {
            return "";
        }
        return source.substring(start, end).trim();
    }

    AntlrException syntaxError(String message, ExprInfo token) {
        int position = token == null ? -1 : token.getStart();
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
}
