---
description: "JdbcMapper 的引入与注册、完整方法清单、RowMapping 三种实现与 Session 底层入口。"
---

# 不翻译的原始 SQL

需要执行数据库特有语法，或想绕过编译/注入/翻译链路时，用 `JdbcMapper`：SQL 原样下发，参数用 `?` 占位。

## 引入与注册

`JdbcMapper` 位于 `dream-orm-jdbc` 模块，该模块**不在 starter 的传递依赖中**，自动装配也**不注册** `JdbcMapper` Bean。需要两步：

```xml
<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-jdbc</artifactId>
    <version>1.5.0</version>
</dependency>
```

```java
@Bean
public JdbcMapper jdbcMapper(SessionTemplate sessionTemplate) {
    return new DefaultJdbcMapper(sessionTemplate);
}
```

`DefaultJdbcMapper` 的构造器是 `DefaultJdbcMapper(Session session)`，`SessionTemplate` 实现了 `Session`。它从 `session.getConfiguration()` 取 `TableFactory` 与 `TypeHandlerFactory`。

::: warning
SQL 语句本身绕过了方言翻译与插件注入，但仍会经过会话的执行器链（监听器、缓存）。因此 `DebugListener` 依然能看到它，多租户条件却不会自动追加。
:::

## 查询与更新

```java
@Autowired
private JdbcMapper jdbcMapper;

// 查询：基础类型、Map、Bean 自动映射
AccountView one = jdbcMapper.queryForObject(
        "select * from account where id = ?", AccountView.class, 1);
List<AccountView> list = jdbcMapper.queryForList(
        "select * from account where age > ?", AccountView.class, 18);
Map<String, Object> map = jdbcMapper.queryForObject(
        "select * from account where id = ?", Map.class, 1);

// 自动拼 select ... from 表 where ...
AccountView byWhere = jdbcMapper.selectOne(
        AccountView.class, "name=? and del_flag=0", "moxa");

// 增删改
int rows = jdbcMapper.execute("update account set name = ? where id = ?", "moxa", 1);
```

## 方法清单

| 方法 | 说明 |
| --- | --- |
| `int execute(String sql, Object... args)` | 增删改 |
| `int execute(String sql, StatementSetter statementSetter)` | 自定义设值 |
| `<T> List<Object> batchExecute(String sql, List<T> argList, StatementSetter setter)` | 批量执行，默认 `batchSize = 1000` |
| `<T> List<Object> batchExecute(String sql, List<T> argList, StatementSetter setter, int batchSize)` | 指定批量大小 |
| `<T> T queryForObject(String sql, Class<T> type, Object... args)` | 查询单条，多条会抛异常 |
| `<T> T queryForObject(String sql, RowMapping<T> rowMapping, Object... args)` | 自定义映射 |
| `<T> List<T> queryForList(String sql, Class<T> type, Object... args)` | 查询集合 |
| `<T> List<T> queryForList(String sql, StatementSetter setter, RowMapping<T> rowMapping)` | 唯一抽象的查询方法 |
| `<T> T selectOne(Class<T> type, String whereSql, Object... args)` | 自动拼 `select ... from 表 where ...` |
| `<T> List<T> selectList(Class<T> type, String whereSql, Object... args)` | 同上，集合 |
| `int updateById(Object view)` / `int updateNonById(Object view)` | 复用模板能力 |
| `int insert(Object view)` | 复用模板能力 |
| `<T> List<Object> batchInsert(List<T> viewList)` / `batchUpdateById(List<T>)` | 批量复用模板能力 |

`queryForObject` / `queryForList` 还有 `StatementSetter` 与 `RowMapping` 组合的多个重载；接口中没有 `selectPage` 或 `queryForMap`。

## 结果映射

`RowMapping<T>` 接口方法名是 **`mapTow(ResultSet)`**（源码拼写如此），另有 `default void init(ResultSetMetaData, Configuration)`。内置三种实现：

| 实现 | 适用 |
| --- | --- |
| `BeanPropertyRowMapping<T>` | 普通 Bean |
| `ColumnMapRowMapping` | `Map<String, Object>` |
| `SingleColumnRowMapping<T>` | 单列基础类型 |

分派规则（`JdbcMapper` 的 default 方法）：基础类型 → `SingleColumnRowMapping`，`Map` → `ColumnMapRowMapping`，其余 → `BeanPropertyRowMapping`。也可以传入自定义 `RowMapping`。

## 更底层：Session

`SessionTemplate` 是最底层的执行入口，`Session` 接口提供：

```java
<T> T getMapper(Class<T> type);
<T> T selectOne(String sql, Object arg, Class<T> type);
<T> List<T> selectList(String sql, Object arg, Class<T> type);
<T> Page<T> selectPage(String sql, Object arg, Page<T> page, Class<T> type);
int execute(String sql, Object arg);
Object execute(MappedStatement mappedStatement);
boolean isAutoCommit();
void commit();
void rollback();
```

## 相关

- [架构与执行链路](/guide/architecture)
- [方言与 SQL 翻译](/core/dialect)
- [配置项总表](/reference/config)
