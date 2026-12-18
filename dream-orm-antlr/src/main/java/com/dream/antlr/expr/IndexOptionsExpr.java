package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

import java.util.List;

/**
 * 索引选项解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 依次分发算法、块大小、解析器、注释、
 * 可见性和引擎属性。</p>
 */
final class IndexOptionsExpr extends DdlSupportExpr {
    private final List<DdlStatement.TableOption> options;
    private final boolean inlineConstraint;

    IndexOptionsExpr(
            DdlSupportExpr owner,
            List<DdlStatement.TableOption> options,
            boolean inlineConstraint
    ) {
        super(owner);
        this.options = options;
        this.inlineConstraint = inlineConstraint;
        nextOptions();
    }

    /**
     * 解析 USING 后面的 BTREE/HASH 算法并写入索引选项。
     */
    static void addUsing(
            DdlSupportExpr owner,
            List<DdlStatement.TableOption> options
    ) throws AntlrException {
        for (DdlStatement.TableOption option : options) {
            if ("USING".equals(option.getName())) {
                throw owner.syntaxError(
                        "索引不能重复声明USING",
                        owner.current()
                );
            }
        }
        String algorithm = owner.upper(owner.consumeToken("索引算法"));
        if (!"BTREE".equals(algorithm) && !"HASH".equals(algorithm)) {
            throw owner.syntaxError(
                    "USING之后仅支持BTREE或HASH",
                    owner.current()
            );
        }
        options.add(
                new DdlStatement.TableOption(
                        "USING",
                        algorithm
                )
        );
    }

    private void nextOptions() {
        if (isEnd()
                || isSymbol(ExprType.SEMICOLON)
                || inlineConstraint
                && (isSymbol(ExprType.COMMA)
                || isSymbol(ExprType.RBRACE))) {
            setExprTypes(ExprType.NIL);
            return;
        }
        setExprTypes(
                ExprType.USING,
                ExprType.KEY_BLOCK_SIZE,
                ExprType.WITH,
                ExprType.COMMENT,
                ExprType.VISIBLE,
                ExprType.INVISIBLE,
                ExprType.ENGINE_ATTRIBUTE,
                ExprType.SECONDARY_ENGINE_ATTRIBUTE
        );
    }

    @Override
    protected Statement exprUsing(ExprInfo exprInfo)
            throws AntlrException {
        push();
        addUsing(this, options);
        return continueOptions();
    }

    @Override
    protected Statement exprKeyBlockSize(ExprInfo exprInfo)
            throws AntlrException {
        push();
        consumeOptionalEquals();
        options.add(parseWordIndexOption("KEY_BLOCK_SIZE"));
        return continueOptions();
    }

    @Override
    protected Statement exprWith(ExprInfo exprInfo)
            throws AntlrException {
        push();
        expectType(ExprType.PARSER);
        options.add(parseWordIndexOption("WITH PARSER"));
        return continueOptions();
    }

    @Override
    protected Statement exprComment(ExprInfo exprInfo)
            throws AntlrException {
        push();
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
        return continueOptions();
    }

    @Override
    protected Statement exprVisible(ExprInfo exprInfo)
            throws AntlrException {
        push();
        options.add(
                new DdlStatement.TableOption("VISIBLE", "TRUE")
        );
        return continueOptions();
    }

    @Override
    protected Statement exprInvisible(ExprInfo exprInfo)
            throws AntlrException {
        push();
        options.add(
                new DdlStatement.TableOption("INVISIBLE", "TRUE")
        );
        return continueOptions();
    }

    @Override
    protected Statement exprEngineAttribute(ExprInfo exprInfo)
            throws AntlrException {
        push();
        consumeOptionalEquals();
        options.add(parseWordIndexOption("ENGINE_ATTRIBUTE"));
        return continueOptions();
    }

    @Override
    protected Statement exprSecondaryEngineAttribute(
            ExprInfo exprInfo
    ) throws AntlrException {
        push();
        consumeOptionalEquals();
        options.add(
                parseWordIndexOption(
                        "SECONDARY_ENGINE_ATTRIBUTE"
                )
        );
        return continueOptions();
    }

    private Statement continueOptions() throws AntlrException {
        nextOptions();
        return expr();
    }

    private DdlStatement.TableOption parseWordIndexOption(
            String optionName
    ) throws AntlrException {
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

    @Override
    protected Statement exprErr(ExprInfo exprInfo)
            throws AntlrException {
        throw syntaxError(
                "不支持的索引选项：" + exprInfo.getInfo(),
                exprInfo
        );
    }

    @Override
    public Statement nil() {
        return null;
    }
}
