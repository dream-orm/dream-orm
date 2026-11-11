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

雪花 ID 等更复杂的实现，可参考 `dream-orm-hello-springboot3` 模块里的 `SnowFlakeSequence`。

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

## 相关

- [模板操作](/usage/template)
- [表类与视图类](/core/table-view)
- [IService 业务层](/usage/service)
