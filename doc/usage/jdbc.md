---
description: "JdbcMapper 完整教程：模块注册、原始 SQL、参数绑定、RowMapping、批量、表化 CRUD、事务与能力边界。"
---

# 不翻译的原始 SQL

`JdbcMapper` 绕过 SQL 解析、方言翻译和插件注入，把 SQL 原样交给 JDBC 执行。

适合：

- 数据库专属语法；
- 方言暂不支持的 SQL；
- 存储过程或特殊驱动能力；
- 希望直接控制 PreparedStatement。

不适合：

- 需要自动跨数据库翻译；
- 需要租户、权限、逻辑删除自动注入；
- 需要模板校验、填充和主键策略。

## 1. 引入模块

`dream-orm-jdbc` 不在 starter 的传递依赖中，starter 也不会自动注册 `JdbcMapper` Bean。

```xml
<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-jdbc</artifactId>
    <version>1.5.0</version>
</dependency>
```

手动注册：

```java
@Bean
public JdbcMapper jdbcMapper(SessionTemplate sessionTemplate) {
    return new DefaultJdbcMapper(sessionTemplate);
}
```

也可以直接创建：

```java
JdbcMapper jdbcMapper = new DefaultJdbcMapper(session);
```

`DefaultJdbcMapper` 从 `session.getConfiguration()` 获取：

- `TableFactory`
- `TypeHandlerFactory`
- 会话执行器链

## 2. 执行边界

会生效：

- 会话
- 事务
- 监听器
- 会话/二级缓存执行器
- TypeHandler
- `TableFactory` 元数据

不会生效：

- SQL AST 解析
- 方言翻译
- 多租户注入
- 数据权限注入
- 逻辑删除改写
- 动态表名
- 乐观锁
- 模板校验和 Wrapper
- Sequence 主键策略

原始 SQL 必须使用目标数据库实际支持的语法。

## 3. 参数绑定

### 3.1 位置参数

```java
int rows = jdbcMapper.execute(
        "update account set name=? where id=?",
        "Alice",
        100L
);
```

`Object... args` 由 `JdbcStatementSetter` 按位置绑定：

1. 根据参数运行时类型寻找 `TypeHandler`；
2. null 使用 `Types.NULL`；
3. 找不到类型转换器时抛出明确异常。

### 3.2 StatementSetter

需要控制 JDBC 类型、流、时间、数组等信息时，使用 `StatementSetter`：

```java
StatementSetter setter = (ps, mappedStatement) -> {
    ps.setString(1, "Alice");
    ps.setTimestamp(
            2,
            Timestamp.valueOf(LocalDateTime.now())
    );
    ps.setLong(3, 100L);
};

int rows = jdbcMapper.execute(
        "update account set name=?, updated_at=? where id=?",
        setter
);
```

接口签名：

```java
void setter(
        PreparedStatement ps,
        MappedStatement mappedStatement
) throws SQLException;
```

`StatementSetter` 同时用于：

- `execute`
- `batchExecute`
- `queryForList`
- `queryForObject`

## 4. 执行增删改

### 4.1 单条

```java
int rows = jdbcMapper.execute(
        "insert into account(name,age) values(?,?)",
        "Alice",
        28
);
```

返回 JDBC 影响行数。

### 4.2 批量

```java
List<Account> rows = Arrays.asList(
        new Account("Alice", 28),
        new Account("Bob", 35)
);

List<Object> result = jdbcMapper.batchExecute(
        "insert into account(name,age) values(?,?)",
        rows,
        (ps, mappedStatement) -> {
            Account account = mappedStatement.getArg();
            ps.setString(1, account.getName());
            ps.setInt(2, account.getAge());
        }
);
```

指定批大小：

```java
List<Object> result = jdbcMapper.batchExecute(
        sql,
        rows,
        setter,
        500
);
```

不指定时默认批大小为 1000。

## 5. 原始 SQL 查询

### 5.1 标量

```java
Long count = jdbcMapper.queryForObject(
        "select count(*) from account where status=?",
        Long.class,
        1
);
```

