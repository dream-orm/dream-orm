package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * ALTER/CREATE 选项中表与数据库属性的解析器。
 *
 * <p>负责识别 ALTER TABLE 的执行策略与表选项，校验数据库选项白名单，
 * 并把原始值片段写入 {@link DdlStatement}。入口关键字仍由
 * {@link AlterTableBodyExpr}、{@link AlterDdlExpr} 通过
 * {@code setExprTypes(...)} 分发，本类只处理选项值。</p>
 */
final class DdlAlterOptionExpr extends DdlSupportExpr {

    DdlAlterOptionExpr(DdlSupportExpr owner) {
        super(owner);
    }

    boolean isExecutionOption() {
        return isType(ExprType.ALGORITHM) || isType(ExprType.LOCK);
    }

    boolean isTableOptionStart() {
        return isType(ExprType.ENGINE)
                || isType(ExprType.AUTO_INCREMENT)
                || isType(ExprType.COMMENT)
                || isType(ExprType.ROW_FORMAT)
                || isType(ExprType.CHARSET)
                || isType(ExprType.ENCRYPTION)
                || isType(ExprType.DEFAULT)
                || isType(ExprType.CHARACTER)
                || isType(ExprType.COLLATE);
    }

    boolean isDatabaseOptionStart() {
        return isType(ExprType.DEFAULT)
                || isType(ExprType.CHARACTER)
                || isType(ExprType.CHARSET)
                || isType(ExprType.COLLATE)
                || isType(ExprType.ENCRYPTION);
    }

    void parseExecution(DdlStatement statement) throws AntlrException {
        String optionName = upper(consume());
        if (isSymbol(ExprType.EQ)) {
            consume();
        }
        ExprInfo value = consumeToken(optionName + "值");
        String normalized = upper(value);
        if ("ALGORITHM".equals(optionName)
                && !"DEFAULT".equals(normalized)
                && !"COPY".equals(normalized)
                && !"INPLACE".equals(normalized)
                && !"INSTANT".equals(normalized)) {
            throw syntaxError(
                    "ALGORITHM仅支持DEFAULT、COPY、INPLACE或INSTANT",
                    value
            );
        }
        if ("LOCK".equals(optionName)
                && !"DEFAULT".equals(normalized)
                && !"NONE".equals(normalized)
                && !"SHARED".equals(normalized)
                && !"EXCLUSIVE".equals(normalized)) {
            throw syntaxError(
                    "LOCK仅支持DEFAULT、NONE、SHARED或EXCLUSIVE",
                    value
            );
        }
        statement.getTableOptions().add(
                new DdlStatement.TableOption(optionName, normalized)
        );
    }

    void parseTableOption(DdlStatement statement) throws AntlrException {
        String optionName;
        if (consumeType(ExprType.DEFAULT)) {
            if (consumeType(ExprType.CHARACTER)) {
                expectType(ExprType.SET);
                optionName = "CHARACTER_SET";
            } else if (consumeType(ExprType.CHARSET)) {
                optionName = "CHARSET";
            } else if (consumeType(ExprType.COLLATE)) {
                optionName = "COLLATE";
            } else {
                throw syntaxError(
                        "DEFAULT之后需要CHARSET、CHARACTER SET或COLLATE",
                        current()
                );
            }
        } else {
            ExprInfo option = expectToken("ALTER TABLE表选项");
            if (option.getExprType() == ExprType.CHARACTER) {
                expectType(ExprType.SET);
                optionName = "CHARACTER_SET";
            } else {
                optionName = upper(option);
            }
        }
        if (!isAllowedTableOption(optionName)) {
            throw syntaxError(
                    "不支持的ALTER TABLE表选项：" + optionName,
                    current()
            );
        }
        consumeOptionalEquals();
        if (current() == null || isEnd()) {
            throw syntaxError(optionName + "之后需要值", current());
        }
        int valueStart = current().getStart();
        consumeExpressionAtom();
        statement.getTableOptions().add(
                new DdlStatement.TableOption(
                        optionName,
                        rawFragment(valueStart, lastConsumedEnd)
                )
        );
    }

    void validateDatabaseOptions(DdlStatement statement)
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

    @Override
    protected Statement nil() {
        return null;
    }
}
