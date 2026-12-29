---
description: "@Id 多主键、Sequence 接口与五种实现、自定义主键策略、insert 与 insertFetchKey 的区别。"
---

# 主键与主键策略

## 声明主键

```java
@Table("account")
public class Account {
    @Id
    @Column("id")
    private Integer id;
}
```

`@Id` 标注在字段上，**可以标注多个**，形成复合主键。`DefaultTableFactory` 会把所有带 `@Id` 的列收进 `TableInfo` 的主键列表。

## Sequence 接口

主键生成策略由 `com.dream.template.sequence.Sequence` 决定：

```java
public interface Sequence {
    boolean isAutoIncrement(TableInfo tableInfo);
    void sequence(TableInfo tableInfo, MappedStatement mappedStatement, Object result);
}
```

内置实现：

| 类 | 说明 |
| --- | --- |
| `AutoIncrementSequence` | 数据库自增，`isAutoIncrement` 恒为 `true`，执行后由 JDBC 回填主键。**starter 默认注册** |
| `AbstractSequence` | 自定义生成的抽象基类，只需覆写 `protected Object sequence(ColumnInfo)` |
| `FetchKeySequence` | 包装自定义策略，并把生成的主键回写到入参对象 |
| `NoFetchKeySequence` | 包装自定义策略，但不回写主键 |
| `BatchSequence` | 批量插入时逐条生成主键 |

后三者实现 `SequenceWrapper`（`extends Sequence`，带 `default String[] columnNames(TableInfo)`）。`DefaultTemplateMapper` 构造时把注册的 `Sequence` 分别包装成 `NoFetchKeySequence`（`insert`）、`FetchKeySequence`（`insertFetchKey`）、`BatchSequence`（`batchInsert`）。

## 自定义策略

覆写自动装配的 `Sequence` Bean 即可（starter 的 `sequence()` 带 `@ConditionalOnMissingBean`）：

```java
import com.dream.system.table.ColumnInfo;
import com.dream.template.sequence.AbstractSequence;
import com.dream.template.sequence.Sequence;

@Bean
public Sequence sequence() {
    return new AbstractSequence() {
        @Override
        protected Object sequence(ColumnInfo columnInfo) {
            return String.valueOf(System.currentTimeMillis()).hashCode();
        }
    };
}
```

雪花 ID、UUID 或数据库序列等更复杂的策略，可以继续继承 `AbstractSequence`，并在 `sequence(ColumnInfo)` 中返回生成值。

::: tip
`AbstractSequence` 是**抽象类**（不是接口），`sequence(ColumnInfo)` 是 `protected` 方法。项目编译目标为 JDK 8，示例请用 `Arrays.asList(...)` 而非 `List.of(...)`。
:::

## insert 与 insertFetchKey

| 方法 | 返回 | 行为 |
| --- | --- | --- |
| `int insert(Object view)` | 影响行数 | 走 `NoFetchKeySequence`，不回填主键 |
| `Object insertFetchKey(Object view)` | 主键值 | 走 `FetchKeySequence`，把生成的主键写回入参对象 |

```java
AccountView view = new AccountView();
view.setName("moxa");

templateMapper.insert(view);           // 只插入
Object id = templateMapper.insertFetchKey(view);  // 插入并回填 view.id
```

`InsertMapper` 会根据 `sequence.isAutoIncrement(tableInfo)` 决定把 `SequenceAction` 挂在执行前（`InitAction`，自定义主键）还是执行后（`DestroyAction`，取自增主键）。

## 复合主键与 Sequence

`AbstractSequence` 会遍历 `TableInfo.primKeys`：

- 某个主键属性已经有值时，保留原值；
- 属性为 null 时，调用 `sequence(ColumnInfo)`；
- 返回非 null 时写入对应绑定参数。

例如 `account_role(account_id, role_id)`：

```java
AccountRole view = new AccountRole();
view.setAccountId(100L); // 这个主键保留
view.setRoleId(null);    // 仅为这个主键生成
templateMapper.insertFetchKey(view);
```

是否应该为复合主键自动生成，需要由业务 Sequence 决定。多数复合主键使用业务值，允许全部由调用方传入，此时返回 null 即可。

## 自定义 UUID 主键

```java
public class UuidSequence extends AbstractSequence {
    @Override
    protected Object sequence(ColumnInfo columnInfo) {
        Class<?> type = columnInfo.getField().getType();
        UUID uuid = UUID.randomUUID();
        if (type == UUID.class) {
            return uuid;
        }
        if (type == String.class) {
            return uuid.toString();
        }
        throw new DreamRunTimeException(
                "UUID序列不支持字段类型" + type.getName()
        );
    }
}
```

注册：

```java
@Bean
public Sequence sequence() {
    return new UuidSequence();
}
```

注意事项：

- Sequence 实例会被多个请求复用，自定义实现必须线程安全；
- `sequence(ColumnInfo)` 不应有任何持久化副作用；
- 返回值必须能由对应字段的 TypeHandler 写入；
- 主键类型是 `String` 时不要把 `UUID` 直接返回。

## 自增回填

`AutoIncrementSequence` 本身不生成主键，主要声明：

```java
boolean isAutoIncrement(TableInfo tableInfo) {
    return true;
}
```

`FetchKeySequence` 会把表的主键列交给 JDBC 的 generated keys 机制，并在执行完成后把结果写回入参对象：

```java
AccountEditView view = new AccountEditView();
Object generated = templateMapper.insertFetchKey(view);
```

要求：

- JDBC 驱动支持 generated keys；
- 数据库列确实是自增或设置了默认生成值；
- 实际返回值数量和类型与主键列匹配。

## 批量和非回填

包装关系：

```text
insert             -> NoFetchKeySequence
insertFetchKey     -> FetchKeySequence
batchInsert        -> BatchSequence
```

重要行为：

- `insert` 即使序列生成值，也不负责把生成结果写回对象；
- `insertFetchKey` 会写回对象并返回主键；
- `batchInsert` 对非自增策略会逐条执行 Sequence，但返回结果不是单条主键回填接口；
- 需要批量获取主键时，应在批量插入后按业务键重新查询，或使用数据库原生 SQL。

## 常见问题

### 插入后主键一直为 null

检查：

- 是否调用了 `insertFetchKey` 而不是 `insert`；
- 主键字段是否正确标注 `@Id` 和 `@Column`；
- 数据库列是否真的支持自增或生成键；
- 自定义 Sequence 的返回值是否被字段 TypeHandler 支持。

### 自定义 Sequence 没有执行

检查：

- `isAutoIncrement()` 是否仍返回 true；
- 表的主键属性是否已经传入非 null 值；
- 是否注册了多个 `Sequence` Bean；
- 批量方法是否使用了 `BatchSequence` 包装流程。

### 复合主键更新或删除报错

模板按全部主键列生成条件。传入对象必须完整包含每个主键值；缺失主键会生成错误的等值条件。

## 相关

- [模板操作](/usage/template)
- [表类与视图类](/core/table-view)
- [IService 业务层](/usage/service)