标量查询只允许结果集包含一列。

### 5.2 Bean

```java
Account account = jdbcMapper.queryForObject(
        "select id,name,age from account where id=?",
        Account.class,
        100L
);
```

### 5.3 Map

```java
Map<String, Object> map = jdbcMapper.queryForObject(
        "select id,name,age from account where id=?",
        Map.class,
        100L
);
```

### 5.4 集合

```java
List<Account> accounts = jdbcMapper.queryForList(
        "select id,name,age from account where age>=?",
        Account.class,
        18
);
```

### 5.5 空结果与多行

`queryForObject`：

```java
public <T> T queryForObject(...) {
    return getOne(queryForList(...));
}
```

语义：

- 0 行：返回 null；
- 1 行：返回对象；
- 多行：抛出 `DreamRunTimeException("数据存在多条")`。

## 6. RowMapping

查询类型不是标量、Map 或普通 Bean 时，提供自定义 `RowMapping`。

接口：

```java
public interface RowMapping<T> {
    default void init(
            ResultSetMetaData metaData,
            Configuration configuration
    ) throws SQLException {
    }

    T mapTow(ResultSet resultSet) throws SQLException;
}
```

注意：现有接口方法名是 `mapTow`，不是 `mapTo`。

内置实现：

| 实现 | 适用类型 |
| --- | --- |
| `SingleColumnRowMapping<T>` | 基础类型、单列 |
| `BeanPropertyRowMapping<T>` | 普通 Bean |
| `ColumnMapRowMapping` | `Map<String, Object>` |

按类型使用：

```java
List<Account> rows = jdbcMapper.queryForList(
        "select id,name,age from account",
        Account.class
);
```

使用自定义映射：

```java
RowMapping<AccountSummary> mapping =
        new RowMapping<AccountSummary>() {
            @Override
            public void init(
                    ResultSetMetaData metaData,
                    Configuration configuration
            ) {
                // 预计算列索引
            }

            @Override
            public AccountSummary mapTow(ResultSet rs)
                    throws SQLException {
                return new AccountSummary(
                        rs.getLong(1),
                        rs.getString(2)
                );
            }
        };

List<AccountSummary> rows = jdbcMapper.queryForList(
        "select id,name from account",
        mapping
);
```

## 7. Bean 映射规则

`BeanPropertyRowMapping` 要求目标类有可访问的无参构造器。

映射步骤：

1. 读取结果集列标签和表名；
2. 如果表名在 `TableFactory` 中，按 `TableInfo` 的列元数据找属性名；
3. 找不到表元数据时，按原始列标签找 setter；
4. 仍未找到时，将下划线列名转为驼峰后找 setter；
5. 按字段类型与 JDBC 类型选择 `TypeHandler`。

示例：

```text
数据库列 display_name
   ↓
TableInfo 映射属性 displayName
   ↓
setDisplayName(...)
```

没有表元数据时：

```text
display_name
   ↓ underlineToCamel
displayName
   ↓
setDisplayName(...)
```

## 8. 自动单表 SQL

### 8.1 selectList

```java
List<Account> rows = jdbcMapper.selectList(
        Account.class,
        "age>=? and status=?",
        18,
        1
);
```

等价 SQL：

```sql
select id,name,age from account where age>=? and status=?
```

规则：

- `type` 必须能解析表名；
- 使用 `TableInfo` 推导映射字段；
- `whereSql` 直接追加到 `where` 后；
- 值为 JDBC 参数；
- `whereSql` 为 null 时查询全部字段和全部行。

::: danger 不要拼接外部 SQL 片段

`whereSql` 只能放开发者控制的固定结构：

```java
jdbcMapper.selectList(Account.class, "name=?", name)
```

不要把整个前端参数直接拼进 `whereSql`。

:::

### 8.2 selectOne

```java
Account account = jdbcMapper.selectOne(
        Account.class,
        "id=?",
        100L
);
```

超过一行时会抛出“数据存在多条”。

### 8.3 insert

```java
int rows = jdbcMapper.insert(account);
```

行为：

