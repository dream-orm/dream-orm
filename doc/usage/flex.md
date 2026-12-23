---
description: "FlexMapper 标准 SQL 链式 API 教程：APT、QueryDef、CTE、JOIN、集合运算、窗口函数、分页、INSERT/UPDATE/DELETE 与方言边界。"
---

# 链式操作（Flex）

Flex 把**标准关系型 SQL**的结构映射为 Java 链式调用：

```text
with → select → from → join → where → group by → having
     → order by → limit → union / intersect / except
```

字段定义由 APT 在编译期生成，配合 `FlexMapper` 可以完成查询、分页、存在性判断、插入、更新、删除和批处理。

Flex 不是字符串拼接工具。链式调用先生成 Dream SQL AST，再复用框架统一的：

- 插件注入
- 方言翻译
- JDBC 参数绑定
- 结果映射
- 事务与缓存链路

::: tip 推荐组合

- 单表 CRUD：优先使用 [TemplateMapper](/usage/template)
- 复杂查询和多表查询：使用 `FlexMapper`
- 数据库专属语句：使用 `@Mapper` 的 `@Sql` 或 [JdbcMapper](/usage/jdbc)

三者共享 Session，可以在同一事务中混合调用。

:::

Flex 的语法边界是可移植的标准关系型 SQL。MySQL 专属的
`ON DUPLICATE KEY UPDATE`、`REPLACE INTO`、多表 `UPDATE`、
`UPDATE/DELETE ... LIMIT`、`LOAD DATA`、MySQL hint 等语法不进入
Flex 主 API，继续由 `@Mapper`、`TemplateMapper` 或 `JdbcMapper` 承担。

## 1. 引入与初始化

使用 Spring Boot starter：

```xml
<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-spring-boot-starter</artifactId>
    <version>1.5.0</version>
</dependency>
```

Spring Boot 会自动注册 `FlexMapper`：

```java
@Service
public class AccountService {
    @Autowired
    private FlexMapper flexMapper;
}
```

Solon：

```java
FlexMapper flexMapper = Solon.context().getBean(FlexMapper.class);
```

不使用容器：

```java
DefaultDriveFactory factory = new DefaultDriveFactory(
        dataSource,
        Arrays.asList("com.example.demo"),
        Arrays.asList("com.example.demo")
);

FlexMapper flexMapper = factory.flexMapper();
```

也可以直接构造：

```java
FlexMapper flexMapper = new DefaultFlexMapper(session);
```

默认使用 `SimpleResultSetHandler`。需要嵌套对象映射时：

```java
FlexMapper flexMapper = new DefaultFlexMapper(
        session,
        new DefaultResultSetHandler()
);
```

## 2. 开启 APT

APT 不是运行时依赖，但强烈推荐开启。它会在编译期生成 `AccountDef`，让表名和列名具有 IDE 补全能力，并避免手写字符串。

### 2.1 启用处理器

```java
@EnableFlexAPT
@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
```

`@EnableFlexAPT` 的属性：

| 属性 | 默认值 | 说明 |
| --- | --- | --- |
| `classSuffix` | `"Def"` | 生成类后缀，`Account` → `AccountDef` |
| `dir` | `"../def"` | 生成包相对于实体包的位置，支持 `./`、`../`、`/` |

同一个编译单元只能声明一个 `@EnableFlexAPT`。

### 2.2 生成规则

实体：

```java
@Table("account")
public class Account {
    @Id
    @Column("id")
    private Long id;

    @Column("name")
    private String name;

    @Column("age")
    private Integer age;
}
```

生成结果等价于：

```java
public class AccountDef extends TableDef {
    public static final AccountDef account = new AccountDef();

    public final ColumnDef id = new ColumnDef(this, "id");
    public final ColumnDef name = new ColumnDef(this, "name");
    public final ColumnDef age = new ColumnDef(this, "age");
    public final ColumnDef[] columns = new ColumnDef[]{id, name, age};

    public AccountDef() {
        this(null);
    }

    public AccountDef(String alias) {
        this("account", alias);
    }

    public AccountDef(String table, String alias) {
        super(table, alias);
    }
}
```

规则：

- 只处理 `@Table` 类，包括继承链上的 `@Column` 字段。
- 生成类名 = 实体简单类名 + `classSuffix`。
- 静态实例字段名 = 表名。
- 生成字段名 = `@Column` 中的数据库列名，而不是 Java 属性名。
- 多表查询时使用 `new AccountDef("a")` 创建别名实例。

