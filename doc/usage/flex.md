---
description: "@EnableFlexAPT 编译期生成规则、FunctionDef 静态入口、FlexMapper 方法与链式写法示例。"
---

# 链式操作（Flex）

链式 API 把 SQL 写法与 Java 调用顺序一一对应：`select → from → where → group by → having → order by → limit`。字段定义由编译期注解处理器生成，因此列名不是字符串常量。

## 第一步：开启 APT

在启动类上加 `@EnableFlexAPT`（`com.dream.flex.annotation.EnableFlexAPT`）：

```java
@EnableFlexAPT
@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
```

| 属性 | 默认值 | 说明 |
| --- | --- | --- |
| `classSuffix` | `"Def"` | 生成类的后缀，`Account` → `AccountDef` |
| `dir` | `"../def"` | 生成类所在目录，相对实体类包，支持 `./`、`../`、`/` |

生成规则（`DreamFlexProcessor`）：

- **只处理 `@Table` 类**（`getSupportedAnnotationTypes()` 仅注册 `Table.class`）；
- 类名 = 实体类简单名 + `classSuffix`，即 `AccountDef`；
- 静态实例字段名 = 表名，即 `public static final AccountDef account = new AccountDef();`；
- 每个字段生成 `ColumnDef`，字段名 = 列名，如 `account.id`、`account.tenant_id`；
- 实体在 `com.demo.table`、默认 `dir="../def"` → 生成到 `com.demo.def`。

## 第二步：静态导入并使用

```java
import static com.dream.flex.def.FunctionDef.*;
import static com.dream.demo.def.AccountDef.account;

@Autowired
private FlexMapper flexMapper;

// 查询
QueryDef query = select(account.id, account.name)
        .from(account)
        .where(account.id.eq(1));
AccountView one = flexMapper.selectOne(query, AccountView.class);

List<AccountView> list = flexMapper.selectList(query, AccountView.class);
Page<AccountView> page = flexMapper.selectPage(query, AccountView.class, new Page<>(1, 10));

// 新增
InsertDef insertDef = insertInto(account)
        .columns(account.name, account.age)
        .values("moxa", 18);
flexMapper.execute(insertDef);

// 更新
UpdateDef updateDef = update(account)
        .set(account.age, account.age.add(1))
        .set(account.name, "accountName")
        .where(account.id.eq(1));
flexMapper.execute(updateDef);

// 删除
DeleteDef deleteDef = delete(account).where(account.id.eq(1));
flexMapper.execute(deleteDef);
```

::: danger 静态入口在 FunctionDef，不在 QueryDef
`QueryDef` / `InsertDef` / `UpdateDef` / `DeleteDef` 是**只有两个方法的结果接口**（`creatorFactory()` 与 `statement()`），没有任何静态构造方法。`select()`、`update()`、`delete()`、`insertInto()` 全部来自 `com.dream.flex.def.FunctionDef`，需要 `import static com.dream.flex.def.FunctionDef.*;`。
:::

## FlexMapper 方法

接口 `com.dream.flex.mapper.FlexMapper`：

| 方法 | 说明 |
| --- | --- |
| `<T> T selectOne(QueryDef queryDef, Class<T> type)` | 查询一条 |
| `<T> List<T> selectList(QueryDef queryDef, Class<T> type)` | 查询集合 |
| `<T> Page<T> selectPage(QueryDef queryDef, Class<T> type, Page page)` | 分页查询 |
| `boolean exists(QueryDef queryDef)` | 是否存在 |
| `int execute(InsertDef insertDef)` | 插入 |
| `List<int[]> execute(InsertDef[] list, int batchSize)` | 批量插入（无 batchSize 的重载默认 1000） |
| `int execute(UpdateDef updateDef)` | 更新 |
| `List<int[]> execute(UpdateDef[] list, int batchSize)` | 批量更新（默认 1000） |
| `int execute(DeleteDef deleteDef)` | 删除 |

实现类 `DefaultFlexMapper`，构造器 `DefaultFlexMapper(Session)` 或 `DefaultFlexMapper(Session, ResultSetHandler)`。

## 表达能力

`FunctionDef` 约 89 个 SQL 函数名、104 个不同静态方法名、234 个 `public static` 重载，覆盖 MySQL 常见函数（`group_concat`、`find_in_set`、`date_format`、`ifnull` 等），并支持：

- `case_()` / `case_(ColumnDef)` 构造 case when
- `TableDef.leftJoin / rightJoin / innerJoin`
- `UnionDef.union(QueryDef)` / `unionAll(QueryDef)`
- 子查询、`exists` / `notExists`、`for update`

不够用时可仿照 `FunctionDef` 自定义扩展，或通过 `dream.myFunctionFactory` 替换函数工厂。

## 已删除的写法

| 旧 API | 现状 |
| --- | --- |
| `FlexChainMapper` / flexchain | v1.4.0 已删除 |
| `Query` / `Update` / `Delete` / `Insert` 类型 | 现为 `QueryDef` / `UpdateDef` / `DeleteDef` / `InsertDef` |
| `flexMapper.update(...)` / `insert(...)` | 统一为 `execute(...)` 重载 |
| `WHITE_SET` 字段 | 源码中已不存在 |

## 相关

- [分页](/core/page)
- [字段映射规则](/core/mapping)
- [集成方式](/guide/integration)
