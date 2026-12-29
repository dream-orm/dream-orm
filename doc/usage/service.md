---
description: "IService 与 ServiceImpl 完整教程：泛型列表/编辑视图、方法转发、Spring/Solon 注入、条件查询、事务与扩展。"
---

# IService 业务层

`IService` 是 `TemplateMapper` 之上的业务层门面，将常用单表操作固定为接口，业务实现类不用重复编写转发代码。

它解决两个问题：

- 统一列表查询和编辑查询的返回类型；
- 把条件对象、分页、新增、更新、删除和批量操作集中到 Service。

## 1. 泛型模型

```java
public interface IService<ListView, EditView>
```

| 泛型 | 含义 |
| --- | --- |
| `ListView` | 列表页、分页、条件查询使用的返回类型 |
| `EditView` | 编辑页、详情、新增和更新使用的类型 |

例如：

```java
@View(Account.class)
public class AccountListView {
    private Long id;
    private String name;
}

@View(Account.class)
public class AccountEditView {
    private Long id;
    private String name;
    private Integer age;
    private String email;
}
```

接口：

```java
public interface AccountService
        extends IService<AccountListView, AccountEditView> {

    List<AccountListView> findEnabled();
}
```

## 2. Spring Boot 实现

使用 starter 提供的 `com.dream.boot.impl.ServiceImpl`：

```java
@Service
public class AccountServiceImpl
        extends com.dream.boot.impl.ServiceImpl<AccountListView, AccountEditView>
        implements AccountService {

    @Override
    public List<AccountListView> findEnabled() {
        AccountCondition condition = new AccountCondition();
        condition.setStatus(1);
        return selectList(condition);
    }
}
```

基类会在容器初始化阶段注入 `TemplateMapper`。

### 重要限制

容器子类在构造完成后才收到 `TemplateMapper`，不要在构造器里调用父类 CRUD 方法：

```java
public AccountServiceImpl() {
    // 错误：此时 templateMapper 尚未注入
    // selectList(null);
}
```

## 3. Solon 实现

```java
@Component
public class AccountServiceImpl
        extends com.dream.solon.impl.ServiceImpl<AccountListView, AccountEditView>
        implements AccountService {
}
```

Solon 插件通过对应构造和注入机制提供 `TemplateMapper`。

## 4. 不依赖容器

`com.dream.template.service.ServiceImpl` 提供两种构造方式。

### 4.1 显式传入类型

```java
public class AccountServiceImpl
        extends ServiceImpl<AccountListView, AccountEditView> {

    public AccountServiceImpl(TemplateMapper templateMapper) {
        super(
                templateMapper,
                AccountListView.class,
                AccountEditView.class
        );
    }
}
```

适合单元测试和手动装配。

### 4.2 通过父类泛型反射

```java
public class AccountServiceImpl
        extends ServiceImpl<AccountListView, AccountEditView> {

    public AccountServiceImpl(TemplateMapper templateMapper) {
        super(templateMapper);
    }
}
```

此方式要求当前类直接继承带具体泛型的 `ServiceImpl`。如果泛型被擦除或继承层次不符合预期，会抛出“未发现范型”。

## 5. IService 方法全集

| 方法 | 返回 | 使用的泛型 |
| --- | --- | --- |
| `selectById(Object id)` | `EditView` | `EditView` |
| `selectByIds(Collection<?> idList)` | `List<EditView>` | `EditView` |
| `selectOne(Object conditionObject)` | `EditView` | `EditView` |
| `selectList(Object conditionObject)` | `List<ListView>` | `ListView` |
| `selectPage(Object conditionObject, Page page)` | `Page<ListView>` | `ListView` |
| `selectCount(Object conditionObject)` | `Integer` | `ListView` |
| `updateById(EditView view)` | `int` | `EditView` |
| `updateNonNullById(EditView view)` | `int` | `EditView` |
| `insert(EditView view)` | `int` | `EditView` |
| `insertFetchKey(EditView view)` | `Object` | `EditView` |
| `deleteById(Object id)` | `int` | `EditView` |
| `deleteByIds(Collection<?> idList)` | `int` | `EditView` |
| `delete(Object view)` | `int` | 直接透传 |
| `existById(Object id)` | `boolean` | `EditView` |
| `exist(Object conditionObject)` | `boolean` | `EditView` |
| `batchInsert(Collection<EditView> viewList)` | `List<Object>` | `EditView` |
| `batchUpdateById(Collection<EditView> viewList)` | `List<Object>` | `EditView` |

## 6. 查询

### 6.1 按主键

```java
AccountEditView detail = accountService.selectById(100L);
```

返回 `EditView`。

### 6.2 按主键集合

```java
List<AccountEditView> details = accountService.selectByIds(ids);
```

### 6.3 单条条件查询

```java
AccountEditView detail = accountService.selectOne(condition);
```

超过一条结果时会抛异常；无结果返回 null。

### 6.4 列表查询

```java
List<AccountListView> rows = accountService.selectList(condition);
```

返回 `ListView`，适合只选择列表展示所需字段。

### 6.5 分页

