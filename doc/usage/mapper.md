---
description: "@Mapper 接口完整教程：注册、参数绑定、返回类型、@Sql、@*、分页、@Provider、@Fetch、插件与事务。"
---

# Mapper 接口操作

Mapper 接口是最接近 MyBatis 的使用方式：

- Java 接口声明方法；
- `@Sql` 或 `@Provider` 提供 MySQL 风格 SQL；
- 框架编译成 AST，执行插件注入与目标方言翻译。

适合：

- 需要手写或精细控制 SQL；
- 多表统计、数据库专用函数；
- 希望保留 MyBatis 式接口开发方式；
- 仍需要跨数据库翻译和治理插件。

## 1. 注册 Mapper

Spring Boot 中配置扫描包：

```yaml
dream:
  mapperPackages:
    - com.example.demo.mapper
  tablePackages:
    - com.example.demo.domain
```

接口加上 `@Mapper`：

```java
@Mapper
public interface AccountMapper {
    @Sql("select @*() from account where id=@arg(id)")
    AccountView selectById(@Param("id") Long id);
}
```

配置完成后可以直接注入：

```java
@Service
public class AccountService {
    @Autowired
    private AccountMapper accountMapper;
}
```

不使用 Spring Boot 时，`DefaultDriveFactory` 的第三个参数也是 Mapper 扫描包：

```java
DefaultDriveFactory factory = new DefaultDriveFactory(
        dataSource,
        Arrays.asList("com.example.demo.domain"),
        Arrays.asList("com.example.demo.mapper")
);
```

## 2. 执行链路

```text
Mapper 接口方法
   ↓
MethodInfo
   ↓
SQL 解析为 AST
   ↓
InjectFactory 注入租户、权限、逻辑删除、分页等
   ↓
ToSQL 翻译为目标数据库方言
   ↓
JDBC 参数绑定与结果映射
```

因此 Mapper 中的 SQL 应使用 MySQL 风格，而不是目标数据库专属语法。

## 3. 方法返回值

框架根据接口方法泛型确定结果类型。

| Java 返回类型 | 结果含义 |
| --- | --- |
| `AccountView` | 单行实体对象，无结果返回 null |
| `List<AccountView>` | 多行实体集合 |
| `Map<String, Object>` | 单行 Map |
| `List<Map<String, Object>>` | 多行 Map |
| `Long` / `Integer` / `String` 等 | 单列标量 |
| `List<Long>` 等 | 单列标量集合 |

示例：

```java
@Sql("select count(*) from account where status=@arg(status)")
long count(@Param("status") int status);

@Sql("select name from account where id=@arg(id)")
String selectName(@Param("id") long id);

@Sql("select @*() from account where id=@arg(id)")
Map<String, Object> selectMap(@Param("id") long id);
```

`@*()` 会读取返回类型的字段，并从 `TableInfo` 推导查询列。返回 `Map` 时返回匹配表中的所有列。

## 4. 参数绑定

### 4.1 单个对象参数

单参数不写 `@Param` 时，参数对象属性可直接引用：

```java
@Sql("select @*() from account where id=@arg(id) and name=@arg(name)")
AccountView select(AccountQuery query);
```

对应参数：

```java
AccountQuery query = new AccountQuery();
query.setId(1L);
query.setName("Alice");
accountMapper.select(query);
```

支持嵌套属性：

```java
@Sql("insert into account(name)values(@arg(account.name))")
int insert(AccountCommand command);
```

其中 `command` 对象需要存在可读取的 `account.name` 属性路径。

### 4.2 单值参数

```java
@Sql("select @*() from account where id=@arg(id)")
AccountView selectById(@Param("id") Long id);
```

未使用 `@Param` 时依赖编译参数名，因此建议显式声明。

### 4.3 多参数

多参数建议全部标注 `@Param`：

```java
@Sql("select @*() from account "
        + "where status=@arg(status) and created_at>=@arg(start)")
List<AccountView> selectRange(
        @Param("status") int status,
        @Param("start") LocalDateTime start
);
```

### 4.4 参数绑定规则

| 写法 | 行为 |
| --- | --- |
| `@arg(id)` | 绑定当前参数对象或参数 Map 中的 `id` |
| `@arg(account.name)` | 按路径读取嵌套属性 |
| `@foreach(ids)` | 展开集合或数组 |
| `@arg(id)` 两次 | 生成两个 `?`，同一个值绑定两次 |

普通参数通过 JDBC 预编译绑定，不使用字符串拼接。

## 5. @Sql

```java
@Sql("select @*() from account where id=@arg(id)")
AccountView selectById(@Param("id") Long id);
```

属性：

| 属性 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `value` | `String` | 必填 | MySQL 风格 SQL |
| `timeOut` | `int` | `0` | 查询超时秒数；只作用于查询 |

