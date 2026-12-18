package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.smt.SelectStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * DDL 语句解析器。
 *
 * <p>解析 MySQL 风格的 CREATE/ALTER/RENAME/DROP/TRUNCATE TABLE、CREATE/DROP INDEX、
 * CREATE TABLE LIKE/AS SELECT/分区、CREATE/ALTER/DROP VIEW 和
 * CREATE/ALTER/DROP DATABASE，并转换为统一的 {@link DdlStatement}。标识符、
 * 列类型、列修饰、约束、默认值、CHECK、生成列、函数索引、列位置、视图查询和
 * CTAS 查询均结构化保存，供各目标方言翻译或拒绝。</p>
 */
public class DdlExpr extends SqlExpr {
    private DdlStatement statement;
    private int lastConsumedEnd;

    public DdlExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(
                ExprType.CREATE,
                ExprType.ALTER,
                ExprType.DROP,
                ExprType.RENAME,
                ExprType.TRUNCATE
        );
    }

    @Override
    protected Statement exprCreate(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(parseCreate());
    }

    @Override
    protected Statement exprAlter(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(parseAlter());
    }

    @Override
    protected Statement exprDrop(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(parseDrop());
    }

    @Override
    protected Statement exprRename(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(parseRename());
    }

    @Override
    protected Statement exprTruncate(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(parseTruncate());
    }

    private Statement finishStatement(DdlStatement ddlStatement)
            throws AntlrException {
        if (!isEnd()) {
            throw syntaxError("DDL语句末尾存在无法识别的内容", current());
        }
        statement = ddlStatement;
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return statement;
    }

    private DdlStatement parseCreate() throws AntlrException {
        push();
        boolean replace = consumeType(ExprType.OR);
        if (replace) {
            expectType(ExprType.REPLACE);
        }
        boolean temporary = consumeWord("TEMPORARY");
        boolean unique = false;
        String indexType = null;
        if (consumeWord("UNIQUE")) {
            unique = true;
        } else if (consumeWord("FULLTEXT")) {
            indexType = "FULLTEXT";
        } else if (consumeWord("SPATIAL")) {
            indexType = "SPATIAL";
        }
        if (isWord("INDEX")) {
            if (temporary || replace) {
                throw syntaxError("CREATE INDEX不支持TEMPORARY或OR REPLACE", current());
            }
            DdlStatement statement = new DdlStatement(DdlStatement.Kind.CREATE_INDEX);
            statement.setUnique(unique);
            statement.setIndexType(indexType);
            parseCreateIndex(statement);
            return statement;
        }
        if (unique || indexType != null) {
            throw syntaxError((unique ? "UNIQUE" : indexType) + "之后需要INDEX", current());
        }
        if (isType(ExprType.TABLE)) {
            if (replace) {
                throw syntaxError("CREATE TABLE不支持OR REPLACE", current());
            }
            DdlStatement statement = new DdlStatement(DdlStatement.Kind.CREATE_TABLE);
            statement.setTemporary(temporary);
            parseCreateTable(statement);
            return statement;
        }
        if (temporary) {
            throw syntaxError("TEMPORARY之后需要TABLE", current());
        }
        if (isWord("VIEW")) {
            DdlStatement statement = new DdlStatement(DdlStatement.Kind.CREATE_VIEW);
            statement.setReplace(replace);
            parseViewBody(statement, true);
            return statement;
        }
        if (replace) {
            throw syntaxError("OR REPLACE之后仅支持VIEW", current());
        }
        if (isWord("DATABASE") || isWord("SCHEMA")) {
            DdlStatement statement = new DdlStatement(DdlStatement.Kind.CREATE_DATABASE);
            consume();
            if (consumeWord("IF")) {
                expectType(ExprType.NOT);
                expectType(ExprType.EXISTS);
                statement.setIfNotExists(true);
            }
            statement.setName(parseName());
            parseOptions(statement);
            validateDatabaseOptions(statement);
            return statement;
        }
        throw syntaxError(
                "CREATE之后需要TABLE、INDEX、VIEW、DATABASE或SCHEMA",
                current()
        );
    }

    private void parseViewBody(
            DdlStatement statement,
            boolean create
    ) throws AntlrException {
        if (create) {
            expectWord("VIEW");
        }
        statement.setName(parseName());
        if (isSymbol(ExprType.LBRACE)) {
            statement.setViewColumns(parseNameList());
        }
        expectType(ExprType.AS);
        statement.setQuery(parseCreateTableQuery());
        if (consumeType(ExprType.WITH)) {
            String checkOption = "CASCADED";
            if (consumeWord("CASCADED")) {
                checkOption = "CASCADED";
            } else if (consumeWord("LOCAL")) {
                checkOption = "LOCAL";
            }
            expectWord("CHECK");
            expectWord("OPTION");
            statement.setCheckOption(checkOption);
        }
    }

    private List<Statement> parseNameList() throws AntlrException {
        expectSymbol(ExprType.LBRACE, "列清单缺少左括号");
        List<Statement> names = new ArrayList<>();
        while (!isSymbol(ExprType.RBRACE)) {
            names.add(parseName());
            if (isSymbol(ExprType.COMMA)) {
                consume();
                if (isSymbol(ExprType.RBRACE)) {
                    throw syntaxError("列清单之后不能有尾随逗号", current());
                }
                continue;
            }
            if (!isSymbol(ExprType.RBRACE)) {
                throw syntaxError("列清单元素之间需要逗号", current());
            }
        }
        expectSymbol(ExprType.RBRACE, "列清单缺少右括号");
        if (names.isEmpty()) {
            throw syntaxError("列清单不能为空", current());
        }
        return names;
    }

    private void parseCreateIndex(DdlStatement statement) throws AntlrException {
        expectWord("INDEX");
        if (consumeWord("IF")) {
            expectType(ExprType.NOT);
            expectType(ExprType.EXISTS);
            statement.setIfNotExists(true);
        }
        statement.setName(parseName());
        if (consumeType(ExprType.USING)) {
            addIndexUsing(statement.getTableOptions());
        }
        expectType(ExprType.ON);
        statement.setTargetTable(parseName());
        statement.setIndexColumns(parseIndexColumns());
        parseIndexOptions(statement.getTableOptions(), false);
    }

    private void addIndexUsing(List<DdlStatement.TableOption> options)
            throws AntlrException {
        for (DdlStatement.TableOption option : options) {
            if ("USING".equals(option.getName())) {
                throw syntaxError("索引不能重复声明USING", current());
            }
        }
        String algorithm = upper(consumeWordToken("索引算法"));
        if (!"BTREE".equals(algorithm) && !"HASH".equals(algorithm)) {
            throw syntaxError("USING之后仅支持BTREE或HASH", current());
        }
        options.add(
                new DdlStatement.TableOption(
                        "USING",
                        algorithm
                )
        );
    }

    private void parseCreateTable(DdlStatement statement) throws AntlrException {
        expectType(ExprType.TABLE);
        if (consumeWord("IF")) {
            expectType(ExprType.NOT);
            expectType(ExprType.EXISTS);
            statement.setIfNotExists(true);
        }
        statement.setName(parseName());
        if (consumeType(ExprType.LIKE)) {
            statement.setSourceTable(parseName());
            return;
        }
        if (isCreateTableQueryStart()) {
            statement.setQuery(parseCreateTableQuery());
            return;
        }
        boolean hasColumnList = isSymbol(ExprType.LBRACE);
        if (hasColumnList) {
            consume();
            if (consumeType(ExprType.LIKE)) {
                statement.setSourceTable(parseName());
                expectSymbol(ExprType.RBRACE, "CREATE TABLE LIKE缺少右括号");
                return;
            }
            while (!isSymbol(ExprType.RBRACE)) {
                if (isEnd()) {
                    throw syntaxError("CREATE TABLE缺少右括号", current());
                }
                if (isTableConstraintStart()) {
                    statement.getConstraints().add(parseTableConstraint());
                } else {
                    statement.getColumns().add(parseColumnDefinition(false));
                }
                if (isSymbol(ExprType.COMMA)) {
                    consume();
                    if (isSymbol(ExprType.RBRACE)) {
                        throw syntaxError("列定义或约束之后不能有尾随逗号", current());
                    }
                    continue;
                }
                if (!isSymbol(ExprType.RBRACE)) {
                    throw syntaxError("列定义或约束之后需要逗号或右括号", current());
                }
            }
            expectSymbol(ExprType.RBRACE, "CREATE TABLE列定义缺少右括号");
        }
        parseOptions(statement);
        if (isType(ExprType.PARTITION)) {
            parsePartitioning(statement);
        }
        if (isCreateTableQueryStart()) {
            if (hasColumnList) {
                throw syntaxError(
                        "暂不支持在建表列定义后再追加AS SELECT",
                        current()
                );
            }
            statement.setQuery(parseCreateTableQuery());
        } else if (!hasColumnList) {
            throw syntaxError("CREATE TABLE之后需要列定义、LIKE或AS SELECT", current());
        } else if (statement.getColumns().isEmpty()) {
            throw syntaxError("CREATE TABLE至少需要一个列定义", current());
        }
    }

    private void parseOptions(DdlStatement statement) throws AntlrException {
        while (!isEnd()
                && !isSymbol(ExprType.SEMICOLON)
                && !isCreateTableQueryStart()
                && !isType(ExprType.PARTITION)) {
            String optionName;
            if (consumeType(ExprType.DEFAULT)) {
                if (consumeType(ExprType.CHARACTER)) {
                    expectType(ExprType.SET);
                    optionName = "CHARACTER_SET";
                } else if (consumeWord("CHARSET")) {
                    optionName = "CHARSET";
                } else if (consumeType(ExprType.COLLATE)) {
                    optionName = "COLLATE";
                } else {
                    throw syntaxError("DEFAULT之后需要CHARSET、CHARACTER SET或COLLATE", current());
                }
            } else {
                ExprInfo option = expectWordToken("表选项");
                String word = upper(option);
                if ("CHARACTER".equals(word)) {
                    expectType(ExprType.SET);
                    optionName = "CHARACTER_SET";
                } else {
                    optionName = word;
                }
            }
            if (!isAllowedTableOption(optionName)) {
                throw syntaxError("不支持的DDL表选项：" + optionName, current());
            }
            if (isSymbol(ExprType.EQ)) {
                consume();
            }
            int valueStart = current().getStart();
            consumeExpressionAtom();
            statement.getTableOptions().add(
                    new DdlStatement.TableOption(
                            optionName,
                            rawFragment(valueStart, lastConsumedEnd)
                    )
            );
            if (current() != null && current().getExprType() == ExprType.COMMA) {
                consume();
                if (isEnd()) {
                    throw syntaxError("DDL表选项之后不能有尾随逗号", current());
                }
            }
        }
    }

    private boolean isCreateTableQueryStart() {
        return isType(ExprType.SELECT)
                || isType(ExprType.WITH)
                || isType(ExprType.AS);
    }

    private Statement parseCreateTableQuery() throws AntlrException {
        consumeType(ExprType.AS);
        Statement query;
        if (isType(ExprType.WITH)) {
            query = new WithExpr(exprReader, myFunctionFactory).expr();
        } else {
            query = new QueryExpr(exprReader, myFunctionFactory).expr();
        }
        return query;
    }

    private void parsePartitioning(DdlStatement statement)
            throws AntlrException {
        expectType(ExprType.PARTITION);
        expectType(ExprType.BY);
        String type;
        if (consumeType(ExprType.RANGE)) {
            type = consumeWord("COLUMNS") ? "RANGE COLUMNS" : "RANGE";
        } else if (consumeWord("LIST")) {
            type = consumeWord("COLUMNS") ? "LIST COLUMNS" : "LIST";
        } else if (consumeWord("HASH")) {
            type = "HASH";
        } else if (consumeWord("KEY")) {
            type = "KEY";
        } else if (consumeWord("LINEAR")) {
            if (consumeWord("HASH")) {
                type = "LINEAR HASH";
            } else if (consumeWord("KEY")) {
                type = "LINEAR KEY";
            } else {
                throw syntaxError("LINEAR之后需要HASH或KEY", current());
            }
        } else {
            throw syntaxError(
                    "PARTITION BY之后需要RANGE、LIST、HASH或KEY",
                    current()
            );
        }
        if (!isSymbol(ExprType.LBRACE)) {
            throw syntaxError("PARTITION BY " + type + "之后需要括号表达式", current());
        }
        ExprInfo expressionStart = current();
        String expressionFragment = captureBalancedParentheses();
        String expressionText = expressionFragment.substring(
                1,
                expressionFragment.length() - 1
        ).trim();
        Statement expression = null;
        if (!expressionText.isEmpty()) {
            expression = parseExpressionFragment(
                    expressionFragment,
                    expressionStart
            );
        } else if (type.endsWith("KEY")) {
            // KEY/LINEAR KEY 省略列清单时由 MySQL 使用表主键。
        } else {
            throw syntaxError(type + "分区表达式不能为空", expressionStart);
        }
        String partitions = null;
        if (consumeWord("PARTITIONS")) {
            ExprInfo count = consumeWordToken("分区数量");
            partitions = normalizeToken(count);
            if (!isPositiveInteger(partitions)) {
                throw syntaxError("PARTITIONS之后需要正整数", count);
            }
        }
        DdlStatement.Partitioning partitioning =
                new DdlStatement.Partitioning(
                        type,
                        expression,
                        partitions
                );
        boolean needsDefinitions =
                "RANGE".equals(type)
                        || "RANGE COLUMNS".equals(type)
                        || "LIST".equals(type)
                        || "LIST COLUMNS".equals(type);
        if (needsDefinitions) {
            if (!isSymbol(ExprType.LBRACE)) {
                throw syntaxError(type + "分区需要PARTITION定义", current());
            }
            consume();
            List<DdlStatement.PartitionDefinition> definitions =
                    new ArrayList<>();
            while (!isSymbol(ExprType.RBRACE)) {
                expectType(ExprType.PARTITION);
                Statement name = parseName();
                expectType(ExprType.VALUES);
                String clauseType;
                if (consumeWord("LESS")) {
                    expectWord("THAN");
                    clauseType = "LESS_THAN";
                } else if (consumeType(ExprType.IN)) {
                    clauseType = "IN";
                } else {
                    throw syntaxError("VALUES之后需要LESS THAN或IN", current());
                }
                if (("LIST".equals(type)
                        || "LIST COLUMNS".equals(type))
                        && !"IN".equals(clauseType)) {
                    throw syntaxError("LIST分区仅支持VALUES IN", current());
                }
                if (("RANGE".equals(type)
                        || "RANGE COLUMNS".equals(type))
                        && !"LESS_THAN".equals(clauseType)) {
                    throw syntaxError("RANGE分区仅支持VALUES LESS THAN", current());
                }
                DdlStatement.PartitionDefinition definition =
                        new DdlStatement.PartitionDefinition(
                                name,
                                clauseType
                        );
                if (consumeWord("MAXVALUE")) {
                    definition.setMaxValue(true);
                } else {
                    if (!isSymbol(ExprType.LBRACE)) {
                        throw syntaxError("PARTITION VALUES需要括号", current());
                    }
                    definition.setValues(parseExpressionList());
                }
                definitions.add(definition);
                if (isSymbol(ExprType.COMMA)) {
                    consume();
                    if (isSymbol(ExprType.RBRACE)) {
                        throw syntaxError("PARTITION定义之后不能有尾随逗号", current());
                    }
                    continue;
                }
                if (!isSymbol(ExprType.RBRACE)) {
                    throw syntaxError("PARTITION定义之间需要逗号", current());
                }
            }
            expectSymbol(ExprType.RBRACE, "PARTITION定义缺少右括号");
            if (definitions.isEmpty()) {
                throw syntaxError("PARTITION BY之后至少需要一个分区", current());
            }
            partitioning.setDefinitions(definitions);
        }
        statement.setPartitioning(partitioning);
    }

    private List<Statement> parseExpressionList() throws AntlrException {
        expectSymbol(ExprType.LBRACE, "表达式列表缺少左括号");
        List<Statement> expressions = new ArrayList<>();
        while (!isSymbol(ExprType.RBRACE)) {
            if (isEnd()) {
                throw syntaxError("表达式列表缺少右括号", current());
            }
            ExprInfo startToken = current();
            int start = startToken.getStart();
            int depth = 0;
            while (!isEnd()) {
                if (isSymbol(ExprType.LBRACE)) {
                    depth++;
                    consume();
                } else if (isSymbol(ExprType.RBRACE)) {
                    if (depth == 0) {
                        break;
                    }
                    depth--;
                    consume();
                } else if (depth == 0 && isSymbol(ExprType.COMMA)) {
                    break;
                } else {
                    consume();
                }
            }
            String fragment = rawFragment(start, lastConsumedEnd);
            expressions.add(
                    parseExpressionFragment(fragment, startToken)
            );
            if (isSymbol(ExprType.COMMA)) {
                consume();
                if (isSymbol(ExprType.RBRACE)) {
                    throw syntaxError("表达式列表不能有尾随逗号", current());
                }
                continue;
            }
            if (!isSymbol(ExprType.RBRACE)) {
                throw syntaxError("表达式列表元素之间需要逗号", current());
            }
        }
        expectSymbol(ExprType.RBRACE, "表达式列表缺少右括号");
        if (expressions.isEmpty()) {
            throw syntaxError("表达式列表不能为空", current());
        }
        return expressions;
    }

    private boolean isPositiveInteger(String value) {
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

    private void parseIndexOptions(
            List<DdlStatement.TableOption> options,
            boolean inlineConstraint
    ) throws AntlrException {
        while (!isEnd()
                && !isSymbol(ExprType.SEMICOLON)
                && (!inlineConstraint
                || (!isSymbol(ExprType.COMMA)
                && !isSymbol(ExprType.RBRACE)))) {
            if (consumeType(ExprType.USING)) {
                addIndexUsing(options);
                continue;
            }
            if (consumeWord("KEY_BLOCK_SIZE")) {
                consumeOptionalEquals();
                options.add(parseWordIndexOption("KEY_BLOCK_SIZE"));
                continue;
            }
            if (consumeType(ExprType.WITH)) {
                expectWord("PARSER");
                options.add(parseWordIndexOption("WITH PARSER"));
                continue;
            }
            if (consumeWord("COMMENT")) {
                ExprInfo literal = consume();
                options.add(
                        new DdlStatement.TableOption(
                                "COMMENT",
                                normalizeFragment(
                                        literal.getStart(),
                                        literal.getEnd()
                                )
                        )
                );
                continue;
            }
            if (consumeWord("VISIBLE")) {
                options.add(new DdlStatement.TableOption("VISIBLE", "TRUE"));
                continue;
            }
            if (consumeWord("INVISIBLE")) {
                options.add(new DdlStatement.TableOption("INVISIBLE", "TRUE"));
                continue;
            }
            if (consumeWord("ENGINE_ATTRIBUTE")) {
                consumeOptionalEquals();
                options.add(parseWordIndexOption("ENGINE_ATTRIBUTE"));
                continue;
            }
            if (consumeWord("SECONDARY_ENGINE_ATTRIBUTE")) {
                consumeOptionalEquals();
                options.add(
                        parseWordIndexOption("SECONDARY_ENGINE_ATTRIBUTE")
                );
                continue;
            }
            throw syntaxError("不支持的索引选项：" + current().getInfo(), current());
        }
    }

    private void consumeOptionalEquals() throws AntlrException {
        if (isSymbol(ExprType.EQ)) {
            consume();
        }
    }

    private DdlStatement.TableOption parseWordIndexOption(String optionName)
            throws AntlrException {
        if (current() == null || isEnd()) {
            throw syntaxError(optionName + "之后需要值", current());
        }
        int start = current().getStart();
        consumeExpressionAtom();
        return new DdlStatement.TableOption(
                optionName,
                rawFragment(start, lastConsumedEnd)
        );
    }

    private boolean isAllowedTableOption(String option) {
        return "ENGINE".equals(option)
                || "CHARSET".equals(option)
                || "CHARACTER_SET".equals(option)
                || "COLLATE".equals(option)
                || "COMMENT".equals(option)
                || "AUTO_INCREMENT".equals(option)
                || "ROW_FORMAT".equals(option)
                || "ENCRYPTION".equals(option)
                || "USING".equals(option);
    }

    private DdlStatement parseAlter() throws AntlrException {
        expectType(ExprType.ALTER);
        if (isWord("VIEW")) {
            consume();
            DdlStatement statement =
                    new DdlStatement(DdlStatement.Kind.ALTER_VIEW);
            parseViewBody(statement, false);
            return statement;
        }
        if (isWord("DATABASE") || isWord("SCHEMA")) {
            consume();
            DdlStatement statement =
                    new DdlStatement(DdlStatement.Kind.ALTER_DATABASE);
            if (!isAlterDatabaseOptionStart()) {
                statement.setName(parseName());
            }
            parseOptions(statement);
            validateDatabaseOptions(statement);
            if (statement.getTableOptions().isEmpty()) {
                throw syntaxError("ALTER DATABASE之后需要数据库选项", current());
            }
            return statement;
        }
        if (!isType(ExprType.TABLE)) {
            throw syntaxError("ALTER之后需要TABLE、VIEW或DATABASE", current());
        }
        consume();
        DdlStatement statement = new DdlStatement(DdlStatement.Kind.ALTER_TABLE);
        statement.setName(parseName());
        while (!isEnd() && !isSymbol(ExprType.SEMICOLON)) {
            if (isAlterExecutionOption()) {
                parseAlterExecutionOption(statement);
                if (isSymbol(ExprType.COMMA)) {
                    consume();
                    if (isEnd()) {
                        throw syntaxError(
                                "ALTER TABLE选项之后不能有尾随逗号",
                                current()
                        );
                    }
                }
                continue;
            }
            statement.getAlterActions().add(parseAlterAction());
            if (isSymbol(ExprType.COMMA)) {
                consume();
                if (isEnd()) {
                    throw syntaxError("ALTER TABLE动作之后不能有尾随逗号", current());
                }
                continue;
            }
            break;
        }
        if (statement.getAlterActions().isEmpty()
                && statement.getTableOptions().isEmpty()) {
            throw syntaxError("ALTER TABLE之后需要操作或执行选项", current());
        }
        return statement;
    }

    private boolean isAlterExecutionOption() {
        return isWord("ALGORITHM") || isType(ExprType.LOCK);
    }

    private boolean isAlterDatabaseOptionStart() {
        return isType(ExprType.DEFAULT)
                || isType(ExprType.CHARACTER)
                || isWord("CHARSET")
                || isType(ExprType.COLLATE)
                || isWord("ENCRYPTION");
    }

    private void validateDatabaseOptions(DdlStatement statement)
            throws AntlrException {
        for (DdlStatement.TableOption option
                : statement.getTableOptions()) {
            String name = option.getName();
            if (!"CHARSET".equals(name)
                    && !"CHARACTER_SET".equals(name)
                    && !"COLLATE".equals(name)
                    && !"ENCRYPTION".equals(name)) {
                throw syntaxError(
                        "不支持的数据库选项：" + option.getName(),
                        current()
                );
            }
        }
    }

    private void parseAlterExecutionOption(DdlStatement statement)
            throws AntlrException {
        String optionName = upper(consume());
        if (isSymbol(ExprType.EQ)) {
            consume();
        }
        ExprInfo value = consumeWordToken(optionName + "值");
        String normalized = upper(value);
        if ("ALGORITHM".equals(optionName)
                && !"DEFAULT".equals(normalized)
                && !"COPY".equals(normalized)
                && !"INPLACE".equals(normalized)
                && !"INSTANT".equals(normalized)) {
            throw syntaxError("ALGORITHM仅支持DEFAULT、COPY、INPLACE或INSTANT", value);
        }
        if ("LOCK".equals(optionName)
                && !"DEFAULT".equals(normalized)
                && !"NONE".equals(normalized)
                && !"SHARED".equals(normalized)
                && !"EXCLUSIVE".equals(normalized)) {
            throw syntaxError("LOCK仅支持DEFAULT、NONE、SHARED或EXCLUSIVE", value);
        }
        statement.getTableOptions().add(
                new DdlStatement.TableOption(optionName, normalized)
        );
    }

    private DdlStatement.AlterAction parseAlterAction() throws AntlrException {
        if (isType(ExprType.ALTER)) {
            consume();
            consumeWord("COLUMN");
            Statement columnName = parseName();
            if (consumeType(ExprType.SET)) {
                expectType(ExprType.DEFAULT);
                DdlStatement.AlterAction action =
                        new DdlStatement.AlterAction(
                                DdlStatement.AlterAction.Type.ALTER_SET_DEFAULT
                        );
                action.setName(columnName);
                action.setDefaultValue(parseColumnExpression("DEFAULT值"));
                return action;
            }
            if (consumeType(ExprType.DROP)) {
                expectType(ExprType.DEFAULT);
                DdlStatement.AlterAction action =
                        new DdlStatement.AlterAction(
                                DdlStatement.AlterAction.Type.ALTER_DROP_DEFAULT
                        );
                action.setName(columnName);
                return action;
            }
            throw syntaxError("ALTER COLUMN之后需要SET DEFAULT或DROP DEFAULT", current());
        }
        if (isType(ExprType.ADD)) {
            consume();
            consumeWord("COLUMN");
            if (isTableConstraintStart()) {
                DdlStatement.AlterAction action =
                        new DdlStatement.AlterAction(DdlStatement.AlterAction.Type.ADD_CONSTRAINT);
                action.setConstraint(parseTableConstraint());
                return action;
            }
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(DdlStatement.AlterAction.Type.ADD_COLUMN);
            action.setColumn(parseColumnDefinition(true));
            action.setPosition(parseColumnPosition());
            return action;
        }
        if (isType(ExprType.DROP)) {
            consume();
            if (consumeWord("PRIMARY")) {
                expectWord("KEY");
                return new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.DROP_PRIMARY_KEY
                );
            }
            if (consumeWord("FOREIGN")) {
                expectWord("KEY");
                DdlStatement.AlterAction action =
                        new DdlStatement.AlterAction(
                                DdlStatement.AlterAction.Type.DROP_FOREIGN_KEY
                        );
                action.setName(parseName());
                return action;
            }
            if (consumeWord("CONSTRAINT")) {
                DdlStatement.AlterAction action =
                        new DdlStatement.AlterAction(
                                DdlStatement.AlterAction.Type.DROP_CONSTRAINT
                        );
                action.setName(parseName());
                return action;
            }
            if (consumeWord("INDEX") || consumeWord("KEY")) {
                DdlStatement.AlterAction action =
                        new DdlStatement.AlterAction(
                                DdlStatement.AlterAction.Type.DROP_INDEX
                        );
                action.setName(parseName());
                return action;
            }
            consumeWord("COLUMN");
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.DROP_COLUMN
                    );
            action.setName(parseName());
            return action;
        }
        if (isWord("MODIFY")) {
            consume();
            consumeWord("COLUMN");
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.MODIFY_COLUMN
                    );
            action.setColumn(parseColumnDefinition(true));
            action.setPosition(parseColumnPosition());
            return action;
        }
        if (isWord("CHANGE")) {
            consume();
            consumeWord("COLUMN");
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.CHANGE_COLUMN
                    );
            action.setName(parseName());
            action.setColumn(parseColumnDefinition(true));
            action.setPosition(parseColumnPosition());
            return action;
        }
        if (isType(ExprType.RENAME)) {
            consume();
            if (consumeWord("INDEX")) {
                DdlStatement.AlterAction action =
                        new DdlStatement.AlterAction(
                                DdlStatement.AlterAction.Type.RENAME_INDEX
                        );
                action.setName(parseName());
                expectWord("TO");
                action.setNewName(parseName());
                return action;
            }
            if (consumeWord("COLUMN")) {
                DdlStatement.AlterAction action =
                        new DdlStatement.AlterAction(
                                DdlStatement.AlterAction.Type.RENAME_COLUMN
                        );
                action.setName(parseName());
                expectWord("TO");
                action.setNewName(parseName());
                return action;
            }
            consumeWord("TO");
            consumeType(ExprType.AS);
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.RENAME_TABLE
                    );
            action.setNewName(parseName());
            return action;
        }
        throw syntaxError("不支持的ALTER TABLE操作", current());
    }

    private DdlStatement.ColumnPosition parseColumnPosition()
            throws AntlrException {
        if (consumeWord("FIRST")) {
            return DdlStatement.ColumnPosition.first();
        }
        if (consumeWord("AFTER")) {
            return DdlStatement.ColumnPosition.after(parseName());
        }
        return null;
    }

    private DdlStatement parseDrop() throws AntlrException {
        expectType(ExprType.DROP);
        boolean temporary = consumeWord("TEMPORARY");
        if (isType(ExprType.TABLE)) {
            consume();
            DdlStatement statement = new DdlStatement(DdlStatement.Kind.DROP_TABLE);
            statement.setTemporary(temporary);
            parseIfExists(statement);
            List<Statement> names = new ArrayList<>();
            names.add(parseName());
            while (isSymbol(ExprType.COMMA)) {
                consume();
                names.add(parseName());
            }
            statement.setNames(names);
            if (consumeWord("CASCADE")) {
                statement.setBehavior("CASCADE");
            } else if (consumeWord("RESTRICT")) {
                statement.setBehavior("RESTRICT");
            }
            return statement;
        }
        if (temporary) {
            throw syntaxError("TEMPORARY之后需要TABLE", current());
        }
        if (isWord("VIEW")) {
            consume();
            DdlStatement statement =
                    new DdlStatement(DdlStatement.Kind.DROP_VIEW);
            parseIfExists(statement);
            List<Statement> names = new ArrayList<>();
            names.add(parseName());
            while (isSymbol(ExprType.COMMA)) {
                consume();
                if (isEnd()) {
                    throw syntaxError("DROP VIEW之后不能有尾随逗号", current());
                }
                names.add(parseName());
            }
            statement.setNames(names);
            if (consumeWord("CASCADE")) {
                statement.setBehavior("CASCADE");
            } else if (consumeWord("RESTRICT")) {
                statement.setBehavior("RESTRICT");
            }
            return statement;
        }
        if (isWord("DATABASE") || isWord("SCHEMA")) {
            consume();
            DdlStatement statement = new DdlStatement(DdlStatement.Kind.DROP_DATABASE);
            parseIfExists(statement);
            statement.setName(parseName());
            return statement;
        }
        if (isWord("INDEX")) {
            consume();
            DdlStatement statement = new DdlStatement(DdlStatement.Kind.DROP_INDEX);
            parseIfExists(statement);
            statement.setName(parseName());
            expectType(ExprType.ON);
            statement.setTargetTable(parseName());
            return statement;
        }
        throw syntaxError("DROP之后需要TABLE、INDEX或DATABASE", current());
    }

    private void parseIfExists(DdlStatement statement) throws AntlrException {
        if (consumeWord("IF")) {
            expectType(ExprType.EXISTS);
            statement.setIfExists(true);
        }
    }

    private DdlStatement parseTruncate() throws AntlrException {
        expectType(ExprType.TRUNCATE);
        consumeType(ExprType.TABLE);
        DdlStatement statement = new DdlStatement(DdlStatement.Kind.TRUNCATE_TABLE);
        statement.setName(parseName());
        return statement;
    }

    private DdlStatement parseRename() throws AntlrException {
        expectType(ExprType.RENAME);
        if (!consumeType(ExprType.TABLE)) {
            throw syntaxError("RENAME之后仅支持TABLE", current());
        }
        DdlStatement statement = new DdlStatement(DdlStatement.Kind.RENAME_TABLE);
        List<DdlStatement.RenameTable> renameTables = new ArrayList<>();
        while (true) {
            Statement oldName = parseName();
            expectWord("TO");
            Statement newName = parseName();
            renameTables.add(
                    new DdlStatement.RenameTable(oldName, newName)
            );
            if (!isSymbol(ExprType.COMMA)) {
                break;
            }
            consume();
            if (isEnd()) {
                throw syntaxError("RENAME TABLE表名对之后不能有尾随逗号", current());
            }
        }
        statement.setRenameTables(renameTables);
        return statement;
    }

    private DdlStatement.ColumnDefinition parseColumnDefinition(
            boolean allowPosition
    ) throws AntlrException {
        Statement columnName = parseName();
        if (isEnd() || isSymbol(ExprType.COMMA) || isSymbol(ExprType.RBRACE)) {
            throw syntaxError("列定义缺少数据类型", current());
        }
        int typeStart = current().getStart();
        ExprInfo typeToken = consume();
        if (isTypeContinuation()) {
            while (isTypeContinuation()) {
                consume();
            }
        }
        if (isSymbol(ExprType.LBRACE)) {
            captureBalancedParentheses();
        }
        while (isTypeContinuation()) {
            consume();
            if (isSymbol(ExprType.LBRACE)) {
                captureBalancedParentheses();
            }
        }
        DdlStatement.TypeDefinition typeDefinition =
                DdlStatement.TypeDefinition.parse(
                        normalizeFragment(typeStart, lastConsumedEnd)
                );
        DdlStatement.ColumnDefinition definition =
                new DdlStatement.ColumnDefinition(columnName, typeDefinition);
        while (!isEnd()
                && !isSymbol(ExprType.COMMA)
                && !isSymbol(ExprType.RBRACE)) {
            if (allowPosition && (isWord("FIRST") || isWord("AFTER"))) {
                break;
            }
            parseColumnModifier(definition);
        }
        return definition;
    }

    private boolean isTypeContinuation() {
        return isWord("PRECISION")
                || isWord("VARYING")
                || isType(ExprType.WITH)
                || isWord("WITHOUT")
                || isType(ExprType.TIME)
                || isWord("ZONE");
    }

    private void parseColumnModifier(DdlStatement.ColumnDefinition definition)
            throws AntlrException {
        if (consumeType(ExprType.NOT)) {
            expectType(ExprType.NULL);
            definition.addModifier(columnModifier(
                    DdlStatement.ColumnModifier.Type.NOT_NULL
            ));
            return;
        }
        if (consumeType(ExprType.NULL)) {
            definition.addModifier(columnModifier(
                    DdlStatement.ColumnModifier.Type.NULL
            ));
            return;
        }
        if (consumeType(ExprType.DEFAULT)) {
            DdlStatement.ColumnModifier modifier = columnModifier(
                    DdlStatement.ColumnModifier.Type.DEFAULT
            );
            modifier.setExpression(parseColumnExpression("DEFAULT值"));
            definition.addModifier(modifier);
            return;
        }
        if (consumeWord("AUTO_INCREMENT")) {
            definition.addModifier(columnModifier(
                    DdlStatement.ColumnModifier.Type.AUTO_INCREMENT
            ));
            return;
        }
        if (consumeWord("PRIMARY")) {
            expectWord("KEY");
            definition.addModifier(columnModifier(
                    DdlStatement.ColumnModifier.Type.PRIMARY_KEY
            ));
            return;
        }
        if (consumeWord("KEY")) {
            definition.addModifier(columnModifier(
                    DdlStatement.ColumnModifier.Type.PRIMARY_KEY
            ));
            return;
        }
        if (consumeWord("UNIQUE")) {
            consumeWord("KEY");
            definition.addModifier(columnModifier(
                    DdlStatement.ColumnModifier.Type.UNIQUE
            ));
            return;
        }
        if (consumeWord("COMMENT")) {
            ExprInfo literal = consume();
            DdlStatement.ColumnModifier modifier = columnModifier(
                    DdlStatement.ColumnModifier.Type.COMMENT
            );
            modifier.setValue(
                    normalizeFragment(literal.getStart(), literal.getEnd())
            );
            definition.addModifier(modifier);
            return;
        }
        if (consumeType(ExprType.COLLATE)) {
            ExprInfo value = consumeWordToken("COLLATE值");
            DdlStatement.ColumnModifier modifier = columnModifier(
                    DdlStatement.ColumnModifier.Type.COLLATE
            );
            modifier.setValue(upper(value));
            definition.addModifier(modifier);
            return;
        }
        if (consumeType(ExprType.CHARACTER)) {
            expectType(ExprType.SET);
            ExprInfo value = consumeWordToken("字符集");
            DdlStatement.ColumnModifier modifier = columnModifier(
                    DdlStatement.ColumnModifier.Type.CHARACTER_SET
            );
            modifier.setValue(upper(value));
            definition.addModifier(modifier);
            return;
        }
        if (consumeType(ExprType.ON)) {
            expectType(ExprType.UPDATE);
            DdlStatement.ColumnModifier modifier = columnModifier(
                    DdlStatement.ColumnModifier.Type.ON_UPDATE
            );
            modifier.setExpression(parseColumnExpression("ON UPDATE值"));
            definition.addModifier(modifier);
            return;
        }
        if (consumeWord("CHECK")) {
            DdlStatement.ColumnModifier modifier = columnModifier(
                    DdlStatement.ColumnModifier.Type.CHECK
            );
            modifier.setExpression(parseColumnExpression("CHECK表达式"));
            modifier.setCheckEnforced(parseCheckEnforced());
            definition.addModifier(modifier);
            return;
        }
        if (isWord("REFERENCES")) {
            consume();
            DdlStatement.ColumnModifier modifier = columnModifier(
                    DdlStatement.ColumnModifier.Type.REFERENCES
            );
            modifier.setReference(parseColumnReference());
            definition.addModifier(modifier);
            return;
        }
        if (isType(ExprType.UNSIGNED)) {
            consume();
            definition.addModifier(columnModifier(
                    DdlStatement.ColumnModifier.Type.UNSIGNED
            ));
            return;
        }
        if (isWord("ZEROFILL")) {
            consume();
            definition.addModifier(columnModifier(
                    DdlStatement.ColumnModifier.Type.ZEROFILL
            ));
            return;
        }
        if (consumeType(ExprType.BINARY)) {
            definition.addModifier(columnModifier(
                    DdlStatement.ColumnModifier.Type.BINARY
            ));
            return;
        }
        if (consumeWord("GENERATED")) {
            expectWord("ALWAYS");
            expectType(ExprType.AS);
            if (!isSymbol(ExprType.LBRACE)) {
                throw syntaxError("GENERATED ALWAYS AS之后需要括号表达式", current());
            }
            ExprInfo expressionStart = current();
            String expression = captureBalancedParentheses();
            DdlStatement.ColumnModifier modifier = columnModifier(
                    DdlStatement.ColumnModifier.Type.GENERATED
            );
            modifier.setExpression(
                    parseExpressionFragment(expression, expressionStart)
            );
            if (consumeWord("VIRTUAL")) {
                modifier.setStorage("VIRTUAL");
            } else if (consumeWord("STORED")) {
                modifier.setStorage("STORED");
            }
            definition.addModifier(modifier);
            return;
        }
        ExprInfo token = current();
        if (token == null || token.getExprType() == ExprType.RBRACE) {
            throw syntaxError("不完整的列修饰", token);
        }
        throw syntaxError("不支持的列修饰：" + token.getInfo(), token);
    }

    private DdlStatement.ColumnModifier columnModifier(
            DdlStatement.ColumnModifier.Type type
    ) {
        return new DdlStatement.ColumnModifier(type);
    }

    private DdlStatement.ColumnReference parseColumnReference()
            throws AntlrException {
        DdlStatement.ColumnReference reference =
                new DdlStatement.ColumnReference(
                        parseName(),
                        parseIndexColumns()
                );
        while (isType(ExprType.ON)) {
            consume();
            if (consumeType(ExprType.DELETE)) {
                reference.setOnDelete(parseReferenceAction());
            } else if (consumeType(ExprType.UPDATE)) {
                reference.setOnUpdate(parseReferenceAction());
            } else {
                throw syntaxError("REFERENCES ON之后需要DELETE或UPDATE", current());
            }
        }
        return reference;
    }

    private boolean isTableConstraintStart() {
        return isWord("CONSTRAINT")
                || isWord("PRIMARY")
                || isWord("UNIQUE")
                || isWord("FULLTEXT")
                || isWord("SPATIAL")
                || isWord("KEY")
                || isWord("INDEX")
                || isWord("FOREIGN")
                || isWord("CHECK");
    }

    private DdlStatement.TableConstraint parseTableConstraint() throws AntlrException {
        Statement constraintName = null;
        if (consumeWord("CONSTRAINT")) {
            if (!isWord("PRIMARY")
                    && !isWord("UNIQUE")
                    && !isWord("FOREIGN")
                    && !isWord("CHECK")) {
                constraintName = parseName();
            }
        }
        DdlStatement.TableConstraint constraint;
        if (isWord("PRIMARY")) {
            consume();
            expectWord("KEY");
            constraint = new DdlStatement.TableConstraint(
                    DdlStatement.TableConstraint.Type.PRIMARY_KEY
            );
            constraint.setName(constraintName);
            constraint.setColumns(parseIndexColumns());
            parseIndexOptions(constraint.getOptions(), true);
            return constraint;
        }
        if (isWord("UNIQUE")) {
            consume();
            consumeWord("KEY");
            consumeWord("INDEX");
            Statement indexName = attrNameBeforeBrace();
            constraint = new DdlStatement.TableConstraint(
                    DdlStatement.TableConstraint.Type.UNIQUE
            );
            constraint.setName(constraintName == null ? indexName : constraintName);
            constraint.setColumns(parseIndexColumns());
            parseIndexOptions(constraint.getOptions(), true);
            return constraint;
        }
        if (isWord("FULLTEXT") || isWord("SPATIAL")) {
            String indexType = upper(consume());
            if (!consumeWord("KEY") && !consumeWord("INDEX")) {
                throw syntaxError(indexType + "之后需要KEY或INDEX", current());
            }
            Statement indexName = attrNameBeforeBrace();
            constraint = new DdlStatement.TableConstraint(
                    DdlStatement.TableConstraint.Type.INDEX
            );
            constraint.setName(constraintName == null ? indexName : constraintName);
            constraint.setIndexType(indexType);
            constraint.setColumns(parseIndexColumns());
            parseIndexOptions(constraint.getOptions(), true);
            return constraint;
        }
        if (isWord("KEY") || isWord("INDEX")) {
            consume();
            Statement indexName = attrNameBeforeBrace();
            constraint = new DdlStatement.TableConstraint(
                    DdlStatement.TableConstraint.Type.INDEX
            );
            constraint.setName(constraintName == null ? indexName : constraintName);
            constraint.setColumns(parseIndexColumns());
            parseIndexOptions(constraint.getOptions(), true);
            return constraint;
        }
        if (isWord("FOREIGN")) {
            consume();
            expectWord("KEY");
            Statement foreignName = attrNameBeforeBrace();
            constraint = new DdlStatement.TableConstraint(
                    DdlStatement.TableConstraint.Type.FOREIGN_KEY
            );
            constraint.setName(constraintName == null ? foreignName : constraintName);
            constraint.setColumns(parseIndexColumns());
            expectWord("REFERENCES");
            constraint.setReferenceTable(parseName());
            constraint.setReferenceColumns(parseIndexColumns());
            parseForeignKeyActions(constraint);
            return constraint;
        }
        if (isWord("CHECK")) {
            consume();
            constraint = new DdlStatement.TableConstraint(
                    DdlStatement.TableConstraint.Type.CHECK
            );
            constraint.setName(constraintName);
            constraint.setCheckExpression(
                    parseColumnExpression("CHECK表达式")
            );
            constraint.setCheckEnforced(parseCheckEnforced());
            return constraint;
        }
        throw syntaxError("无法识别的表约束", current());
    }

    private Statement attrNameBeforeBrace() throws AntlrException {
        if (isSymbol(ExprType.LBRACE)) {
            return null;
        }
        return parseName();
    }

    private void parseForeignKeyActions(DdlStatement.TableConstraint constraint)
            throws AntlrException {
        while (isType(ExprType.ON)) {
            consume();
            String target;
            if (consumeType(ExprType.DELETE)) {
                target = "DELETE";
            } else if (consumeType(ExprType.UPDATE)) {
                target = "UPDATE";
            } else {
                throw syntaxError("FOREIGN KEY ON之后需要DELETE或UPDATE", current());
            }
            String action = parseReferenceAction();
            if ("DELETE".equals(target)) {
                constraint.setOnDelete(action);
            } else {
                constraint.setOnUpdate(action);
            }
        }
    }

    private Boolean parseCheckEnforced() throws AntlrException {
        if (consumeWord("ENFORCED")) {
            return Boolean.TRUE;
        }
        if (consumeType(ExprType.NOT)) {
            expectWord("ENFORCED");
            return Boolean.FALSE;
        }
        return null;
    }

    private String parseReferenceAction() throws AntlrException {
        if (consumeWord("CASCADE")) {
            return "CASCADE";
        }
        if (consumeWord("RESTRICT")) {
            return "RESTRICT";
        }
        if (consumeType(ExprType.SET)) {
            if (consumeType(ExprType.NULL)) {
                return "SET NULL";
            }
            if (consumeType(ExprType.DEFAULT)) {
                return "SET DEFAULT";
            }
            throw syntaxError("SET之后需要NULL或DEFAULT", current());
        }
        if (consumeWord("NO")) {
            expectWord("ACTION");
            return "NO ACTION";
        }
        throw syntaxError("不支持的引用动作", current());
    }

    private List<DdlStatement.IndexColumn> parseIndexColumns() throws AntlrException {
        expectSymbol(ExprType.LBRACE, "索引列清单缺少左括号");
        List<DdlStatement.IndexColumn> columns = new ArrayList<>();
        while (!isSymbol(ExprType.RBRACE)) {
            Statement column = null;
            Statement expression = null;
            if (isSymbol(ExprType.LBRACE)) {
                ExprInfo expressionStart = current();
                expression = parseExpressionFragment(
                        captureBalancedParentheses(),
                        expressionStart
                );
            } else {
                column = parseName();
            }
            DdlStatement.IndexColumn indexColumn =
                    new DdlStatement.IndexColumn(column);
            indexColumn.setExpression(expression);
            if (column != null && isSymbol(ExprType.LBRACE)) {
                indexColumn.setLength(captureBalancedParentheses());
            }
            if (consumeType(ExprType.ASC)) {
                indexColumn.setDirection("ASC");
            } else if (consumeType(ExprType.DESC)) {
                indexColumn.setDirection("DESC");
            }
            columns.add(indexColumn);
            if (isSymbol(ExprType.COMMA)) {
                consume();
                if (isSymbol(ExprType.RBRACE)) {
                    throw syntaxError("索引列之后不能有尾随逗号", current());
                }
                continue;
            }
            if (!isSymbol(ExprType.RBRACE)) {
                throw syntaxError("索引列之间需要逗号", current());
            }
        }
        expectSymbol(ExprType.RBRACE, "索引列清单缺少右括号");
        if (columns.isEmpty()) {
            throw syntaxError("索引列不能为空", current());
        }
        return columns;
    }

    private Statement parseName() throws AntlrException {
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
                throw syntaxError("点号之后需要标识符", current());
            }
            parts.add(identifier(consume()));
        }
        return parts;
    }

    private Statement identifier(ExprInfo token) {
        if (token.getExprType() == ExprType.SINGLE_MARK) {
            return new SymbolStatement.SingleMarkStatement(token.getInfo());
        }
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

    private String captureBalancedParentheses() throws AntlrException {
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

    private Statement parseColumnExpression(String description)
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

    private Statement parseExpressionFragment(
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
            throw syntaxError("无法解析DDL表达式：" + fragment, startToken);
        }
        Statement root = packageStatement.getStatement();
        if (!(root instanceof QueryStatement)) {
            throw syntaxError("无法解析DDL表达式：" + fragment, startToken);
        }
        SelectStatement selectStatement =
                ((QueryStatement) root).getSelectStatement();
        Statement[] columns =
                selectStatement.getSelectList().getColumnList();
        if (columns.length != 1) {
            throw syntaxError("无法解析DDL表达式：" + fragment, startToken);
        }
        Statement expression = columns[0];
        expression.setQuickValue(null);
        return expression;
    }

    private ExprInfo consumeExpressionAtom() throws AntlrException {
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

    private ExprInfo consumeWordToken(String description) throws AntlrException {
        if (current() == null || isEnd()) {
            throw syntaxError(description + "不能为空", current());
        }
        return consume();
    }

    private ExprInfo expectWordToken(String description) throws AntlrException {
        if (current() == null || isEnd()) {
            throw syntaxError("此处需要" + description, current());
        }
        return consume();
    }

    private boolean consumeWord(String word) throws AntlrException {
        if (!isWord(word)) {
            return false;
        }
        consume();
        return true;
    }

    private void expectWord(String word) throws AntlrException {
        if (!isWord(word)) {
            throw syntaxError("此处需要" + word, current());
        }
        consume();
    }

    private void expectSymbol(ExprType type, String message) throws AntlrException {
        if (!isSymbol(type)) {
            throw syntaxError(message, current());
        }
        consume();
    }

    private boolean isWord(String word) {
        return current() != null
                && !isEnd()
                && word.equalsIgnoreCase(current().getInfo());
    }

    private boolean isType(ExprType type) {
        return current() != null && current().getExprType() == type;
    }

    private boolean consumeType(ExprType type) throws AntlrException {
        if (!isType(type)) {
            return false;
        }
        consume();
        return true;
    }

    private void expectType(ExprType type) throws AntlrException {
        if (!isType(type)) {
            throw syntaxError("此处需要" + type.name(), current());
        }
        consume();
    }

    private boolean isSymbol(ExprType type) {
        return current() != null && current().getExprType() == type;
    }

    private boolean isEnd() {
        return current() == null
                || current().getExprType() == ExprType.ACC
                || current().getExprType() == ExprType.SEMICOLON;
    }

    private ExprInfo consume() throws AntlrException {
        ExprInfo consumed = current();
        if (consumed != null) {
            lastConsumedEnd = consumed.getEnd();
        }
        push();
        return consumed;
    }

    private ExprInfo current() {
        return exprReader.getLastInfo();
    }

    private String upper(ExprInfo token) {
        return token == null || token.getInfo() == null
                ? ""
                : token.getInfo().toUpperCase(Locale.ROOT);
    }

    private String normalizeToken(ExprInfo token) {
        return token == null ? "" : normalizeFragment(token.getStart(), token.getEnd());
    }

    private String normalizeFragment(int start, int end) {
        String source = exprReader.getSource();
        if (source == null || start < 0 || end > source.length() || start >= end) {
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

    private String rawFragment(int start, int end) {
        String source = exprReader.getSource();
        if (source == null || start < 0 || end > source.length() || start >= end) {
            return "";
        }
        return source.substring(start, end).trim();
    }

    private AntlrException syntaxError(String message, ExprInfo token) {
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