```java
Page<AccountListView> page = accountService.selectPage(
        condition,
        new Page<>(1, 20)
);
```

返回泛型 `Page<ListView>`，页面数据字段为 `page.getRows()`，总数为 `page.getTotal()`。

### 6.6 数量与存在性

```java
Integer total = accountService.selectCount(condition);
boolean exists = accountService.exist(condition);
```

## 7. 写入

### 7.1 新增

```java
AccountEditView view = new AccountEditView();
view.setName("Alice");

int rows = accountService.insert(view);
Object id = accountService.insertFetchKey(view);
```

### 7.2 更新

```java
view.setId(100L);

accountService.updateById(view);     // 全量更新非主键列
accountService.updateNonNullById(view);  // 只更新非空字段
```

### 7.3 删除

```java
accountService.deleteById(100L);
accountService.deleteByIds(ids);
accountService.delete(editView);
```

`delete(editView)` 同时执行对象字段校验。

### 7.4 批量

```java
List<Object> inserted = accountService.batchInsert(views);
List<Object> updated = accountService.batchUpdateById(views);
```

## 8. 条件对象

Service 的 `conditionObject` 直接传给 `TemplateMapper`，可以使用注解条件类：

```java
public class AccountCondition {
    @Conditional(value = EqCondition.class)
    private Integer status;

    @Conditional(value = ContainsCondition.class, or = true)
    private String name;

    @Sort(value = Order.DESC, column = "id")
    private String sort;
}
```

```java
AccountCondition condition = new AccountCondition();
condition.setStatus(1);
condition.setName("Alice");

Page<AccountListView> page =
        accountService.selectPage(condition, new Page<>(1, 20));
```

条件字段、空值过滤和 OR 分组规则见 [条件与排序](/reference/conditions)。

## 9. 校验与包装

`Insert`、`Update`、`Delete` 以及批量写入会进入模板校验和 Wrapper 流程；各校验器与 Wrapper 会根据当前 `Command` 和 `WrapType` 决定是否生效：

```java
@View(Account.class)
public class AccountEditView {
    @NotNull(msg = "主键不能为空")
    private Long id;

    @NotBlank(msg = "名称不能为空")
    private String name;

    @Wrap("0")
    private Integer status;
}
```

校验失败抛 `ValidatedRunTimeException`。详细规则见 [数据填充与校验](/reference/validation)。

## 10. 事务

Service 服务类可以直接使用 Spring/Solon 事务注解。所有方法最终调用同一个 `TemplateMapper` 和 Session：

```java
@Transactional
public void createAndAudit(AccountEditView view, AuditView audit) {
    Object id = insertFetchKey(view);
    templateMapper.insert(audit);
}
```

也可以混合使用其他入口：

```java
@Transactional
public void create(AccountEditView view) {
    insert(view);
    jdbcMapper.execute("insert into audit_log(...) values(...)");
    flexMapper.execute(insertInto(auditLog).valuesMap(values));
}
```

只要由同一数据源和 Session 提供，就处于同一事务。

## 11. 扩展业务方法

在自定义接口中加入查询或业务操作，并调用基类 `selectList`、`insertFetchKey` 等方法：

```java
public interface AccountService
        extends IService<AccountListView, AccountEditView> {

    List<AccountListView> findEnabled();

    AccountEditView createAccount(String name);
}

@Service
public class AccountServiceImpl
        extends com.dream.boot.impl.ServiceImpl<AccountListView, AccountEditView>
        implements AccountService {

    @Override
    public List<AccountListView> findEnabled() {
        AccountCondition condition = new AccountCondition();
        condition.setStatus(1);
        return selectList(condition);
    }

    @Override
    @Transactional
    public AccountEditView createAccount(String name) {
        AccountEditView view = new AccountEditView();
        view.setName(name);
        view.setStatus(1);
        insertFetchKey(view);
        return view;
    }
}
```

## 12. 与 TemplateMapper 的选择

| 场景 | 建议 |
| --- | --- |
| Controller 直接调用 Mapper | 使用 `TemplateMapper` |
| 需要统一列表/详情模型 | 使用 `IService` + `ServiceImpl` |
| 需要业务编排和事务 | 使用 `IService` |
| 单元测试注入 | 使用显式类型构造器 |
| 容器应用 | 使用专用 `ServiceImpl` 子类 |

## 13. 常见问题

### 启动时报“未发现范型”

检查是否为 `ServiceImpl` 写了两个具体类型参数，并且不要让实现类变成原始类型或泛型占位符。

### 构造器中调用 CRUD 报空指针

Spring/Solon 专用 `ServiceImpl` 在 setter 注入完成后才能使用 `templateMapper`。不要在构造器中调用 CRUD。

### 列表返回了编辑视图类型

检查泛型顺序：

```text
IService<ListView, EditView>
```

第一个是列表视图，第二个是编辑视图。

### `selectPage` 的 `getRows()` 类型

`IService` 层返回 `Page<ListView>`，所以行类型是 `ListView`。

## 相关

- [模板操作](/usage/template)
- [条件与排序](/reference/conditions)
- [数据填充与校验](/reference/validation)
- [事务](/plugin/transaction)