### 2.3 静态导入

```java
import static com.example.demo.def.AccountDef.account;
import static com.dream.flex.def.FunctionDef.*;
```

### 2.4 不使用 APT

不使用 APT 也可以手写：

```java
TableDef account = table("account");
ColumnDef id = column("id");
ColumnDef name = column("name");

QueryDef query = select(id, name)
        .from(account)
        .where(id.eq(1));
```

区别只是没有生成常量带来的自动补全和编译期字段检查。

## 3. 核心类型

| 类型 | 作用 |
| --- | --- |
| `FlexMapper` | 执行 Flex 语句的统一入口 |
| `QueryDef` | SELECT 查询定义 |
| `InsertDef` | INSERT 定义 |
| `UpdateDef` | UPDATE 定义 |
| `DeleteDef` | DELETE 定义 |
| `TableDef` / `AliasTableDef` | 表引用及别名 |
| `ColumnDef` | 列、函数、聚合、排序和列表达式 |
| `ConditionDef` | WHERE / HAVING / JOIN ON 条件 |
| `WindowDef` | 窗口分区、排序和 frame |
| `SortDef` | ASC / DESC 排序项 |

`select()`、`update()`、`delete()`、`insertInto()` 等静态入口全部位于 `FunctionDef`，需要静态导入。

## 4. FlexMapper API

接口 `com.dream.flex.mapper.FlexMapper`：

| 方法 | 返回 | 说明 |
| --- | --- | --- |
| `<T> T selectOne(QueryDef, Class<T>)` | `T` | 查询一条；无结果返回 null，超过一条抛异常 |
| `<T> List<T> selectList(QueryDef, Class<T>)` | `List<T>` | 查询集合 |
| `<T> Page<T> selectPage(QueryDef, Class<T>, Page)` | `Page<T>` | 查询当前页并统计总数 |
| `boolean exists(QueryDef)` | `boolean` | 判断查询是否存在结果 |
| `int execute(InsertDef)` | `int` | 单条插入 |
| `int execute(UpdateDef)` | `int` | 更新 |
| `int execute(DeleteDef)` | `int` | 删除 |
| `List<int[]> execute(InsertDef[])` | `List<int[]>` | 批量插入，默认批大小 1000 |
| `List<int[]> execute(InsertDef[], int)` | `List<int[]>` | 指定批大小的批量插入 |
| `List<int[]> execute(UpdateDef[])` | `List<int[]>` | 批量更新，默认批大小 1000 |
| `List<int[]> execute(UpdateDef[], int)` | `List<int[]>` | 指定批大小的批量更新 |

Flex 没有单独的 `selectCount`，使用聚合投影：

```java
QueryDef countQuery = select(count())
        .from(account)
        .where(account.status.eq(1));

Long total = flexMapper.selectOne(countQuery, Long.class);
```

## 5. SELECT 投影与 FROM

### 5.1 显式列

```java
QueryDef query = select(account.id, account.name, account.age)
        .from(account);
```

### 5.2 全列与去重

```java
QueryDef all = select().from(account);
QueryDef distinct = select(true, account.name).from(account);
```

### 5.3 列别名

```java
QueryDef query = select(
        account.id,
        account.name.as("accountName"),
        account.age.as("years")
).from(account);
```

结果映射字段与列名不一致时应显式使用 `as`。

### 5.4 表别名

```java
AccountDef account = new AccountDef("a");

QueryDef query = select(account.id, account.name)
        .from(account);
```

### 5.5 派生表

```java
QueryDef statistics = select(
        account.dept_id,
        count().as("total")
)
.from(account)
.groupBy(account.dept_id);

TableDef sub = table(statistics).as("s");
ColumnDef deptId = new ColumnDef(sub, "dept_id");
ColumnDef total = new ColumnDef(sub, "total");

QueryDef outer = select(deptId, total)
        .from(sub)
        .orderBy(total.desc());
```

### 5.6 WITH / WITH RECURSIVE

使用 `with(alias, query)` 声明公共表表达式，再通过 `query(...)` 指定主查询：

```java
QueryDef activeAccounts = select(account.id, account.name)
        .from(account)
        .where(account.status.eq(1));

QueryDef query = with("active_account", activeAccounts)
        .query(
                select("id", "name")
                        .from("active_account")
                        .orderBy(col("id").desc())
        );

List<AccountView> rows = flexMapper.selectList(
        query,
        AccountView.class
);
```

