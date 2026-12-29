package com.dream.system.core.resultsethandler;

import com.dream.system.config.MappedStatement;
import com.dream.system.typehandler.TypeHandlerNotFoundException;
import com.dream.system.typehandler.factory.TypeHandlerFactory;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.util.SystemUtil;
import com.dream.util.exception.DreamRunTimeException;
import com.dream.util.reflect.ReflectUtil;
import com.dream.util.reflection.factory.ObjectFactory;
import com.dream.util.reflection.wrapper.ObjectFactoryWrapper;

import java.lang.reflect.Method;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.*;

/**
 * 简单结果集映射器。
 * 面向标量、Map、Collection 和普通 Bean，不处理嵌套关联关系。
 * 列映射在首次执行后缓存到 {@link MappedStatement} 所属的 MethodInfo，
 * 后续查询直接复用 TypeHandler 与列序号。
 */
public class SimpleResultSetHandler implements ResultSetHandler {
    @Override
    public Object result(ResultSet resultSet, MappedStatement mappedStatement)
            throws SQLException {
        ResultMapping mapping = getMapping(resultSet, mappedStatement);
        ObjectFactory resultFactory =
                mapping.rowObjectFactoryWrapper.newObjectFactory();
        while (resultSet.next()) {
            ObjectFactory colFactory =
                    mapping.colObjectFactoryWrapper.newObjectFactory();
            for (Column column : mapping.columnList) {
                colFactory.set(
                        column.columnLabel,
                        column.getValue(resultSet)
                );
            }
            resultFactory.set(null, colFactory.getObject());
        }
        return resultFactory.getObject();
    }

    protected ResultMapping getMapping(
            ResultSet resultSet,
            MappedStatement mappedStatement
    ) throws SQLException {
        ResultMapping mapping = mappedStatement.get(ResultMapping.class);
        if (mapping != null) {
            return mapping;
        }
        synchronized (mappedStatement.getMethodInfo()) {
            mapping = mappedStatement.get(ResultMapping.class);
            if (mapping == null) {
                mapping = createMapping(resultSet, mappedStatement);
                mappedStatement.set(ResultMapping.class, mapping);
            }
        }
        return mapping;
    }

