---
description: "@Mapper、@Sql、@Param、@Provider、@PageQuery、@Processor 的属性与默认值。"
---

# Mapper 接口注解

位于 `com.dream.system.annotation`，用于声明可执行接口与 SQL。

| 注解 | Target | 属性（类型 / 默认值） | 说明 |
| --- | --- | --- | --- |
| `@Mapper` | `TYPE` | 无 | 声明为可执行 Mapper，配合 `dream.mapperPackages` 扫描注册 |
| `@Sql` | `METHOD` | `String value()` **必填**、`int timeOut() default 0` | 方法对应的 SQL；`timeOut` 只作用于查询 |
| `@Param` | `PARAMETER` | `String value()` **必填** | 参数名，SQL 中用 `@arg(参数名)` 引用 |
| `@Provider` | `METHOD` | `Class type()` **必填**、`String method() default ""` | SQL 由指定类的同名方法（或 method 指定）动态提供 |
| `@PageQuery` | `METHOD` | `String value() default "page"` | 开启分页，值为分页参数名 |
| `@Processor` | `ANNOTATION_TYPE` | `Class<? extends ActionProcessor> value()` **必填** | 字段注解上声明结果处理器 |

## @Mapper / @Sql / @Param

```java
@Mapper
public interface AccountMapper {
    @Sql("select @*() from account where id=@arg(id)")
    AccountView selectById(@Param("id") Integer id);
}
```

- `@arg(对象.属性)` 支持属性路径，如 `@arg(account.name)`；
- `timeOut` 最终作用于 `Statement.setQueryTimeout`，属性名是 `timeOut`（大写 O）；
- 扫描到的 Mapper 接口会被注册为 Bean，可直接 `@Autowired`。

## @PageQuery

```java
@PageQuery                       // 参数名默认 "page"
List<Map> selectPage(@Param("id") Integer id, @Param("page") Page page);

@PageQuery("p")                  // 自定义参数名
List<Map> selectPage(@Param("id") Integer id, @Param("p") Page page);
```

参数名必须与 `@Param` 一致，否则分页不会生效。见 [分页](/core/page)。

## @Provider

```java
@Mapper
public interface ProviderAccountMapper {
    @Provider(type = AccountProvider.class)
    AccountView selectProvideById(@Param("id") int id);
}

public class AccountProvider {
    public String selectProvideById(Class type) {
        return "select @*() from account where id=@arg(id)";
    }
}
```

`type` 是 `Class`（原始类型，必填）；`method` 省略时取与接口方法同名的方法。Provider 返回的 SQL 同样按 MySQL 语法书写，会走完整的编译、注入、翻译链路。

## @Processor

只能标在**注解类型**上，值为 `ActionProcessor` 实现：

```java
@Processor(FetchActionProcessor.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Fetch {
    String value();
    boolean reuse() default true;
}
```

内置 `@Fetch` 即通过该元注解绑定 `FetchActionProcessor`，自定义字段注解也可同样指定处理器。见 [字段拦截](/plugin/processor)。

## 其它模块

| 注解 | 位置 | 说明 |
| --- | --- | --- |
| `@Tag` | `com.dream.tdengine.annotation.Tag` | TDengine 标签字段，`String value() default ""` + `int jdbcType() default Types.NULL` |
| `@EnableFlexAPT` | `com.dream.flex.annotation.EnableFlexAPT` | 开启链式字段定义生成 |
| `@Share` / `@EnableShare` | `com.dream.mate.share.*` / `com.dream.boot.share.*` | 多数据源路由 |
| `@Conditional` / `@Sort` / `@Wrap` | `com.dream.template.annotation.*` | 模板操作的条件与填充 |

## 相关

- [Mapper 接口操作](/usage/mapper)
- [分页](/core/page)
- [内置 @函数](/reference/functions)