带列清单：

```java
QueryDef query = with(
        "statistics",
        new String[]{"dept_id", "total"},
        select(account.dept_id, count().as("total"))
                .from(account)
                .groupBy(account.dept_id)
)
.query(select("dept_id", "total").from("statistics"));
```

递归 CTE：

```java
QueryDef seq = select(col(1).as("n"))
        .unionAll(
                select(col("n").add(1).as("n"))
                        .from("seq")
                        .where(col("n").lt(10))
        );

QueryDef query = withRecursive(
        "seq",
        new String[]{"n"},
        seq
).query(select("n").from("seq").orderBy(col("n").asc()));
```

CTE 可以继续用于派生表、`IN` 子查询、`EXISTS` 和集合运算。

## 6. 查询条件

### 6.1 比较运算

```java
account.id.eq(id)
account.id.neq(id)
account.age.gt(18)
account.age.geq(18)
account.age.lt(60)
account.age.leq(60)
```

列与列比较：

```java
account.age.geq(profile.min_age)
```

### 6.2 IN 与 BETWEEN

```java
account.id.in(1, 2, 3)
account.id.in(ids)
account.id.notIn(ids)

account.age.between(18, 60)
account.age.notBetween(18, 60)
```

空集合不会自动消去，需要显式保护：

```java
account.id.in(ids, values -> values != null && !values.isEmpty())
```

### 6.3 模糊查询

```java
account.name.like(keyword)       // LIKE '%keyword%'
account.name.likeLeft(keyword)   // LIKE 'keyword%'
account.name.likeRight(keyword)  // LIKE '%keyword%'
```

取反方法：

```java
account.name.notLike(keyword)
account.name.notLikeLeft(keyword)
account.name.notLikeRight(keyword)
```

### 6.4 NULL 判断

```java
account.deleted_at.isNull()
account.deleted_at.isNotNull()
```

Flex 不会把 `eq(null)` 自动改写成 `IS NULL`，空值查询必须显式使用上述方法。

### 6.5 动态条件

使用 `when`：

```java
ConditionDef condition = account.name.eq(name).when(name != null)
        .and(account.status.eq(status).when(status != null))
        .and(account.id.in(ids, values -> values != null && !values.isEmpty()));
```

比较方法还提供谓词重载：

```java
account.status.eq(status, Objects::nonNull)
account.age.geq(minAge, value -> value != null && value > 0)
```

### 6.6 AND、OR 与 NOT

```java
ConditionDef condition = account.status.eq(1)
        .and(
                account.name.like(keyword)
                        .or(account.code.eq(code))
        );
```

取反：

```java
ConditionDef condition = not(
        account.status.eq(0).or(account.deleted.eq(1))
);
```

条件对象通过 AST 运算符优先级自动补括号。

### 6.7 IN 子查询与 EXISTS

```java
QueryDef activeIds = select(account.id)
        .from(account)
        .where(account.status.eq(1));

QueryDef orders = select(order.id)
        .from(order)
        .where(order.account_id.in(activeIds));
```

```java
ConditionDef existsOrder = exists(
        select(order.id)
                .from(order)
                .where(order.account_id.eq(account.id))
);

ConditionDef noOrder = notExists(
        select(order.id)
                .from(order)
                .where(order.account_id.eq(account.id))
);
```

## 7. JOIN

Flex 提供标准连接形式：

- `join` / `innerJoin`
- `leftJoin`
- `rightJoin`
- `fullJoin`
- `crossJoin`
- `naturalJoin` / `naturalLeftJoin` / `naturalRightJoin` / `naturalFullJoin`

### 7.1 显式 ON

```java
AccountDef a = new AccountDef("a");
ProfileDef p = new ProfileDef("p");

QueryDef query = select(a.id, a.name, p.bio)
        .from(
                a.leftJoin(p)
                        .on(a.id.eq(p.account_id))
        )
        .where(a.status.eq(1));
```

链式追加多个连接：

```java
TableDef joined = a
        .leftJoin(p).on(a.id.eq(p.account_id))
        .innerJoin(role).on(p.role_id.eq(role.id));
```

### 7.2 直接指定连接列

```java
TableDef joined = account.leftJoin(
        profile,
        profile.account_id,
        account.id
);
```

还提供 `join`、`rightJoin` 和 `fullJoin` 的相同重载。

### 7.3 JOIN USING

