package com.dream.flex.def;

import com.dream.antlr.smt.BraceStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.smt.WithStatement;
import com.dream.flex.factory.DefaultFlexQueryFactory;
import com.dream.flex.factory.FlexQueryFactory;
import com.dream.util.exception.DreamRunTimeException;

/**
 * Flex 标准 CTE 构建入口。
 *
 * <p>先通过 {@link #with(String, QueryDef)} 声明一个或多个公共表表达式，
 * 再调用 {@link #query(QueryDef)} 指定最终主查询。CTE 定义中的查询仍可使用
 * 其他 Flex 标准查询能力。</p>
 */
public class WithDef {
    private final FlexQueryFactory creatorFactory;
    private final WithStatement withStatement = new WithStatement();
    private final ListColumnStatement aliases =
            new ListColumnStatement(",");

    public WithDef() {
        this(new DefaultFlexQueryFactory());
    }

    public WithDef(FlexQueryFactory creatorFactory) {
        this.creatorFactory = creatorFactory;
        withStatement.setAliasStatement(aliases);
    }

    /**
     * 将 CTE 声明为递归的 {@code WITH RECURSIVE}。
     */
    public WithDef recursive() {
        withStatement.setRecursive(true);
        return this;
    }

    /**
     * 添加一个不带显式列清单的 CTE。
     */
    public WithDef with(String alias, QueryDef query) {
        return with(alias, null, query);
    }

    /**
     * 添加一个带显式列清单的 CTE。
     */
    public WithDef with(
            String alias,
            String[] columns,
            QueryDef query
    ) {
        if (alias == null || alias.trim().isEmpty()) {
            throw new DreamRunTimeException("CTE名称不能为空");
        }
        if (query == null) {
            throw new DreamRunTimeException("CTE查询不能为空");
        }
        WithStatement.WithAliasStatement aliasStatement =
                new WithStatement.WithAliasStatement();
        aliasStatement.setAliasStatement(
                new SymbolStatement.SingleMarkStatement(alias)
        );
        if (columns != null && columns.length > 0) {
            ListColumnStatement columnList =
                    new ListColumnStatement(",");
            for (String column : columns) {
                if (column == null || column.trim().isEmpty()) {
                    throw new DreamRunTimeException(
                            "CTE列名不能为空"
                    );
                }
                columnList.add(
                        new SymbolStatement.SingleMarkStatement(column)
                );
            }
            aliasStatement.setColumns(
                    new BraceStatement(columnList)
            );
        }
        aliasStatement.setStatement(
                new BraceStatement(query.flexStatement())
        );
        aliases.add(aliasStatement);
        return this;
    }

    /**
     * 将已声明的 CTE 应用到主查询，返回完整查询定义。
     */
    public QueryDef query(QueryDef queryDef) {
        if (queryDef == null) {
            throw new DreamRunTimeException("CTE主查询不能为空");
        }
        if (aliases.getColumnList().length == 0) {
            throw new DreamRunTimeException(
                    "WITH语句至少需要一个CTE定义"
            );
        }
        WithStatement statement = withStatement.clone();
        statement.setStatement(queryDef.flexStatement());
        return new WithQueryDef(
                statement,
                queryDef.statement(),
                creatorFactory
        );
    }
}
