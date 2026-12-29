package com.dream.mate.dynamic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.*;
import com.dream.antlr.util.AntlrUtil;
import com.dream.mate.dynamic.invoker.DynamicGetInvoker;
import com.dream.mate.dynamic.invoker.DynamicInvoker;

/**
 * 动态表名节点替换辅助。
 * 只替换真实表名，保留数据库限定、PARTITION、别名及显式 AS 等外层结构。
 */
final class DynamicTableUtil {
    private DynamicTableUtil() {
    }

    static Statement replace(
            Assist assist,
            DynamicInvoker dynamicInvoker,
            Statement tableStatement
    ) throws AntlrException {
        if (tableStatement == null) {
            return null;
        }
        if (tableStatement instanceof AliasStatement) {
            AliasStatement aliasStatement =
                    (AliasStatement) tableStatement;
            aliasStatement.setColumn(
                    replace(
                            assist,
                            dynamicInvoker,
                            aliasStatement.getColumn()
                    )
            );
            return aliasStatement;
        }
        if (tableStatement instanceof TablePartitionStatement) {
            TablePartitionStatement partition =
                    (TablePartitionStatement) tableStatement;
            partition.setTable(
                    replace(
                            assist,
                            dynamicInvoker,
                            partition.getTable()
                    )
            );
            return partition;
        }
        if (tableStatement instanceof ListColumnStatement) {
            ListColumnStatement source =
                    (ListColumnStatement) tableStatement;
            Statement[] columns = source.getColumnList();
            if (columns.length == 0) {
                return tableStatement;
            }
            ListColumnStatement result = new ListColumnStatement(
                    source.getCut().getValue()
            );
            for (int i = 0; i < columns.length; i++) {
                result.add(
                        i == columns.length - 1
                                ? replace(
                                assist,
                                dynamicInvoker,
                                columns[i]
                        )
                                : columns[i]
                );
            }
            return result;
        }
        if (tableStatement instanceof SymbolStatement) {
            String table = ((SymbolStatement) tableStatement).getValue();
            if (dynamicInvoker.isDynamic(assist, table)) {
                return AntlrUtil.invokerStatement(
                        DynamicGetInvoker.FUNCTION,
                        tableStatement
                );
            }
        }
        return tableStatement;
    }

    static void replaceJoins(
            Assist assist,
            DynamicInvoker dynamicInvoker,
            Statement joinList
    ) throws AntlrException {
        if (!(joinList instanceof ListColumnStatement)) {
            return;
        }
        for (Statement statement
                : ((ListColumnStatement) joinList).getColumnList()) {
            if (statement instanceof JoinStatement) {
                JoinStatement join = (JoinStatement) statement;
                join.setJoinTable(
                        replace(
                                assist,
                                dynamicInvoker,
                                join.getJoinTable()
                        )
                );
            }
        }
    }
}