标准 `JOIN ... USING(column...)`：

```java
TableDef joined = account
        .leftJoin(profile)
        .using("tenant_id", "account_id");
```

`join`、`leftJoin`、`rightJoin`、`fullJoin` 都支持 `.using(...)`。

### 7.4 CROSS JOIN 与 NATURAL JOIN

```java
TableDef cross = account.crossJoin(tenant);
TableDef natural = account.naturalJoin(profile);
TableDef naturalLeft = account.naturalLeftJoin(profile);
```

`FULL JOIN`、`NATURAL JOIN`、`JOIN USING` 是否可执行取决于目标方言；
不支持的方言会在渲染阶段明确报错。

## 8. GROUP BY、HAVING 与聚合

```java
QueryDef query = select(
        account.dept_id,
        count().as("total"),
        avg(account.salary).as("avgSalary")
)
.from(account)
.where(account.status.eq(1))
.groupBy(account.dept_id)
.having(count().gt(1))
.orderBy(count().desc());
```

聚合方法：

```java
count()
count(column)
count(true, column)

sum(column)
sum(true, column)

avg(column)
avg(true, column)

max(column)
min(column)
group_concat(column)
group_concat(true, column)
group_concat(column, "|")
group_concat(true, column, "|", account.id.asc())
```

## 9. 窗口函数

窗口函数入口位于 `FunctionDef`，窗口规格通过 `window()` 与 `ColumnDef.over(...)` 组合。

### 9.1 ROW_NUMBER

```java
QueryDef query = select(
        account.id,
        rowNumber()
                .over(
                        window()
                                .partitionBy(account.dept_id)
                                .orderBy(account.salary.desc())
                )
                .as("rn")
)
.from(account);
```

### 9.2 排名与取值函数

```java
rank()
denseRank()
lead(account.salary)
lead(account.salary, 2)
lead(account.salary, 2, 0)
lag(account.salary, 1, 0)
firstValue(account.name)
lastValue(account.name)
nthValue(account.name, 2)
ntile(4)
```

`lead`、`lag` 的默认值会使用 JDBC 参数绑定。

### 9.3 聚合窗口

```java
ColumnDef runningTotal = sum(account.amount)
        .over(
                window()
                        .partitionBy(account.dept_id)
                        .orderBy(account.created_at.asc())
                        .rowsBetween(
                                WindowDef.Bound.unboundedPreceding(),
                                WindowDef.Bound.currentRow()
                        )
        )
        .as("runningTotal");
```

### 9.4 窗口规格

`WindowDef` 提供：

```java
window().partitionBy(column1, column2)
window().orderBy(column1.asc(), column2.desc())

rowsBetween(start, end)
rangeBetween(start, end)
groupsBetween(start, end)
rows(start)
range(start)
groups(start)
```

边界：

```java
WindowDef.Bound.unboundedPreceding()
WindowDef.Bound.preceding(3)
WindowDef.Bound.currentRow()
WindowDef.Bound.following(2)
WindowDef.Bound.unboundedFollowing()
```

也可以使用 `ColumnDef` 创建动态边界：

```java
WindowDef.Bound.preceding(account.window_size)
```

### 9.5 方言边界

窗口函数遵循现有方言能力检查：

- `GROUPS` frame 由 PostgreSQL、SQLite 支持。
- MySQL 等不支持 `GROUPS` 的方言会在渲染阶段明确报错。
- 当前 Flex Builder 尚未提供 `WINDOW w AS (...)` 命名窗口子句。

## 10. 函数库

所有函数通过 `com.dream.flex.def.FunctionDef` 静态导入。

Flex 的语句结构以标准 SQL 为准，但 `FunctionDef` 同时保留了框架已支持的
数据库兼容函数封装。标准函数适合跨方言使用，数据库专属函数仍会经过目标方言
能力检查，不能保证在所有数据库间无损转换。

### 10.1 字符串函数

```text
ascii, len, length, charLength, concat, concat_ws, group_concat,
find_in_set, coalesce, instr, locate, lcase, lower, upper,
left, right, repeat, ltrim, rtrim, trim, reverse, replace,
strcmp, substr, lpad, rpad, space, isnull, ifnull, nullif, if_
```

示例：

```java
select(
        coalesce(account.name, "unknown").as("name"),
        concat(account.firstName, account.lastName).as("fullName"),
        group_concat(true, account.name, ",", account.id.asc()).as("names"),
        charLength(account.name).as("nameLength")
)
```