```java
@Sql(value = "select @*() from account where id=@arg(id)", timeOut = 10)
AccountView selectWithTimeout(@Param("id") long id);
```

属性名是 `timeOut`，不是 `timeout`。

### 5.1 执行 DDL

`@Sql` 也可以声明 DDL。返回值使用 `int`，并继续走方言翻译、Command 扫描和缓存清理：

```java
@Sql("CREATE TABLE `account`("
        + "`id` BIGINT AUTO_INCREMENT PRIMARY KEY,"
        + "`name` VARCHAR(64) NOT NULL)")
int createAccountTable();

@Sql("ALTER TABLE `account` ADD COLUMN `email` VARCHAR(128)")
int addEmailColumn();

@Sql("CREATE INDEX `idx_account_name` ON `account`(`name`)")
int createNameIndex();
```

完整语法和各方言边界见 [DDL 语法与类型映射](/reference/ddl)。

## 6. @* 列推导

### 6.1 单表

```java
@Sql("select @*() from account where id=@arg(id)")
AccountView selectById(@Param("id") Long id);
```

`@*()` 根据 `AccountView` 的字段查找 `TableInfo`，只查询视图中存在的列。

### 6.2 多表指定表名

```java
@Sql("select @*(account,dept) "
        + "from account "
        + "left join dept on dept.id=account.dept_id "
        + "where account.id=@arg(id)")
AccountDetailView selectDetail(@Param("id") Long id);
```

`@*(表名...)` 的参数必须出现在同一条 SQL 的 `FROM` 或 `JOIN` 中。

### 6.3 视图字段映射

```java
@View(Account.class)
public class AccountView {
    private Long id;
    private String name;

    @Value("upper(name)")
    private String upperName;
}
```

- 普通字段：按属性名匹配 `TableInfo`。
- `@Value`：生成计算列。
- 表字段和 Java 属性不一致时，在表类中使用 `@Column`。

完整规则见 [字段映射规则](/core/mapping)。

## 7. 内置 @函数

常用函数：

| 函数 | 示例 | 作用 |
| --- | --- | --- |
| `@arg` | `id=@arg(id)` | JDBC 占位参数 |
| `@foreach` | `id in (@foreach(ids))` | 展开集合或数组 |
| `@foreach` 双参数 | `@foreach(rows,(@arg(item.id),@arg(item.name)))` | 自定义循环模板 |
| `@rm_null` | `@rm_null(id=@arg(id))` | null 时删除表达式 |
| `@rm_empty` | `@rm_empty(name=@arg(name))` | null 或空串时删除表达式 |
| `@between` | `@between(age, ages)` | 展开 BETWEEN |
| `@*` | `select @*() from account` | 按返回类型推导列 |
| `@limit` | `@limit(sql, startRow, pageSize)` | 内联分页 |
| `@offset` | `@offset(sql, pageSize, startRow)` | 内联分页 |
| `@insert` | `@insert(account)` | 按对象生成 INSERT |
| `@insert_map` | `@insert_map(account, map)` | 按 Map 生成 INSERT |
| `@insert_maps` | `@insert_maps(account, list)` | 批量 INSERT |
| `@raw` | `order by @raw(sort)` | 非参数化原始替换 |

`@raw` 不走预编译，只用于表名、排序字段、排序方向等无法参数化的位置，绝不能拼接外部输入。

完整说明见 [内置 @函数](/reference/functions)。

## 8. 分页

使用 `@PageQuery`：

```java
@Mapper
public interface AccountMapper {
    @PageQuery
    @Sql("select id,name from account "
            + "where status=@arg(status) "
            + "order by id desc")
    List<AccountView> selectPage(
            @Param("status") int status,
            @Param("page") Page page
    );
}
```

`@PageQuery` 的默认参数名：

```text
page
```

自定义分页参数名：

```java
@PageQuery("p")
@Sql("select id,name from account order by id")
List<AccountView> selectPage(@Param("p") Page page);
```

调用：

```java
Page page = new Page(1, 20);
List<AccountView> rows = accountMapper.selectPage(1, page);

long total = page.getTotal();
```

框架自动：

1. 执行数据查询；
2. 派生 COUNT 查询；
3. 回填 `page.total`。

`GROUP BY`、DISTINCT、UNION 和已有 LIMIT 的查询会转换成派生表再统计。

## 9. 动态 SQL：@Provider

### 9.1 返回 SQL 字符串

```java
@Mapper
public interface AccountMapper {
    @Provider(type = AccountProvider.class)
    List<AccountView> search(@Param("query") AccountQuery query);
}
```

```java
public class AccountProvider {
    public String search() {
        return "select @*() from account "
                + "where @rm_empty(name=@arg(query.name)) "
                + "and status=@arg(query.status)";
    }
}
```

