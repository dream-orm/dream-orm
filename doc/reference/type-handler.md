---
description: "dream-orm TypeHandler 内置类型映射、NULL 绑定、日期精度、数组编码与自定义工厂。"
---

# 类型处理器

`TypeHandler` 负责在 Java 类型与 JDBC 参数/结果之间转换。框架通过 `TypeHandlerFactory` 按 **Java 类型 + `jdbcType`** 选择处理器，而不是读取 `@Column.typeHandler`。

```java
@Column("amount")
private BigDecimal amount;

@Column(value = "created_at", jdbcType = Types.TIMESTAMP)
private LocalDateTime createdAt;
```

`@Column.jdbcType` 默认是 `Types.NULL`。当注解未指定类型时，查询结果会使用 `ResultSetMetaData` 返回的 JDBC 类型；写入时使用表字段上配置的类型。

## 内置类型

| Java 类型 | 默认 JDBC 类型 | 说明 |
| --- | --- | --- |
| `String` | `VARCHAR` | 使用 `setString/getString` |
| `char` / `Character` | `CHAR` | 读取首个字符，空白值返回 `null` |
| `Boolean` / `boolean` | `BOOLEAN` | 兼容常见库的 `BIT`、`TINYINT`、`INTEGER` 映射 |
| `Byte`、`Short`、`Integer`、`Long` | 对应整数类型 | 读取时通过 `wasNull()` 还原 `null` |
| `Float`、`Double` | `FLOAT` / `DOUBLE` | 使用 JDBC 浮点方法 |
| `BigDecimal` | `DECIMAL` | 保持精度 |
| `BigInteger` | `NUMERIC` | 要求数据库值可无损转换为整数 |
| `byte[]` | `BLOB` | 二进制字节数组 |
| `Byte[]` | `BLOB` | 转换为 `byte[]`，元素不能为 `null` |
| `InputStream` | `BLOB` | 返回二进制流 |
| `Clob` / `NClob` | `CLOB` / `NCLOB` | 直接读写 JDBC 大文本对象，使用后由调用方释放 |
| `java.sql.Date` | `DATE` | 使用 `setDate/getDate` |
| `java.sql.Time` | `TIME` | 使用 `setTime/getTime` |
| `java.sql.Timestamp` | `TIMESTAMP` | 保留时间戳 |
| `java.util.Date` | `DATE` 或 `TIMESTAMP` | 根据实际 `jdbcType` 选择日期或时间戳 JDBC 方法 |
| `LocalDate` | `DATE` | 对应 JDBC `Date` |
| `LocalTime` | `TIME` | 对应 JDBC `Time` |
| `LocalDateTime` | `TIMESTAMP` | `jdbcType=DATE` 时按日期读写，否则按时间戳读写 |
| `Instant` | `TIMESTAMP` | 使用 `Timestamp` 转换 |
| `OffsetDateTime` | `TIMESTAMP_WITH_TIMEZONE` | `jdbcType=TIMESTAMP/DATE` 时退化为无时区时间戳或日期 |
| `ZonedDateTime` | `TIMESTAMP_WITH_TIMEZONE` | JDBC 只保证偏移量，不保证完整 ZoneId 往返 |
| `OffsetTime` | `TIME_WITH_TIMEZONE` | 时间带偏移量 |
| `UUID` | `OTHER` | 也兼容字符列，读取时可解析 UUID 字符串 |
| `YearMonth` | `VARCHAR` 或 `DATE` | 字符列使用 `yyyy-MM`，日期列使用当月第一天 |
| `String[]` | `VARCHAR` | 文本编码数组 |
| `Long[]` | `VARCHAR` | 文本编码数组，允许 `null` 元素 |
| `Enum` | `VARCHAR` | 按枚举常量名读写，忽略首尾空白 |
| 其他 `Object` | `OTHER` | 按 JDBC 原始对象返回 |

## NULL 参数

`BaseTypeHandler.setParam()` 的规则是：

1. 非 `null` 值交给具体处理器的 `setParameter()`。
2. `null` 值调用 `PreparedStatement.setNull(index, jdbcType)`。
3. 当传入的 `jdbcType` 是 `Types.NULL` 时，改用处理器自己的默认 JDBC 类型。

处理器默认类型包括：`String -> VARCHAR`、`Integer -> INTEGER`、`BigInteger -> NUMERIC`、`LocalDateTime -> TIMESTAMP`、`OffsetDateTime -> TIMESTAMP_WITH_TIMEZONE`、`byte[] -> BLOB` 等。

## 日期与时间

日期处理器根据 `jdbcType` 选择 JDBC 方法：

- `Types.DATE`：`setDate/getDate`
- `Types.TIME`：`setTime/getTime`
- `Types.TIMESTAMP`：`setTimestamp/getTimestamp`
- `Types.TIMESTAMP_WITH_TIMEZONE` / `Types.TIME_WITH_TIMEZONE`：`setObject/getObject`

`java.util.Date` 与 `LocalDateTime` 同时覆盖日期和时间戳场景。`OffsetDateTime` / `ZonedDateTime` 在目标列没有时区类型时会退化为 `Timestamp`，此时原始偏移量或时区不能保证保留，生产环境应尽量使用带时区的 JDBC 类型。

## 数组编码

普通 `String[]` / `Long[]` 仍使用兼容旧版本的逗号分隔文本：

```text
alpha,beta
1,2,3
```

以下场景无法由普通逗号分隔格式无损表达，因此使用带 `@dream-json:` 前缀的 JSON 数组：

- 数组为空
- 元素包含逗号
- 元素为 `null`、空字符串或纯空白
- 文本可能被误判为 JSON

```text
@dream-json:["a,b",null,"","中文"]
@dream-json:[1,null,-2]
@dream-json:[]
```

旧数据没有该前缀时继续按历史逗号格式读取，不影响已有字段。

## 自定义类型处理器

继承 `BaseTypeHandler<T>`，并实现 `TypeHandlerWrapper`：

```java
public class MoneyTypeHandler extends BaseTypeHandler<Money> {
    @Override
    public void setParameter(
            PreparedStatement ps,
            int index,
            Money parameter,
            int jdbcType
    ) throws SQLException {
        ps.setBigDecimal(index, parameter.toBigDecimal());
    }

    @Override
    public Money getResult(ResultSet rs, int index, int jdbcType)
            throws SQLException {
        BigDecimal value = rs.getBigDecimal(index);
        return value == null ? null : Money.of(value);
    }

    @Override
    public Money getResult(ResultSet rs, String column, int jdbcType)
            throws SQLException {
        BigDecimal value = rs.getBigDecimal(column);
        return value == null ? null : Money.of(value);
    }

    @Override
    protected int getNullType() {
        return Types.DECIMAL;
    }
}
```

注册自定义工厂：

```java
public class MyTypeHandlerFactory extends DefaultTypeHandlerFactory {
    public MyTypeHandlerFactory() {
        wrappers(new MoneyTypeHandlerWrapper());
    }
}
```

后注册的 wrapper 会覆盖相同 `javaType + jdbcType` 的默认映射。然后在 `Configuration` 中注入自定义工厂，或通过 `@Bean` 提供 `TypeHandlerFactory`。

## 相关

- [字段映射规则](/core/mapping)
- [表与视图注解](/reference/annotations-model)
- [表类与视图类](/core/table-view)
- [配置项总表](/reference/config)
