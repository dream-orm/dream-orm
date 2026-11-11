---
description: "@Mapper 接口、@Sql 注解、@函数、动态 SQL @Provider 与手写 SQL 的插件行为。"
---

# Mapper 接口操作

最贴近 MyBatis 的用法：定义接口，把 SQL 写在注解里。`@Mapper` 接口由 `dream.mapperPackages` 扫描后注册为 Bean，可直接 `@Autowired`。

## 一个完整的 Mapper

```java
import com.dream.system.annotation.Mapper;
import com.dream.system.annotation.PageQuery;
import com.dream.system.annotation.Param;
import com.dream.system.annotation.Sql;
import com.dream.system.config.Page;

@Mapper
public interface AccountMapper {

    /** 查询单条：@*() 按返回类型推导查询列 */
    @Sql("select @*() from account where id=@?(id)")
    AccountView selectById(@Param("id") Integer id);

    /** 条件非空才拼接：@not 在参数为 null 或空串时整段去除 */
    @Sql("select @*() from account where @not(id>@?(account.id) and name like concat('%',@?(account.name),'%'))")
    List<AccountView> selectNotList(@Param("account") AccountView accountView);

    /** 分页：@PageQuery 指定分页参数名（默认 page） */
    @PageQuery
    @Sql("select id, count(id) from account where id>@?(id) group by id order by id")
    List<Map> selectPage(@Param("id") Integer id, @Param("page") Page page);

    /** 新增：@?(对象.属性) 支持属性路径 */
    @Sql("insert into account(id,name)values(@?(account.id),@?(account.name))")
    int insert(@Param("account") AccountView accountView);

    /** 批量删除：@foreach 展开为 ?,?,? */
    @Sql("delete from account where id in (@foreach(ids))")
    int deleteByIds(@Param("ids") List<Integer> ids);

    /** 批量插入：@foreach 双参数形式可用 item / index */
    @Sql("insert into account(id,name)values @foreach(list,(@?(item.id),@?(item.name)))")
    void insertMany(@Param("list") List<AccountView> accountViews);
}
```

`@Sql` 属性：

| 属性 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `value` | `String` | 必填 | SQL 语句 |
| `timeOut` | `int` | `0` | 查询超时秒数，最终作用于 `Statement.setQueryTimeout`；仅对查询生效 |

::: warning
属性名是 `timeOut`（大写 O），不是 `timeout`。
:::

## 内置 @函数

| 函数 | 作用 | 示例 |
| --- | --- | --- |
| `@?` | 生成预编译占位符 `?`，支持 `对象.属性` | `where id=@?(id)` |
| `@rep` | 参数值直接拼进 SQL，null 替换为空串 | `order by @rep(sort)` |
| `@foreach` | 遍历集合/数组，逗号连接；双参数形式提供 `item` / `index` | `in (@foreach(ids))` |
| `@non` | 参数为 `null` 时整段去除（空串保留），全空时以 `1=1` 占位 | `@non(name=@?(name))` |
| `@not` | 参数为 `null` 或空串时整段去除 | `@not(id>@?(id))` |
| `@between` | 生成 `column between ? and ?`，参数需长度 2 的集合/数组 | `@between(age, @?(ages))` |
| `@*` / `@*()` | 按返回类型推导查询列；`@*(表名)` 只取指定表的列 | `select @*() from account` |
| `@limit` / `@offset` | SQL 内联分页 | `@limit(sql, startRow, pageSize)` |
| `@insert` / `@insertMap` / `@insertMaps` | 按对象 / Map / Map 集合生成 insert | `@insert(account)` |

完整说明见 [内置 @函数](/reference/functions)。

::: danger `@rep` 是字符串拼接
不走预编译，只用于表名、排序字段、排序方向这类**不可参数化**的位置，且绝不要拼接外部输入。
:::

## 动态 SQL：@Provider

SQL 需要按参数拼装成不同语句时，交给一个 Provider 类生成：

```java
@Mapper
public interface ProviderAccountMapper {
    @Provider(type = AccountProvider.class)
    AccountView selectProvideById(@Param("id") int id);
}

public class AccountProvider {
    // 方法名与接口方法同名；也可用 @Provider(method = "xxx") 指定
    public String selectProvideById(Class type) {
        return "select @*() from account where id=@?(id)";
    }
}
```

`@Provider` 属性：`Class type()`（必填）、`String method() default ""`。Provider 返回的同样是 MySQL 语法的 SQL，会走完整的编译、注入、翻译链路。

需要更细的控制时，`ActionProvider` 接口提供 `initAction` / `loopAction` / `destroyAction` / `rowType` / `colType` / `timeOut` / `page` 等钩子，可实现「SQL 执行前、结果遍历、执行后」的自定义行为。

## 手写 SQL 也会被插件改写

`@Sql` 的 SQL 先编译成抽象树，`Inject` 在树上追加条件，最后才翻译。因此：

- 多租户、逻辑删除、数据权限、动态表名对 `@Sql` **同样生效**；
- SQL 里若已手写 `tenant_id = ?`，插件会再追加一次（结果正确但冗余）；
- `DebugListener` 打印的是注入 + 翻译后的最终 SQL，排查时以它为准。

## 相关

- [内置 @函数](/reference/functions)
- [Mapper 接口注解](/reference/annotations-mapper)
- [分页](/core/page)
- [方言与 SQL 翻译](/core/dialect)