Provider 方法名默认与 Mapper 方法同名，也可以显式指定：

```java
@Provider(type = AccountProvider.class, method = "buildSearchSql")
List<AccountView> search(@Param("query") AccountQuery query);
```

Provider 方法支持：

- 无参方法；
- 接收一个 `Class<?>` 参数的方法；
- 返回 `String`；
- 返回 `ActionProvider`。

### 9.2 返回 ActionProvider

```java
public class AccountProvider {
    public ActionProvider search() {
        return new ActionProvider() {
            @Override
            public String sql() {
                return "select @*() from account where id=@arg(id)";
            }

            @Override
            public String page() {
                return "page";
            }
        };
    }
}
```

`ActionProvider` 可控制：

```java
String sql();
InitAction initAction();
LoopAction loopAction();
DestroyAction destroyAction();
Class<? extends Collection> rowType();
Class<?> colType();
Integer timeOut();
String page();
StatementHandler statementHandler();
ResultSetHandler resultSetHandler();
```

这些钩子用于：

- SQL 执行前初始化；
- 查询逐行结果处理；
- SQL 执行后处理；
- 自定义行类型和列类型；
- 覆盖分页参数名；
- 自定义 Statement 与 ResultSet 处理器。

## 10. @Fetch 与 @Processor

### 10.1 @Fetch

`@Fetch` 在查询结果逐行映射时执行附加 SQL：

```java
@View(Account.class)
public class AccountWithDeptView {
    private Long id;
    private Long deptId;

    @Fetch("select name from dept where id=@arg(deptId)")
    private String deptName;
}
```

`reuse` 默认 `true`，会尽快复用编译结果。SQL 中存在 `@rm_empty`、`@rm_null`、`@between`、`@foreach` 等动态结构时，应设置为 false：

```java
@Fetch(value = "select name from dept where id in (@foreach(ids))", reuse = false)
```

### 10.2 @Processor

自定义字段注解可以通过 `@Processor` 绑定 `ActionProcessor`：

```java
@Processor(MyFieldActionProcessor.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface MyAction {
    String value();
}
```

框架在 `ActionInject` 阶段扫描结果类型字段上的 `@Processor` 元注解，并添加对应的执行动作。

## 11. 插件与 Mapper SQL

`@Sql` 和 `@Provider` 返回的 SQL 会先解析成 AST，因此以下插件对 Mapper 同样生效：

- 多租户
- 数据权限
- 逻辑删除
- 乐观锁
- 动态表名
- 关键字转义
- 分页

如果 SQL 中已经手写治理字段，插件仍可能再追加一次条件。最终 SQL 以 `DebugListener` 输出为准。

## 12. 完整示例

```java
@Mapper
public interface AccountMapper {

    @Sql("select @*() from account where id=@arg(id)")
    AccountView selectById(@Param("id") Long id);

    @Sql("select @*() from account "
            + "where @rm_empty(name like concat('%',@arg(query.name),'%')) "
            + "and status=@arg(query.status)")
    List<AccountView> search(@Param("query") AccountQuery query);

    @PageQuery
    @Sql("select id,name from account "
            + "where status=@arg(status) "
            + "order by id desc")
    List<AccountView> page(
            @Param("status") int status,
            @Param("page") Page page
    );

    @Sql("insert into account(name,status) "
            + "values(@arg(account.name),@arg(account.status))")
    int insert(@Param("account") AccountCommand command);

    @Sql("delete from account where id in (@foreach(ids))")
    int deleteByIds(@Param("ids") List<Long> ids);
}
```

## 13. 常见问题

### SQL 中某个参数取不到

检查：

- 多参数是否都写了 `@Param`；
- SQL 中使用的名字是否与 `@Param.value()` 一致；
- 单对象参数是否写成 `@arg(property)`；
- 嵌套路径对象是否提供读取方法。

### `@*()` 没有生成某些列

查看视图字段名是否能在 `TableInfo` 中匹配，或者表字段是否缺少 `@Column`。

### 查询超时不生效

确认使用的是 `@Sql(timeOut = ...)`，且方法返回的是查询结果。更新、删除、插入不使用查询超时。

### 分页没有填充

检查：

- Mapper 方法是否标注 `@PageQuery`；
- 分页参数名是否与 `@Param` 一致；
- 是否仍在使用传入的同一个 `Page` 对象。

### 为什么写 PostgreSQL 的 `::varchar` 报错

Mapper SQL 必须使用 MySQL 风格，由方言类统一翻译。目标库专属语法改用 `JdbcMapper`。

## 相关

- [SQL 函数映射](/reference/sql-functions)
- [Mapper 接口注解](/reference/annotations-mapper)
- [内置 @函数](/reference/functions)
- [分页](/core/page)
- [方言与 SQL 翻译](/core/dialect)
- [字段映射规则](/core/mapping)