    protected ResultMapping createMapping(
            ResultSet resultSet,
            MappedStatement mappedStatement
    ) throws SQLException {
        TypeHandlerFactory typeHandlerFactory =
                mappedStatement.getConfiguration().getTypeHandlerFactory();
        ResultSetMetaData metaData = resultSet.getMetaData();
        int columnCount = metaData.getColumnCount();
        List<Column> columnList = new ArrayList<>(columnCount);
        Class<? extends Collection> rowType = mappedStatement.getRowType();
        Class<?> colType = mappedStatement.getColType();
        if (ReflectUtil.isBaseClass(colType)) {
            if (columnCount != 1) {
                throw new DreamRunTimeException(
                        "映射" + mappedStatement.getId()
                                + "失败：返回类型为" + colType.getName()
                                + "时结果集只能有1列，实际为"
                                + columnCount + "列"
                );
            }
            int columnType = metaData.getColumnType(1);
            try {
                TypeHandler typeHandler =
                        typeHandlerFactory.getTypeHandler(
                                colType,
                                columnType
                        );
                columnList.add(
                        new Column(1, typeHandler, null, columnType)
                );
            } catch (TypeHandlerNotFoundException e) {
                throw DreamRunTimeException.of(
                        "映射" + mappedStatement.getId()
                                + "失败：找不到类型"
                                + DreamRunTimeException.className(colType)
                                + "与JDBC类型" + columnType
                                + "的类型转换器",
                        e
                );
            }
        } else if (Map.class.isAssignableFrom(colType)
                || Collection.class.isAssignableFrom(colType)) {
            for (int i = 0; i < columnCount; i++) {
                int columnType = metaData.getColumnType(i + 1);
                String columnLabel = metaData.getColumnLabel(i + 1);
                try {
                    TypeHandler typeHandler =
                            typeHandlerFactory.getTypeHandler(
                                    Object.class,
                                    columnType
                            );
                    columnList.add(
                            new Column(
                                    i + 1,
                                    typeHandler,
                                    columnLabel,
                                    columnType
                            )
                    );
                } catch (TypeHandlerNotFoundException e) {
                    throw DreamRunTimeException.of(
                            "映射" + mappedStatement.getId()
                                    + "失败：字段" + columnLabel
                                    + "找不到JDBC类型" + columnType
                                    + "的类型转换器",
                            e
                    );
                }
            }
        } else {
            Method[] methods = colType.getMethods();
            Map<String, Class> fieldMap = new HashMap<>();
            for (Method method : methods) {
                String name = method.getName();
                if (name.startsWith("set")
                        && method.getParameterCount() == 1) {
                    String fieldName =
                            Character.toLowerCase(name.charAt(3))
                                    + name.substring(4);
                    fieldMap.put(
                            fieldName,
                            method.getParameterTypes()[0]
                    );
                }
            }
            for (int i = 0; i < columnCount; i++) {
                int columnType = metaData.getColumnType(i + 1);
                String columnLabel = metaData.getColumnLabel(i + 1);
                Class type = fieldMap.get(columnLabel);
                if (type == null) {
                    columnLabel =
                            SystemUtil.underlineToCamel(columnLabel);
                    type = fieldMap.get(columnLabel);
                }
                if (type != null) {
                    try {
                        TypeHandler typeHandler =
                                typeHandlerFactory.getTypeHandler(
                                        type,
                                        columnType
                                );
                        columnList.add(
                                new Column(
                                        i + 1,
                                        typeHandler,
                                        columnLabel,
                                        columnType
                                )
                        );
                    } catch (TypeHandlerNotFoundException e) {
                        throw DreamRunTimeException.of(
                                "映射" + mappedStatement.getId()
                                        + "失败：字段" + columnLabel
                                        + "("
                                        + DreamRunTimeException.className(
                                        type
                                ) + ")"
                                        + "找不到JDBC类型"
                                        + columnType
                                        + "的类型转换器",
                                e
                        );
                    }
                }
            }
        }
        return new ResultMapping(
                columnList,
                ObjectFactoryWrapper.wrapper(rowType),
                ObjectFactoryWrapper.wrapper(colType)
        );
    }

    /**
     * 单个简单结果映射的缓存快照。
     */
    private static final class ResultMapping {
        private final List<Column> columnList;
        private final ObjectFactoryWrapper rowObjectFactoryWrapper;
        private final ObjectFactoryWrapper colObjectFactoryWrapper;

        private ResultMapping(
                List<Column> columnList,
                ObjectFactoryWrapper rowObjectFactoryWrapper,
                ObjectFactoryWrapper colObjectFactoryWrapper
        ) {
            this.columnList = columnList;
            this.rowObjectFactoryWrapper = rowObjectFactoryWrapper;
            this.colObjectFactoryWrapper = colObjectFactoryWrapper;
        }
    }

    private static final class Column {
        private final int index;
        private final TypeHandler typeHandler;
        private final String columnLabel;
        private final int jdbcType;

        private Column(
                int index,
                TypeHandler typeHandler,
                String columnLabel,
                int jdbcType
        ) {
            this.index = index;
            this.typeHandler = typeHandler;
            this.columnLabel = columnLabel;
            this.jdbcType = jdbcType;
        }

        private Object getValue(ResultSet resultSet) {
            try {
                return typeHandler.getResult(
                        resultSet,
                        index,
                        jdbcType
                );
            } catch (SQLException e) {
                throw DreamRunTimeException.of(
                        "读取字段" + columnLabel + "失败",
                        e
                );
            }
        }
    }
}