### 10.2 数值与聚合函数

```text
abs, avg, sum, count, ceil, ceiling, floor, rand, pi,
max, min, sign, truncate, round, pow, power, sqrt, exp,
mod, ln, log, log2, log10,
sin, asin, cos, acos, tan, atan, atan2, cot
```

### 10.3 日期时间函数

```text
date_add, date_sub, date_format, str_to_date,
curdate, currentDate, datediff,
year, day, dayofweek, dayofyear, weekofyear, weekday,
hour, last_day, minute, month, quarter, date, second,
now, sysdate, unix_timestamp, from_unixtime,
timestamp, currentTime
```

`DATE_ADD`、`DATE_SUB` 使用 `DateType`：

```java
date_add(account.created_at, 7, DateType.DAY)
date_sub(account.created_at, 1, DateType.MONTH)
```

可用单位：

```text
SECOND, MINUTE, HOUR, DAY, WEEK, MONTH, QUARTER, YEAR
```

### 10.4 类型转换

```java
convert(account.score, DataType.SIGNED)
cast(account.score, DataType.DECIMAL)
to_char(account.id)
to_number(account.code)
to_date(account.dateText, "yyyy-MM-dd")
to_timestamp(account.timeText, "yyyy-MM-dd HH:mm:ss")
```

可用 `DataType`：

```text
CHAR, SIGNED, FLOAT, DECIMAL, TIME, DATE, DATETIME
```

### 10.5 JSON 函数

```java
jsonExtract(account.payload, "$.user.name")
jsonUnquote(jsonExtract(account.payload, "$.user.name"))
jsonArray(account.id, account.name, 1)
jsonArrayAgg(account.name)
jsonObject("id", account.id, "status", "ACTIVE")

Map<String, Object> values = new LinkedHashMap<>();
values.put("id", account.id);
values.put("status", "ACTIVE");
jsonObject(values)
```

参数规则：

- `ColumnDef` 作为列表达式输出。
- `jsonObject` 的键作为 JSON 字符串字面量输出。
- 其他普通对象通过 JDBC 参数绑定。
- JSON 函数是否可无损翻译取决于目标方言，不支持时会明确拒绝。

### 10.6 CASE

条件 CASE：

```java
case_()
        .when(account.score.geq(90))
        .then("A")
        .when(account.score.geq(60))
        .then("B")
        .else_("C")
        .end()
        .as("level")
```

简单 CASE：

```java
case_(account.type)
        .when(1)
        .then("管理员")
        .when(2)
        .then("普通用户")
        .else_("未知")
        .end()
        .as("typeName")
```

### 10.7 通用函数构造

已有 `FunctionStatement` 可以通过 `functionDef(...)` 组装：

```java
ColumnDef custom = functionDef(
        new DefaultMyFunctionStatement("MD5"),
        account.name
);
```

`DefaultMyFunctionStatement` 会按原函数名输出，不保证跨方言可移植。复杂数据库函数建议继承 `MyFunctionStatement` 并提供目标方言渲染逻辑，再通过 `dream.myFunctionFactory` 注册。

## 11. ORDER BY、LIMIT 与 OFFSET

```java
QueryDef query = select(account.id, account.name)
        .from(account)
        .orderBy(
                account.status.asc(),
                account.id.desc()
        )
        .limit(20, 10);
```

`limit(offset, rows)` 与 `offset(offset, rows)` 都表示偏移量和返回行数。

使用 `selectPage` 时不要手动再追加 `limit`，分页和 COUNT 由 `FlexMapper` 处理。

## 12. 集合运算

```java
QueryDef normal = select(account.id, account.name)
        .from(account)
        .where(account.status.eq(1));

QueryDef archived = select(archive.id, archive.name)
        .from(archive)
        .where(archive.status.eq(1));

UnionDef operations = (UnionDef) normal;
operations.union(archived)
        .intersect(archived)
        .exceptAll(archived);
```

支持 `union`、`unionAll`、`intersect`、`intersectAll`、`except` 和
`exceptAll`，可以连续追加多个集合运算。`EXCEPT` 在部分方言中会转换为
`MINUS`；不支持对应运算或 `ALL` 形式的方言会在渲染阶段拒绝。

## 13. 查询锁（数据库兼容扩展）

```java
QueryDef locked = ((ForUpdateDef) query).forUpdate();
QueryDef noWait = ((ForUpdateDef) query).forUpdateNoWait();
```

