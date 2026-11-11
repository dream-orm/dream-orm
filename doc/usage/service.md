---
description: "IService 与 ServiceImpl 的泛型约定、方法清单、容器专用子类与注入方式。"
---

# IService 业务层

`IService` 把「列表视图 + 编辑视图」固定下来，业务层不必重复定义 `TemplateMapper` 调用。

## 泛型约定

```java
public interface IService<ListView, EditView>
```

- `ListView`：列表页返回数据类型
- `EditView`：编辑页返回数据类型

```java
public interface IAccountService extends IService<AccountView, AccountEditView> { }

@Service
public class AccountServiceImpl
        extends ServiceImpl<AccountView, AccountEditView>
        implements IAccountService { }
```

`ServiceImpl` 通过反射读取子类的泛型参数（`types[0] → listViewType`、`types[1] → editViewType`），因此必须**在继承时写明具体类型**，否则会抛「未发现范型」异常。

## 方法清单

| 方法 | 返回 | 使用的视图 |
| --- | --- | --- |
| `EditView selectById(Object id)` | 编辑视图 | `EditView` |
| `List<EditView> selectByIds(Collection<?> idList)` | 编辑视图集合 | `EditView` |
| `EditView selectOne(Object conditionObject)` | 编辑视图 | `EditView` |
| `List<ListView> selectList(Object conditionObject)` | 列表视图集合 | `ListView` |
| `Page<ListView> selectPage(Object conditionObject, Page page)` | 分页 | `ListView` |
| `Integer selectCount(Object conditionObject)` | 数量 | `ListView` |
| `int updateById(EditView view)` / `int updateNonById(EditView view)` | 影响行数 | `EditView` |
| `int insert(EditView view)` / `Object insertFetchKey(EditView view)` | 行数 / 主键 | `EditView` |
| `int deleteById(Object id)` / `int deleteByIds(Collection<?> idList)` | 影响行数 | `EditView` |
| `int delete(Object view)` | 影响行数 | 对象直接透传 |
| `boolean existById(Object id)` / `boolean exist(Object conditionObject)` | 是否存在 | `EditView` |
| `List<Object> batchInsert(Collection<EditView> viewList)` | 批量结果 | `EditView` |
| `List<Object> batchUpdateById(Collection<EditView> viewList)` | 批量结果 | `EditView` |

::: info
`delete(Object view)` 的参数是 `Object`（不是 `EditView`），实现里直接透传给 `templateMapper.delete(view)`。
:::

## 容器专用子类

`com.dream.template.service.ServiceImpl` 的构造器有两种：显式传 `TemplateMapper` + 两个视图类型，或只传 `TemplateMapper`（走泛型反射）。容器场景下用专用子类，由 setter 自动注入：

| 类 | 注入方式 |
| --- | --- |
| `com.dream.boot.impl.ServiceImpl<ListView, EditView>` | `@Autowired public void setTemplateMapper(TemplateMapper)` |
| `com.dream.solon.impl.ServiceImpl<ListView, EditView>` | `@Bean public void setTemplateMapper(TemplateMapper)` |

```java
// Spring Boot
@Service
public class AccountServiceImpl
        extends com.dream.boot.impl.ServiceImpl<AccountView, AccountEditView>
        implements IAccountService { }
```

::: warning
容器子类构造时传入的 `templateMapper` 是 `null`，必须等容器回调 setter 之后才可用 —— 不要在构造器里调用父类方法。
:::

## 相关

- [模板操作](/usage/template)
- [条件与排序](/reference/conditions)
- [数据填充与校验](/reference/validation)
