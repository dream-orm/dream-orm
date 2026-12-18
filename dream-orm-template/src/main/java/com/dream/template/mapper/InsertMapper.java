package com.dream.template.mapper;

import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.system.config.Command;
import com.dream.system.config.Configuration;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.system.core.action.DestroyAction;
import com.dream.system.core.action.InitAction;
import com.dream.system.core.session.Session;
import com.dream.system.table.ColumnInfo;
import com.dream.system.table.TableInfo;
import com.dream.system.typehandler.TypeHandlerNotFoundException;
import com.dream.system.typehandler.factory.TypeHandlerFactory;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.util.SystemUtil;
import com.dream.template.annotation.WrapType;
import com.dream.template.sequence.Sequence;
import com.dream.template.sequence.SequenceWrapper;
import com.dream.util.common.NonCollection;
import com.dream.util.common.ObjectMap;
import com.dream.util.common.ObjectUtil;
import com.dream.util.exception.DreamRunTimeException;

import java.lang.reflect.Field;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * 单条 INSERT 操作。
 * 依据实体字段生成列和值表达式，支持主键策略、回填及写入前后包装。
 */
public class InsertMapper extends WrapMapper {
    protected SequenceWrapper sequence;

    public InsertMapper(Session session, SequenceWrapper sequence) {
        super(session);
        this.sequence = sequence;
    }

    @Override
    protected MethodInfo getWrapMethodInfo(Configuration configuration, TableInfo tableInfo, List<Field> fieldList, Object arg) {
        String table = tableInfo.getTable();
        List<String> columnList = new ArrayList<>();
        List<String> valueList = new ArrayList<>();
        List<ColumnInfo> primKeys = tableInfo.getPrimKeys();
        if (primKeys != null && !primKeys.isEmpty()) {
            for (ColumnInfo prim : primKeys) {
                String key = SystemUtil.key(prim.getColumn());
                if (!columnList.contains(key)) {
                    String invokerSQL = AntlrUtil.invokerSQL(MarkInvoker.FUNCTION, prim.getName());
                    columnList.add(key);
                    valueList.add(invokerSQL);
                }
            }
        }
        if (!ObjectUtil.isNull(fieldList)) {
            for (Field field : fieldList) {
                String name = field.getName();
                ColumnInfo columnInfo = tableInfo.getColumnInfo(name);
                if (columnInfo != null) {
                    String key = SystemUtil.key(columnInfo.getColumn());
                    if (!columnList.contains(key)) {
                        String invokerSQL = AntlrUtil.invokerSQL(MarkInvoker.FUNCTION, columnInfo.getName());
                        if (!columnInfo.isPrimary()) {
                            columnList.add(key);
                            valueList.add(invokerSQL);
                        }
                    }
                }
            }
        }
        String sql = "insert into " + SystemUtil.key(table) + "(" + String.join(",", columnList) + ")values(" + String.join(",", valueList) + ")";
        return getMethodInfo(configuration, tableInfo, sql);
    }

    protected MethodInfo getMethodInfo(Configuration configuration, TableInfo tableInfo, String sql) {
        String[] columnNames = sequence.columnNames(tableInfo);
        TypeHandler[] typeHandlers = null;
        SequenceAction sequenceAction = new SequenceAction(tableInfo, sequence, columnNames);
        if (columnNames != null && columnNames.length > 0) {
            typeHandlers = new TypeHandler[columnNames.length];
            TypeHandlerFactory typeHandlerFactory = configuration.getTypeHandlerFactory();
            for (int i = 0; i < columnNames.length; i++) {
                String column = columnNames[i];
                ColumnInfo columnInfo = tableInfo.getColumnInfo(column);
                if (columnInfo == null) {
                    throw new DreamRunTimeException("表" + tableInfo.getTable() + "不存在字段" + column);
                }
                Class<?> type = columnInfo.getField().getType();
                TypeHandler typeHandler;
                try {
                    typeHandler = typeHandlerFactory.getTypeHandler(type, Types.NULL);
                } catch (TypeHandlerNotFoundException e) {
                    throw DreamRunTimeException.of("字段" + columnInfo.getName() + "(" + DreamRunTimeException.className(type) + ")获取类型转换器失败", e);
                }
                typeHandlers[i] = typeHandler;
            }
        }
        MethodInfo methodInfo = new MethodInfo()
                .setConfiguration(configuration)
                .setRowType(NonCollection.class)
                .setColType(Integer.class)
                .setColumnNames(columnNames)
                .setColumnTypeHandlers(typeHandlers)
                .setSql(sql);
        if (sequence.isAutoIncrement(tableInfo)) {
            methodInfo.addDestroyAction(sequenceAction);
        } else {
            methodInfo.addInitAction(sequenceAction);
        }
        return methodInfo;
    }

    @Override
    protected boolean accept(WrapType wrapType) {
        final int CODE = 1;
        return (CODE & wrapType.getCode()) > 0;
    }

    @Override
    protected Command getCommand() {
        return Command.INSERT;
    }

    protected class SequenceAction implements InitAction, DestroyAction {
        private TableInfo tableInfo;
        private Sequence sequence;
        private String[] columnNames;

        public SequenceAction(TableInfo tableInfo, Sequence sequence, String[] columnNames) {
            this.tableInfo = tableInfo;
            this.sequence = sequence;
            this.columnNames = columnNames;
        }

        @Override
        public void init(MappedStatement mappedStatement, Session session) {
            sequence.sequence(tableInfo, mappedStatement, null);
        }

        @Override
        public Object destroy(Object result, MappedStatement mappedStatement, Session session) {
            sequence.sequence(tableInfo, mappedStatement, result);
            if (sequence.isAutoIncrement(tableInfo)
                    && columnNames != null
                    && columnNames.length == 1) {
                ObjectMap argMap = (ObjectMap) mappedStatement.getArg();
                return argMap.wrapper().get(tableInfo.getPrimKeys().get(0).getName());
            }
            return result;
        }
    }
}