锁语义不属于主要的标准 SQL 可移植能力，`ForUpdateDef` 仅作为已有数据库兼容扩展
保留。目标数据库不支持相应锁语义时，方言翻译阶段会明确报错；复杂锁定语句优先
使用 `@Mapper` 的 `@Sql`。

## 14. 分页、单条与存在性查询

### 14.1 分页

```java
QueryDef query = select(account.id, account.name)
        .from(account)
        .where(account.status.eq(1))
        .orderBy(account.id.desc());

Page<AccountView> page = flexMapper.selectPage(
        query,
        AccountView.class,
        new Page<>(1, 20)
);
```

`Page` 构造参数：

```java
new Page<>(pageNum, pageSize) // pageNum 从 1 开始
```

`selectPage` 返回传入的同一个对象，并填充：

- `page.getTotal()`
- `page.getRows()`

传入 `null` 时使用默认分页对象。

### 14.2 单条查询

```java
AccountView account = flexMapper.selectOne(query, AccountView.class);
```

- 无记录返回 `null`。
- 超过一条记录抛 `DreamRunTimeException`。

### 14.3 存在性查询

```java
boolean exists = flexMapper.exists(query);
```

`exists` 使用独立派生查询，不修改原 `QueryDef`：

```sql
SELECT 1 FROM (<query>) t_exists LIMIT 1
```

原查询可以继续执行，也支持 UNION 查询。

## 15. INSERT

### 15.1 列 + 值

```java
InsertDef insert = insertInto(account)
        .columns(account.name, account.age)
        .values("Alice", 28);

int rows = flexMapper.execute(insert);
```

### 15.2 List 值

```java
InsertDef insert = insertInto(account)
        .columns(account.name, account.age)
        .values(Arrays.asList("Alice", 28));
```

### 15.3 Map 插入

```java
Map<ColumnDef, Object> row = new LinkedHashMap<>();
row.put(account.name, "Alice");
row.put(account.age, 28);

InsertDef insert = insertInto(account).valuesMap(row);
```

需要严格列顺序时应使用 `LinkedHashMap`。

### 15.4 多行值

```java
List<Account> rows = Arrays.asList(
        new Account("Alice", 28),
        new Account("Bob", 35)
);

InsertDef insert = insertInto(account)
        .columns(account.name, account.age)
        .valuesList(rows, row ->
                new Object[]{row.getName(), row.getAge()});
```

### 15.5 INSERT SELECT

```java
InsertDef insert = insertInto(account)
        .columns(account.name)
        .values(
                select(legacy.name)
                        .from(legacy)
        );
```

## 16. UPDATE

### 16.1 设置普通值

```java
UpdateDef update = update(account)
        .set(account.name, name)
        .set(account.age, age)
        .where(account.id.eq(id));

int rows = flexMapper.execute(update);
```

### 16.2 设置列表达式

```java
UpdateDef update = update(account)
        .set(account.age, account.age.add(1))
        .set(account.score, account.score.multiply(2))
        .where(account.id.eq(id));
```

列运算方法：

```java
add(ColumnDef)
add(Number)
sub(ColumnDef)
sub(Number)
multiply(ColumnDef)
multiply(Number)
divide(ColumnDef)
divide(Number)
```

### 16.3 设置子查询

```java
QueryDef maxAge = select(max(profile.age))
        .from(profile)
        .where(profile.account_id.eq(account.id));

UpdateDef update = update(account)
        .set(account.max_age, maxAge)
        .where(account.id.eq(id));
```

### 16.4 Map 更新

```java
Map<ColumnDef, Object> changes = new LinkedHashMap<>();
changes.put(account.name, name);
changes.put(account.updated_at, now());

UpdateDef update = update(account)
        .setMap(changes)
        .where(account.id.eq(id));
```

## 17. DELETE

```java
DeleteDef delete = delete(account)
        .where(account.id.eq(id));

int rows = flexMapper.execute(delete);
```

多条件：

```java
DeleteDef delete = delete(account)
        .where(
                account.age.lt(18)
                        .and(account.enabled.eq(0))
        );
```

## 18. 批量执行

```java
InsertDef[] inserts = {
        insertInto(account).valuesMap(row1),
        insertInto(account).valuesMap(row2)
};

List<int[]> results = flexMapper.execute(inserts);
List<int[]> batched = flexMapper.execute(inserts, 500);
```

更新同理：

