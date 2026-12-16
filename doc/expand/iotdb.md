---
description: "Apache IoTDB 2.0 表模型方言 ToIoTDB 的配置、实体映射、SQL 翻译范围与限制。"
---

# Apache IoTDB 表模型

`ToIoTDB` 方言将 dream-orm 的 MySQL 风格 SQL 翻译为 Apache IoTDB 2.0 表模型（table model）SQL。本文档基于 IoTDB 2.0.10 服务端、2.0.10 JDBC 驱动和 JDK 8 验证。

## 配置

IoTDB 表模型与树模型共用 `jdbc:iotdb:` 协议，表模型必须在 JDBC URL 中指定 `sql_dialect=table`。驱动由应用自行引入，dream-orm 不包含 IoTDB JDBC 驱动。

```yaml
spring:
  datasource:
    driver-class-name: org.apache.iotdb.jdbc.IoTDBDriver
    url: jdbc:iotdb://127.0.0.1:6667/iotdb_demo?sql_dialect=table
    username: root
    password: root

dream:
  toSQL: com.dream.antlr.sql.ToIoTDB
```

也可以通过 Bean 配置方言：

```java
@Bean
public ToSQL toSQL() {
    return new ToIoTDB();
}
```

IoTDB JDBC 驱动的 `ResultSetMetaData` 会把列标签作为表名返回，默认的 `DefaultResultSetHandler` 无法据此关联实体字段，模板查询会得到字段为空的对象。请改用 `SimpleResultSetHandler`：

```java
@Bean
public ResultSetHandler resultSetHandler() {
    return new SimpleResultSetHandler();
}
```

`FlexMapper` 默认已经使用 `SimpleResultSetHandler`，无需额外配置。

> 较新版本的 IoTDB JDBC 驱动可能要求更高的 JDK 版本，请以 IoTDB 官方说明为准。

## 建表与实体

IoTDB 表模型需要先建表，`INSERT` 不会自动建表：

```sql
CREATE DATABASE iotdb_demo;

CREATE TABLE iotdb_demo.meters (
    time TIMESTAMP TIME,
    device_id STRING TAG,
    model STRING ATTRIBUTE,
    temperature FLOAT FIELD
);
```

```java
@Table("meters")
public class Meters {
    @Id
    @Column("time")
    private Timestamp ts;
    @Id
    @Column("device_id")
    private String deviceId;
    @Column("model")
    private String model;
    @Column("temperature")
    private Float temperature;

    // getter/setter
}
```

- `@Table` 中只写表名，数据库由 JDBC URL 指定，不要在表名中拼接数据库前缀。
- 映射到 `time` 列的 Java 属性不要直接命名为 `time`。dream-orm 使用属性名生成参数占位，`time` 会被识别为 SQL 关键字；建议使用 `ts` 并通过 `@Column("time")` 映射。
- IoTDB 表模型没有关系型主键，同一 TAG 组合加时间戳确定一行。使用 `selectById` 按主键查询时，`@Id` 应覆盖 `time` 和全部 TAG 列。
- time 列和业务列都由应用显式赋值。IoTDB 没有自增主键，也不会回填主键。

## 使用示例

### 模板操作

```java
@Autowired
private TemplateMapper templateMapper;

Meters meters = new Meters();
meters.setTs(new Timestamp(System.currentTimeMillis()));
meters.setDeviceId("d1");
meters.setModel("A");
meters.setTemperature(1.5f);
templateMapper.insert(meters);

Meters key = new Meters();
key.setTs(meters.getTs());
key.setDeviceId("d1");
Meters row = templateMapper.selectById(Meters.class, key);
```

### 链式操作

```java
QueryDef query = select(
        col("time").as("ts"),
        col("device_id").as("deviceId"),
        col("model").as("model"),
        col("temperature").as("temperature"))
        .from(table("meters"))
        .where(col("device_id").eq("d1"));

List<Meters> rows = flexMapper.selectList(query, Meters.class);
```

`FlexMapper` 的 `SELECT *` 返回数据库列名，实体属性与列名不一致时请显式使用 `as` 别名。

## SQL 翻译范围

- 输入 SQL 使用 MySQL 写法：反引号表示标识符，单引号表示字符串。
- 标识符由反引号改为双引号，并转义标识符中的双引号。
- 分页支持 MySQL 的 `LIMIT n`、`LIMIT offset,count`、`LIMIT count OFFSET offset`，统一翻译为 IoTDB 的 `LIMIT n` 和 `OFFSET offset LIMIT count`。分页参数请使用框架的命名参数或 `Page` 接口，框架会按翻译后的 SQL 顺序绑定；不要复制翻译结果后按原 MySQL 参数顺序手工绑定位置参数。
- `INSERT IGNORE` 和 `REPLACE INTO` 没有等价的 IoTDB 语义，方言会直接拒绝并抛出异常，请使用普通 `INSERT`。IoTDB 对相同 TAG 和时间戳的重复写入是覆盖语义。
- 函数别名转换：`IFNULL` → `COALESCE`、`CHAR_LENGTH` → `LENGTH`、`LCASE` → `LOWER`、`UCASE` → `UPPER`、`SUBSTR` → `SUBSTRING`、`INSTR` → `STRPOS`。
- 其余函数按原名输出，需使用 IoTDB 已支持的函数；`GROUP_CONCAT`、`DATE_FORMAT`、`STR_TO_DATE`、`DATE_ADD`、`DATE_SUB`、`RAND` 等 MySQL 专有函数没有做转换。IoTDB 对聚合函数和 `COALESCE` 等还要求参数类型一致。

## 限制

- 仅支持 IoTDB 2.0 表模型，不支持树模型、时间窗口函数和 IoTDB 专有语法。复杂查询请使用 `JdbcMapper` 或原生 JDBC 执行原始 SQL。
- 不提供 DDL 生成，表结构需提前创建。
- IoTDB 表模型没有多语句事务和行级锁，`FOR UPDATE` 不受支持。
- `UPDATE` 只支持 ATTRIBUTE 列，且条件只能使用 TAG/ATTRIBUTE 列。`TemplateMapper.updateById` 会写入 FIELD 列并按主键（包含 time）过滤，不适用于 IoTDB，请使用 `JdbcMapper` 或原生 JDBC 执行显式 SQL 更新属性。
- IoTDB 的 `DELETE` 条件不接受带表名前缀的列名，`TemplateMapper.deleteById` 等按主键生成的 SQL 不适用于 IoTDB，请使用 `JdbcMapper` 或原生 JDBC 执行显式 SQL。若按主键删除，条件需包含 time 和全部 TAG 列，避免跨设备删除。
- IoTDB JDBC 的写入返回值不能可靠表示影响行数，请以查询结果为准。