- 只插入值非 null 的表字段；
- 不执行 `@Wrap`；
- 不执行校验；
- 不使用 `Sequence`；
- 不回填生成主键；
- 没有任何非空字段时返回 0。

需要完整模板能力时使用 `TemplateMapper`，不要依赖 `JdbcMapper.insert`。

### 8.4 updateById

```java
int rows = jdbcMapper.updateById(account);
```

行为：

- 只支持单主键；
- 复合主键会抛异常；
- 更新所有非主键列；
- null 也会写入数据库。

### 8.5 updateNonNullById

```java
int rows = jdbcMapper.updateNonNullById(account);
```

行为：

- 只更新非 null 的非主键列；
- 至少需要一个非空更新字段，否则会生成不完整的 SET 子句；
- 不执行模板校验和 Wrapper。

### 8.6 batchInsert

```java
List<Object> result = jdbcMapper.batchInsert(accounts);
```

行为：

- 按第一项类型解析表和字段；
- 每条语句使用所有已注册字段；
- null 值也按字段位置绑定；
- 不执行模板校验、填充和 Sequence。

### 8.7 batchUpdateById

```java
List<Object> result = jdbcMapper.batchUpdateById(accounts);
```

行为：

- 只支持单主键；
- 更新全部非主键字段；
- 不跳过 null；
- 表至少要有一个非主键字段；
- 不执行模板校验和填充。

## 9. 分页

`JdbcMapper` 不提供通用 `selectPage`，因为 SQL 原样下发，不同数据库的分页语法不同。

需要分页时：

- 直接编写目标数据库 SQL；
- 或使用 `Mapper` / `TemplateMapper` / `FlexMapper` 的分页能力；
- 或通过 `Session` 自建分页执行。

## 10. 与 Session 的关系

`JdbcMapper` 基于 `Session`。`Session` 仍可处理经过 AST 的 SQL：

```java
<T> T selectOne(String sql, Object arg, Class<T> type);
<T> List<T> selectList(String sql, Object arg, Class<T> type);
<T> Page<T> selectPage(
        String sql,
        Object arg,
        Page<T> page,
        Class<T> type
);
int execute(String sql, Object arg);
```

这些方法中的 SQL 会进入 Dream SQL 解析与翻译链路；`JdbcMapper` 中的 SQL 则不会。

两者不要混淆：

```text
Session.selectList("select ... where id=@arg(id)", arg, type)
    → Dream SQL 解析、插件和方言翻译

JdbcMapper.queryForList("select ... where id=?", type, id)
    → 原样 JDBC
```

## 11. 事务

`JdbcMapper` 使用同一个 Session，因此和 `TemplateMapper`、`FlexMapper`、`@Mapper` 共享事务：

```java
@Transactional
public void transfer(Account from, Account to) {
    jdbcMapper.execute(
            "update account set balance=balance-? where id=?",
            100,
            from.getId()
    );
    jdbcMapper.execute(
            "update account set balance=balance+? where id=?",
            100,
            to.getId()
    );
}
```

## 12. 常见问题

### 分页 SQL 使用了 MySQL 写法，切换到 PostgreSQL 失败

`JdbcMapper` 不翻译 SQL。跨库方言分页改用 `FlexMapper`、`TemplateMapper` 或 `@Mapper`。

### 多租户字段没有自动追加

`JdbcMapper` 绕过插件注入。需要自动治理时使用其他入口。

### queryForObject 报“数据存在多条”

SQL 结果超过一行。添加唯一条件，或改用 `queryForList`。

### Bean 映射报找不到 setter

检查结果列标签、`@Column` 映射和 setter 名称，或者使用自定义 `RowMapping`。

### insert/updateById 没执行校验

这些是 `JdbcMapper` 的直接表化操作，不经过模板校验链。需要校验时使用 `TemplateMapper`。

## 相关

- [架构与执行链路](/guide/architecture)
- [方言与 SQL 翻译](/core/dialect)
- [Mapper 接口操作](/usage/mapper)
- [模板操作](/usage/template)
- [配置项总表](/reference/config)