```java
List<int[]> results = flexMapper.execute(updates);
List<int[]> batched = flexMapper.execute(updates, 500);
```

不传 `batchSize` 时默认 1000。

## 19. 结果映射

推荐显式列出查询列：

```java
select(account.id, account.name, account.age)
```

数据库列名和 Java 属性不一致时：

```java
select(
        account.id,
        account.display_name.as("displayName")
)
```

注意事项：

- `DefaultFlexMapper` 默认使用 `SimpleResultSetHandler`。
- 标量返回类型只能有一列。
- `Map.class` 返回列名到值的映射。
- 嵌套对象、关联集合应使用 `DefaultResultSetHandler`。

## 20. 参数安全、事务与装配

普通参数值通过 `TakeMarkInvokerStatement` 转为 JDBC `?`，不会直接拼接到 SQL：

```java
account.name.eq(userInput)
```

不要在排序、表名等结构位置接入未经校验的外部字符串。Flex 的结构参数有专门 API，不要把用户输入当表名或表达式传入。

Spring Boot 中 `FlexMapper`、`TemplateMapper`、`Mapper` 共享同一 Session：

```java
@Transactional
public void createOrder(Order order) {
    flexMapper.execute(insertInto(account)
            .columns(account.status)
            .values("ACTIVE"));
    templateMapper.updateNonById(order);
}
```

这些操作会加入同一事务。

## 21. 当前能力边界

Flex 主 API 收口到标准关系型 SQL。当前尚未提供链式入口的标准语法主要是命名
`WINDOW` 子句，后续可以按标准 SQL 语义补充。

以下数据库专属语法不进入 Flex 主 API：

- `INSERT ... ON DUPLICATE KEY UPDATE`
- `REPLACE INTO`
- `INSERT IGNORE` 与 MySQL INSERT 修饰符
- 多表 `UPDATE`
- `UPDATE / DELETE ... ORDER BY ... LIMIT`
- `SELECT ... INTO`
- `LOAD DATA INFILE`
- `MATCH ... AGAINST`
- optimizer hint 与 MySQL 版本化注释

这些能力继续通过 `@Mapper` 的 `@Sql`、`TemplateMapper` 或原生
`JdbcMapper` 使用，仍可享受 AST 解析和方言翻译：

```java
@Sql("select * from account where name regexp @arg(pattern)")
List<AccountView> search(@Param("pattern") String pattern);
```

数据库专属且不需要翻译的语句使用 `JdbcMapper`。

## 22. 常见问题

### 为什么 `select()` 找不到？

它由 `FunctionDef` 定义：

```java
import static com.dream.flex.def.FunctionDef.*;
```

### 为什么生成的是 `account.display_name` 而不是 `account.displayName`？

APT 字段名使用 `@Column` 中的数据库列名。

### 为什么传入 `null` 没有自动忽略？

Flex 是 SQL 构建器，不会擅自改变明确传入的条件。使用：

```java
account.name.eq(name).when(name != null)
```

### 为什么 `IN` 空集合导致 SQL 错误？

使用谓词重载保护：

```java
account.id.in(ids, values -> values != null && !values.isEmpty())
```

### 为什么方言阶段拒绝窗口或 JSON 函数？

这些函数只能在目标数据库支持对应语义时无损翻译。不要通过字符串拼接绕过，改用目标库 `@Sql` 或原生 `JdbcMapper`。

## 23. 完整综合示例

```java
QueryDef query = select(
        account.id,
        account.name,
        count(order.id).as("orderCount"),
        rowNumber()
                .over(
                        window()
                                .partitionBy(account.id)
                                .orderBy(account.id.desc())
                )
                .as("rn")
)
.from(
        account.leftJoin(order)
                .on(account.id.eq(order.account_id))
)
.where(
        account.status.eq(1)
                .and(account.name.like(keyword).when(keyword != null))
                .and(account.id.in(ids, values -> values != null && !values.isEmpty()))
)
.groupBy(
        account.id,
        account.name
)
.having(count(order.id).gt(0))
.orderBy(count(order.id).desc());

Page<AccountSummary> page = flexMapper.selectPage(
        query,
        AccountSummary.class,
        new Page<>(1, 20)
);
```

## 相关

- [SQL 函数与方言映射](/reference/sql-functions)
- [分页](/core/page)
- [字段映射规则](/core/mapping)
- [事务](/plugin/transaction)
- [集成方式](/guide/integration)
