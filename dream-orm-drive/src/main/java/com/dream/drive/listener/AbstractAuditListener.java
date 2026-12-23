package com.dream.drive.listener;

import com.dream.system.config.Command;
import com.dream.system.config.Configuration;
import com.dream.system.config.MappedParam;
import com.dream.system.config.MappedStatement;
import com.dream.system.core.listener.Listener;
import com.dream.system.core.session.Session;
import com.dream.system.table.ColumnInfo;
import com.dream.system.table.TableInfo;
import com.dream.system.table.factory.TableFactory;
import com.dream.util.common.ObjectUtil;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 审计监听器抽象基类。
 * 在 SQL 执行前根据参数和主键准备新旧值变化，执行成功后通过 {@link #handle} 交由子类输出或持久化审计记录。
 */
public abstract class AbstractAuditListener implements Listener {
    private static final AtomicLong LISTENER_SEQUENCE =
            new AtomicLong();
    private final String auditContextKey =
            AbstractAuditListener.class.getName() + "#"
                    + LISTENER_SEQUENCE.incrementAndGet();

    @Override
    public void before(MappedStatement mappedStatement, Session session) {
        if (intercept(mappedStatement)) {
            Command command = mappedStatement.getCommand();
            if (Command.UPDATE.equals(command) || Command.INSERT.equals(command) || Command.DELETE.equals(command)) {
                Set<String> tableSet = mappedStatement.getTableSet();
                if (tableSet == null || tableSet.isEmpty()) {
                    return;
                }
                Configuration configuration = mappedStatement.getConfiguration();
                TableFactory tableFactory = configuration.getTableFactory();
                TableInfo tableInfo = tableFactory.getTableInfo(
                        tableSet.iterator().next()
                );
                if (tableInfo != null) {
                    List<ColumnInfo> primKeys = tableInfo.getPrimKeys();
                    if (!ObjectUtil.isNull(primKeys)) {
                        Map<String, Object> primValueMap = new HashMap<>();
                        Map<String, Object> columnValueMap = new HashMap<>();
                        List<MappedParam> mappedParamList = mappedStatement.getMappedParamList();
                        if (!ObjectUtil.isNull(mappedParamList)) {
                            for (MappedParam mappedParam : mappedParamList) {
                                String paramName = mappedParam.getParamName();
                                int index = paramName.lastIndexOf(".");
                                String fieldName = paramName.substring(index + 1);
                                ColumnInfo columnInfo = tableInfo.getColumnInfo(fieldName);
                                if (columnInfo == null) {
                                    return;
                                }
                                if (intercept(tableInfo, columnInfo)) {
                                    String column = columnInfo.getColumn();
                                    columnValueMap.put(column, mappedParam.getParamValue());
                                }
                            }
                        }
                        for (ColumnInfo columnInfo : primKeys) {
                            String column = columnInfo.getColumn();
                            Object value = columnValueMap.remove(column);
                            if (value == null) {
                                return;
                            }
                            primValueMap.put(column, value);
                        }

                        List<AuditColumn> auditColumnList = new ArrayList<>(columnValueMap.size());
                        if (Command.INSERT.equals(command)) {
                            for (Map.Entry<String, Object> entry : columnValueMap.entrySet()) {
                                Object value = entry.getValue();
                                if (value != null) {
                                    auditColumnList.add(new AuditColumn(entry.getKey(), null, value));
                                }
                            }
                        } else if (Command.UPDATE.equals(command)) {
                            Map<String, Object> valueMap = query(mappedStatement, tableInfo, columnValueMap.keySet(), primValueMap, session);
                            for (Map.Entry<String, Object> entry : columnValueMap.entrySet()) {
                                String key = entry.getKey();
                                Object value = entry.getValue();
                                if (!ObjectUtil.isNull(valueMap)) {
                                    Object oldValue = valueMap.get(key);
                                    if (oldValue == null) {
                                        ColumnInfo columnInfo = tableInfo.getColumnInfo(key);
                                        oldValue = valueMap.get(columnInfo.getName());
                                    }
                                    if (isValueChanged(oldValue, value)) {
                                        auditColumnList.add(new AuditColumn(key, oldValue, value));
                                    }
                                } else {
                                    auditColumnList.add(new AuditColumn(key, null, value));
                                }
                            }
                        } else {
                            Map<String, Object> valueMap = query(mappedStatement, tableInfo,
                                    tableInfo.getColumnInfoList().stream()
                                            .filter(columnInfo -> intercept(tableInfo, columnInfo))
                                            .map(ColumnInfo::getColumn)
                                            .collect(Collectors.toSet()), primValueMap, session);
                            if (valueMap != null) {
                                for (Map.Entry<String, Object> entry : valueMap.entrySet()) {
                                    Object value = entry.getValue();
                                    if (value != null) {
                                        auditColumnList.add(new AuditColumn(entry.getKey(), value, null));
                                    }
                                }
                            }
                        }
                        mappedStatement.put(
                                auditContextKey,
                                new AuditColumnList(
                                        tableInfo,
                                        primValueMap,
                                        auditColumnList
                                )
                        );
                    }
                }
            }
        }
    }

    @Override
    public void afterReturn(Object result, MappedStatement mappedStatement, Session session) {
        AuditColumnList auditColumnList =
                (AuditColumnList) mappedStatement.remove(auditContextKey);
        if (auditColumnList != null) {
            handle(mappedStatement.getCommand(), auditColumnList.getTableInfo(), auditColumnList.getPrimValueMap(), auditColumnList.getAuditColumnList(), session);
        }
    }

    @Override
    public void exception(Throwable e, MappedStatement mappedStatement, Session session) {
    }

    protected boolean intercept(MappedStatement mappedStatement) {
        return true;
    }

    protected boolean intercept(TableInfo tableInfo, ColumnInfo columnInfo) {
        return true;
    }

    protected Map<String, Object> query(MappedStatement mappedStatement, TableInfo tableInfo, Set<String> columnSet, Map<String, Object> primValueMap, Session session) {
        StringBuilder builder = new StringBuilder();
        if (columnSet != null && !columnSet.isEmpty()) {
            builder.append("select  ").append(columnSet.stream().map(column -> "`" + column + "`").collect(Collectors.joining(", "))).append(" from `").append(tableInfo.getTable()).append("` where  ");
            builder.append(primValueMap.keySet().stream().map(column -> "`" + column + "` = @arg(" + column + ")").collect(Collectors.joining(" and ")));
            return session.selectOne(builder.toString(), primValueMap, Map.class);
        }
        return null;
    }

    protected abstract void handle(Command command, TableInfo tableInfo, Map<String, Object> primValueMap, List<AuditColumn> auditColumnList, Session session);

    private boolean isValueChanged(Object oldValue, Object newValue) {
        if (oldValue == null && newValue == null) return false;
        if (oldValue == null || newValue == null) return true;

        if (oldValue instanceof Number && newValue instanceof Number) {
            Number n1 = (Number) oldValue;
            Number n2 = (Number) newValue;
            try {
                return new BigDecimal(n1.toString())
                        .compareTo(new BigDecimal(n2.toString())) != 0;
            } catch (NumberFormatException ignored) {
                return Double.compare(
                        n1.doubleValue(),
                        n2.doubleValue()
                ) != 0;
            }
        }

        if (oldValue.getClass().isArray() && newValue.getClass().isArray()) {
            return !Arrays.deepEquals(new Object[]{oldValue}, new Object[]{newValue});
        }

        if (oldValue instanceof Collection && newValue instanceof Collection) {
            Collection<?> c1 = (Collection<?>) oldValue;
            Collection<?> c2 = (Collection<?>) newValue;
            if (c1.size() != c2.size()) return true;
            Object[] arr1 = c1.toArray();
            Object[] arr2 = c2.toArray();
            return !Arrays.deepEquals(arr1, arr2);
        }
        return !oldValue.equals(newValue);
    }

    /**
     * 一次数据变更所涉及的审计上下文。
     */
    static class AuditColumnList {
        private final TableInfo tableInfo;
        private final Map<String, Object> primValueMap;
        private final List<AuditColumn> auditColumnList;

        public AuditColumnList(TableInfo tableInfo, Map<String, Object> primValueMap, List<AuditColumn> auditColumnList) {
            this.tableInfo = tableInfo;
            this.primValueMap = primValueMap;
            this.auditColumnList = auditColumnList;
        }

        public TableInfo getTableInfo() {
            return tableInfo;
        }

        public Map<String, Object> getPrimValueMap() {
            return primValueMap;
        }

        public List<AuditColumn> getAuditColumnList() {
            return auditColumnList;
        }
    }

    /**
     * 单个数据库列的审计变更，记录列名及变更前后的值。
     */
    public static class AuditColumn {
        private final String column;
        private final Object oldValue;
        private final Object newValue;

        public AuditColumn(String column, Object oldValue, Object newValue) {
            this.column = column;
            this.oldValue = oldValue;
            this.newValue = newValue;
        }

        public String getColumn() {
            return column;
        }

        public Object getOldValue() {
            return oldValue;
        }

        public Object getNewValue() {
            return newValue;
        }
    }
}
