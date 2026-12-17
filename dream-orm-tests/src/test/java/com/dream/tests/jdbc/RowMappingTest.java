package com.dream.tests.jdbc;

import com.dream.jdbc.row.BeanPropertyRowMapping;
import com.dream.jdbc.row.ColumnMapRowMapping;
import com.dream.jdbc.row.SingleColumnRowMapping;
import com.dream.system.annotation.Column;
import com.dream.system.annotation.Id;
import com.dream.system.annotation.Table;
import com.dream.system.config.Configuration;
import com.dream.system.table.factory.DefaultTableFactory;
import com.dream.system.typehandler.factory.DefaultTypeHandlerFactory;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Types;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class RowMappingTest {

    @Test
    void mapsColumnsIntoALinkedMapInMetadataOrder() throws Exception {
        ColumnMapRowMapping mapping = new ColumnMapRowMapping();
        Metadata metadata = metadata(
                column("first_name", Types.VARCHAR, ""),
                column("age", Types.INTEGER, "")
        );
        mapping.init(metadata.proxy(), configuration(new DefaultTableFactory()));

        Map<String, Object> row = mapping.mapTow(resultSet(metadata.types, "dream", 42));

        assertEquals(Arrays.asList("first_name", "age"), new ArrayList<>(row.keySet()));
        assertEquals("dream", row.get("first_name"));
        assertEquals(42, row.get("age"));
    }

    @Test
    void mapsASingleScalarAndRejectsMultiColumnQueries() throws Exception {
        Configuration configuration = configuration(new DefaultTableFactory());
        Metadata one = metadata(column("count", Types.INTEGER, ""));
        SingleColumnRowMapping<Integer> mapping = new SingleColumnRowMapping<>(Integer.class);
        mapping.init(one.proxy(), configuration);

        assertEquals(Integer.valueOf(42), mapping.mapTow(resultSet(one.types, 42)));

        SingleColumnRowMapping<Integer> invalid = new SingleColumnRowMapping<>(Integer.class);
        Metadata two = metadata(
                column("one", Types.INTEGER, ""),
                column("two", Types.INTEGER, "")
        );
        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> invalid.init(two.proxy(), configuration)
        );
        assertEquals("查询字段个数必须为一个", exception.getMessage());
    }

    @Test
    void mapsSnakeCaseLabelsToBeanSettersWhenNoTableMetadataExists() throws Exception {
        BeanPropertyRowMapping<Bean> mapping = new BeanPropertyRowMapping<>(Bean.class);
        Metadata metadata = metadata(
                column("display_name", Types.VARCHAR, ""),
                column("age", Types.INTEGER, "")
        );
        mapping.init(metadata.proxy(), configuration(new DefaultTableFactory()));

        Bean bean = mapping.mapTow(resultSet(metadata.types, "dream", 7));

        assertEquals("dream", bean.getDisplayName());
        assertEquals(7, bean.getAge());
    }

    @Test
    void usesRegisteredTableMetadataBeforeLabelConventions() throws Exception {
        DefaultTableFactory tableFactory = new DefaultTableFactory();
        tableFactory.addTableInfo(Bean.class);
        BeanPropertyRowMapping<Bean> mapping = new BeanPropertyRowMapping<>(Bean.class);
        Metadata metadata = metadata(
                column("display_name", Types.VARCHAR, "user_account"),
                column("AGE", Types.INTEGER, "user_account")
        );
        mapping.init(metadata.proxy(), configuration(tableFactory));

        Bean bean = mapping.mapTow(resultSet(metadata.types, "metadata-mapped", 9));

        assertEquals("metadata-mapped", bean.getDisplayName());
        assertEquals(9, bean.getAge());
    }

    @Test
    void reportsUnknownBeanSettersAndMissingConstructors() throws Exception {
        BeanPropertyRowMapping<Bean> mapping = new BeanPropertyRowMapping<>(Bean.class);
        Metadata metadata = metadata(column("unknown", Types.VARCHAR, ""));
        DreamRunTimeException missingSetter = assertThrows(
                DreamRunTimeException.class,
                () -> mapping.init(metadata.proxy(), configuration(new DefaultTableFactory()))
        );
        assertEquals("属性unknown，没有setter方法", missingSetter.getMessage());

        DreamRunTimeException missingConstructor = assertThrows(
                DreamRunTimeException.class,
                () -> new BeanPropertyRowMapping<>(NoDefaultConstructor.class)
        );
        assertTrue(missingConstructor.getMessage().contains("无参构造方法失败"));
    }

    @Test
    void reportsMissingTypeHandlersWithTheMappedColumnName() throws Exception {
        BeanPropertyRowMapping<SpecialValueBean> mapping = new BeanPropertyRowMapping<>(SpecialValueBean.class);
        Metadata metadata = metadata(column("value", Types.OTHER, ""));

        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> mapping.init(metadata.proxy(), configuration(new DefaultTableFactory()))
        );

        assertTrue(exception.getMessage().contains("映射字段value失败"));
    }

    private Configuration configuration(DefaultTableFactory tableFactory) {
        Configuration configuration = new Configuration();
        configuration.setTableFactory(tableFactory);
        configuration.setTypeHandlerFactory(new DefaultTypeHandlerFactory());
        return configuration;
    }

    private Metadata metadata(ColumnDefinition... columns) {
        return new Metadata(Arrays.asList(columns));
    }

    private ColumnDefinition column(String label, int type, String tableName) {
        return new ColumnDefinition(label, type, tableName);
    }

    private ResultSet resultSet(List<Integer> types, final Object... values) {
        Map<Integer, Object> byIndex = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i++) {
            byIndex.put(i + 1, values[i]);
        }
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class[]{ResultSet.class},
                (proxy, method, args) -> {
                    if ("wasNull".equals(method.getName())) {
                        return false;
                    }
                    if ("getObject".equals(method.getName()) && args[0] instanceof Integer) {
                        return byIndex.get(args[0]);
                    }
                    if (method.getName().startsWith("get") && args[0] instanceof Integer) {
                        return byIndex.get(args[0]);
                    }
                    return primitiveDefault(method.getReturnType());
                }
        );
    }

    private Object primitiveDefault(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }

    private static class Metadata {
        private final List<ColumnDefinition> columns;
        private final List<Integer> types = new ArrayList<>();

        private Metadata(List<ColumnDefinition> columns) {
            this.columns = columns;
            for (ColumnDefinition column : columns) {
                types.add(column.type);
            }
        }

        ResultSetMetaData proxy() {
            return (ResultSetMetaData) Proxy.newProxyInstance(
                    ResultSetMetaData.class.getClassLoader(),
                    new Class[]{ResultSetMetaData.class},
                    (proxy, method, args) -> {
                        if ("getColumnCount".equals(method.getName())) {
                            return columns.size();
                        }
                        int index = (Integer) args[0] - 1;
                        if ("getColumnType".equals(method.getName())) {
                            return columns.get(index).type;
                        }
                        if ("getColumnLabel".equals(method.getName())) {
                            return columns.get(index).label;
                        }
                        if ("getColumnName".equals(method.getName())) {
                            return columns.get(index).label;
                        }
                        if ("getTableName".equals(method.getName())) {
                            return columns.get(index).tableName;
                        }
                        return null;
                    }
            );
        }
    }

    private static class ColumnDefinition {
        private final String label;
        private final int type;
        private final String tableName;

        private ColumnDefinition(String label, int type, String tableName) {
            this.label = label;
            this.type = type;
            this.tableName = tableName;
        }
    }

    @Table("user_account")
    public static class Bean {
        @Id
        private long id;

        @Column("display_name")
        private String displayName;

        @Column("AGE")
        private int age;

        public Bean() {
        }

        public long getId() {
            return id;
        }

        public void setId(long id) {
            this.id = id;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }

        public int getAge() {
            return age;
        }

        public void setAge(int age) {
            this.age = age;
        }
    }

    public static class NoDefaultConstructor {
        public NoDefaultConstructor(String ignored) {
        }
    }

    public static class SpecialValueBean {
        public void setValue(SpecialValue value) {
        }
    }

    public static class SpecialValue {
    }
}
