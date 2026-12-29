package com.dream.tdengine.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.InsertStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToPubSQL;
import com.dream.tdengine.statement.TdInsertStatement;
import com.dream.tdengine.statement.TdQueryStatement;

import java.util.List;

/**
 * TDengine 方言。
 * 在公共 SQL 渲染之上增加时序表的 PARTITION BY、窗口、SLIMIT、TAG 等专用子句。
 */
public class ToTdEngine extends ToPubSQL {
    @Override
    protected String toString(QueryStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement instanceof TdQueryStatement) {
            // 时序扩展字段不在通用 QueryStatement 中，按 TDengine 要求的子句顺序单独拼接。
            StringBuilder builder = new StringBuilder();
            appendQueryPart(
                    builder,
                    toStr(statement.getSelectStatement(), assist, invokerList)
            );
            appendQueryPart(
                    builder,
                    toStr(statement.getFromStatement(), assist, invokerList)
            );
            appendQueryPart(
                    builder,
                    toStr(statement.getWhereStatement(), assist, invokerList)
            );
            appendQueryPart(
                    builder,
                    toStr(
                            ((TdQueryStatement) statement).getPartitionBy(),
                            assist,
                            invokerList
                    )
            );
            appendQueryPart(
                    builder,
                    toStr(
                            ((TdQueryStatement) statement).getWindnow(),
                            assist,
                            invokerList
                    )
            );
            appendQueryPart(
                    builder,
                    toStr(statement.getGroupStatement(), assist, invokerList)
            );
            appendQueryPart(
                    builder,
                    toStr(statement.getHavingStatement(), assist, invokerList)
            );
            appendQueryPart(
                    builder,
                    toStr(statement.getOrderStatement(), assist, invokerList)
            );
            appendQueryPart(
                    builder,
                    toStr(
                            ((TdQueryStatement) statement).getSlimit(),
                            assist,
                            invokerList
                    )
            );
            appendQueryPart(
                    builder,
                    toStr(statement.getLimitStatement(), assist, invokerList)
            );
            appendQueryPart(
                    builder,
                    toStr(statement.getUnionStatement(), assist, invokerList)
            );
            appendQueryPart(
                    builder,
                    toStr(statement.getForUpdateStatement(), assist, invokerList)
            );
            return builder.toString();
        } else {
            // 普通查询仍复用公共方言规则，只有时序专用 AST 才走上面的分支。
            return super.toString(statement, assist, invokerList);
        }
    }

    private void appendQueryPart(StringBuilder builder, String part) {
        if (part != null && !part.isEmpty()) {
            if (builder.length() > 0) {
                builder.append(" ");
            }
            builder.append(part);
        }
    }

    @Override
    protected String toString(InsertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkInsertStatement(statement);
        if (statement instanceof TdInsertStatement) {
            // 超级表写入需要按 USING ... TAGS(...) 插入主子表映射和标签列。
            TdInsertStatement tdInsertStatement = (TdInsertStatement) statement;
            Statement stdTable = tdInsertStatement.getStdTable();
            Statement tagColumn = tdInsertStatement.getTagColumn();
            ListColumnStatement tags = tdInsertStatement.getTags();
            Statement columns = tdInsertStatement.getColumns();
            StringBuilder builder = new StringBuilder();
            if (stdTable != null) {
                builder.append(" USING " + toStr(stdTable, assist, invokerList));
            }
            if (tagColumn != null) {
                builder.append(toStr(tagColumn, assist, invokerList));
            }
            if (tags != null) {
                builder.append(" TAGS(" + toStr(tags, assist, invokerList) + ")");
            }
            return "INSERT INTO " + toStr(statement.getTable(), assist, invokerList) + builder + (columns != null ? toStr(columns, assist, invokerList) : " ") + toStr(statement.getValues(), assist, invokerList);
        } else {
            return super.toString(statement, assist, invokerList);
        }
    }
}
