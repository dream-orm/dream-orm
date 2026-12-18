package com.dream.flex.def;

import com.dream.antlr.smt.*;
import com.dream.flex.statement.TakeMarkInvokerStatement;

import java.util.Map;
import java.util.Set;


/**
 * Flex UPDATE 列赋值阶段，可继续追加 SET 项，也可进入 WHERE 条件阶段。
 */
public interface UpdateColumnDef<UpdateColumn extends UpdateColumnDef, Update extends UpdateDef> extends UpdateDef {
    default UpdateColumn set(ColumnDef columnDef, ColumnDef columnDef2) {
        Statement where = statement().getConditionList();
        if (where == null) {
            where = new ListColumnStatement(",");
            statement().setConditionList(where);
        }
        ListColumnStatement listColumnStatement = (ListColumnStatement) where;
        ConditionStatement conditionStatement = new ConditionStatement();
        conditionStatement.setLeft(columnDef.getStatement());
        conditionStatement.setOper(new OperStatement.EQStatement());
        conditionStatement.setRight(columnDef2.getStatement());
        listColumnStatement.add(conditionStatement);
        return (UpdateColumn) this;
    }

    default UpdateColumn set(ColumnDef columnDef, Object value) {
        set(columnDef, new ColumnDef(new TakeMarkInvokerStatement(columnDef.column(), value)));
        return (UpdateColumn) this;
    }

    default UpdateColumn set(ColumnDef columnDef, QueryDef queryDef) {
        BraceStatement braceStatement =
                new BraceStatement(queryDef.flexStatement());
        set(columnDef, new ColumnDef(braceStatement));
        return (UpdateColumn) this;
    }

    default UpdateColumn setMap(Map<ColumnDef, Object> valueMap) {
        if (valueMap != null && !valueMap.isEmpty()) {
            Set<Map.Entry<ColumnDef, Object>> entries = valueMap.entrySet();
            for (Map.Entry<ColumnDef, Object> entry : entries) {
                set(entry.getKey(), entry.getValue());
            }
        }
        return (UpdateColumn) this;
    }

    default Update where(ConditionDef conditionDef) {
        WhereStatement whereStatement = new WhereStatement();
        whereStatement.setStatement(conditionDef.getStatement());
        statement().setWhere(whereStatement);
        return (Update) creatorFactory().newUpdateDef(statement());
    }
}
