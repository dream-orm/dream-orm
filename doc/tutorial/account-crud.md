---
description: "完整账号管理教程：使用 TemplateMapper 完成账号新增、详情、修改、删除、校验、主键回填和异常处理。"
---

# 从零完成账号管理 CRUD

这一篇用 `TemplateMapper` 完成账号管理中最常见的单表操作。你不需要写 SQL，只需要提供表类、视图对象和少量注解。

完成后，业务层具备以下能力：

- 新增账号并拿到数据库生成的主键；
- 按主键查询详情；
- 只修改请求中提交的字段；
- 分页查询账号列表；
- 按主键删除账号；
- 在写入前执行字段校验和唯一性检查。

## 1. 确认依赖与扫描范围

在 Spring Boot 项目中引入：

```xml
<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-spring-boot-starter</artifactId>
    <version>1.5.0</version>
</dependency>
```

在 `application.yml` 中配置数据源、扫描包和开发期 SQL 日志：

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/demo
    username: root
    password: root

dream:
  tablePackages:
    - com.example.account.domain
  mapperPackages:
    - com.example.account.mapper
  listeners:
    - com.dream.drive.listener.DebugListener
```

本教程只使用 `TemplateMapper`，因此暂时不需要定义 Mapper 接口。`tablePackages` 仍需指向包含 `@Table` 与 `@View` 类的包。

先在数据库中执行[实战教程](/tutorial/)里的 `account` 建表语句。

## 2. 定义表类

表类描述数据库真实字段，供模板操作生成 SQL 和映射结果。

```java
package com.example.account.domain;

import com.dream.system.annotation.Column;
import com.dream.system.annotation.Id;
import com.dream.system.annotation.Table;

import java.time.LocalDateTime;

@Table("account")
public class Account {
    @Id
    @Column("id")
    private Long id;

    @Column("name")
    private String name;

    @Column("email")
    private String email;

    @Column("age")
    private Integer age;

    @Column("status")
    private Integer status;

    @Column("tenant_id")
    private Long tenantId;

    @Column("del_flag")
    private Integer delFlag;

    @Column("created_at")
    private LocalDateTime createdAt;

    // getter / setter 省略
}
```

需要特别注意：

- `@Table("account")` 中的值是 SQL 表名。
- `@Id` 只能标在表类主键字段上。
- 后续启用多租户和逻辑删除时，`tenant_id`、`del_flag` 必须出现在表类中，插件才能识别该表。
- Java 字段名为 `tenantId`、`delFlag`，数据库列名通过 `@Column` 显式指定。

如果字段名与列名完全一致，`@Column` 可以省略；示例仍显式声明，便于从代码直接看清数据库结构。

## 3. 拆分查询视图与编辑视图

视图类不是另一张表，它只描述某次操作需要读取或提交哪些字段。把查询模型和写入模型拆开，可以减少无关字段，也便于分别添加校验规则。

### 3.1 列表视图

```java
package com.example.account.domain;

import com.dream.system.annotation.View;

import java.time.LocalDateTime;

@View(Account.class)
public class AccountListView {
    private Long id;
    private String name;
    private String email;
    private Integer age;
    private Integer status;
    private LocalDateTime createdAt;

    // getter / setter 省略
}
```

模板查询会按 `AccountListView` 中出现的字段生成 SELECT 列。`tenantId` 和 `delFlag` 没有放进列表视图，因此不会返回给前端。

### 3.2 编辑视图

```java
package com.example.account.domain;

import com.dream.system.annotation.View;
import com.dream.template.annotation.validate.Length;
import com.dream.template.annotation.validate.NotBlank;
import com.dream.template.annotation.validate.NotExist;
import com.dream.template.annotation.validate.Range;

@View(Account.class)
public class AccountEditView {
    private Long id;

    @NotBlank(msg = "账号名称不能为空")
    @Length(msg = "账号名称长度必须在 2 到 64 之间", min = 2, max = 64)
    private String name;

    @NotExist(msg = "邮箱已经被使用")
    private String email;

    @Range(msg = "年龄必须在 0 到 150 之间", min = 0, max = 150)
    private Integer age;

    @Range(msg = "状态只能是 0 或 1", min = 0, max = 1)
    private Integer status;

    // getter / setter 省略
}
```

这里有三条容易忽略的规则：

1. 所有内置校验注解都必须填写 `msg`。
2. `@NotExist` 只在插入前执行，更新时不会执行。修改邮箱时的唯一性检查需要自行查询，并将当前主键排除。
3. `id` 在新增时为空，在更新时必须有值，因此没有给它添加 `@NotNull`。更新方法要显式检查主键。

校验失败时框架会抛出 `ValidatedRunTimeException`，异常消息就是注解中的 `msg`。在 Web 层统一捕获它，即可返回可读的参数错误。

## 4. 准备空的列表查询对象

当前只需要分页查询全部账号，先建立一个没有业务筛选字段的查询对象：

```java
package com.example.account.domain;

import com.dream.template.annotation.Order;
import com.dream.template.annotation.Sort;

public class AccountQuery {
    @Sort(value = Order.DESC, column = "id")
    private String fixedSort;

    // getter / setter 省略
}
```

`@Sort` 声明固定排序，不接收客户端传入的列名。下一篇会继续在这个类中增加状态、名称、邮箱、年龄和时间条件。

## 5. 编写账号业务服务

业务服务负责参数检查、调用 `TemplateMapper`，以及明确返回结果的业务含义。

```java
package com.example.account.service;

import com.dream.system.config.Page;
import com.dream.template.mapper.TemplateMapper;
import com.example.account.domain.AccountEditView;
import com.example.account.domain.AccountListView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountApplicationService {

    private final TemplateMapper templateMapper;

    public AccountApplicationService(TemplateMapper templateMapper) {
        this.templateMapper = templateMapper;
    }

    @Transactional
    public Long create(AccountEditView command) {
        Object key = templateMapper.insertFetchKey(command);
        if (!(key instanceof Number)) {
            throw new IllegalStateException("account 主键不是数值类型");
        }
        return ((Number) key).longValue();
    }

    public AccountEditView detail(Long id) {
        if (id == null) {
            return null;
        }
        return templateMapper.selectById(AccountEditView.class, id);
    }

    public Page<AccountListView> page(int pageNum, int pageSize) {
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        return templateMapper.selectPage(
                AccountListView.class,
                new AccountQuery(),
                new Page<>(safePageNum, safePageSize)
        );
    }

    @Transactional
    public boolean update(AccountEditView command) {
        if (command.getId() == null) {
            throw new IllegalArgumentException("更新账号时必须提供 id");
        }
        return templateMapper.updateNonNullById(command) == 1;
    }

    @Transactional
    public boolean delete(Long id) {
        return templateMapper.deleteById(AccountEditView.class, id) == 1;
    }
}
```

### 为什么新增使用 `insertFetchKey`

`insert` 只返回受影响行数。`insertFetchKey` 会在插入后把生成的主键回填到传入对象，并把主键作为方法返回值。因此新增接口可以立即获得账号 ID。

### 为什么修改使用 `updateNonNullById`

`updateNonNullById` 只更新值不为 `null` 的字段。前端只提交 `id` 与 `name` 时，`email`、`age` 和 `status` 不会被改成 `null`。

如果业务要求“未提交字段也要清空”，应使用 `updateById`。这两种方法表达的是不同语义，不应互换。

### 为什么在写操作上加事务

示例中的单条语句可以由框架自动管理，但真实的账号创建通常会同时写角色、审计日志或初始化配置。事务注解应放在完整业务动作的外层，让多条 SQL 使用同一个连接。

## 6. 验证新增与查询

调用新增后，观察返回值和回填结果：

```java
AccountEditView command = new AccountEditView();
command.setName("Alice");
command.setEmail("alice@example.com");
command.setAge(28);
command.setStatus(1);

Long id = accountService.create(command);
AccountEditView saved = accountService.detail(id);

System.out.println(id);
System.out.println(saved.getName());
```

`DebugListener` 会输出类似结果：

```text
语句：insert into `account`(`name`,`email`,`age`,`status`) values (?,?,?,?)
参数：[Alice, alice@example.com, 28, 1]
```

随后查询详情：

```text
语句：select `account`.`id`,`account`.`name`,`account`.`email`,
      `account`.`age`,`account`.`status`
      from `account` where `account`.`id`=?
参数：[1]
```

实际 SQL 会根据目标数据库方言生成。这里的重点是：业务代码没有出现任何 SQL 字符串。

## 7. 验证更新和删除

只修改名称：

```java
AccountEditView patch = new AccountEditView();
patch.setId(id);
patch.setName("Alice Chen");

boolean updated = accountService.update(patch);
boolean deleted = accountService.delete(id);
```

预期结果：

- `updated` 为 `true`，表示匹配主键并更新了一条记录；
- `deleted` 为 `true`，表示匹配主键并删除了一条记录；
- 再次查询已删除 ID 时返回 `null`。

不要只看框架是否抛异常。业务方法应检查返回值为 `0` 的情况，再决定提示“记录不存在”“已被他人处理”还是执行重试。

## 8. 常用扩展

### 批量新增

```java
List<AccountEditView> commands = Arrays.asList(first, second, third);
List<Object> keys = templateMapper.batchInsert(commands);
```

批量插入仍会按配置执行字段校验和填充。空集合返回空列表，不会执行 SQL。

### 判断记录是否存在

```java
boolean exists = templateMapper.existById(AccountEditView.class, id);
```

### 返回 Map

不需要固定 DTO 的临时查询，可以使用 `Map<String, Object>` 作为结果类型。正式业务接口仍建议使用视图类，字段更清楚，也更容易做结果约束。

## 9. 常见问题

| 现象 | 优先检查 |
| --- | --- |
| 查询结果少了字段 | 视图类是否有该字段，表类是否用 `@Column` 映射了对应列 |
| 新增后主键仍为空 | 是否误用了 `insert`，以及数据库是否配置自增或主键策略 |
| 更新时其它字段被清空 | 是否把部分更新写成了 `updateById` |
| 新增时提示名称已存在 | `@NotExist` 在插入前检查了对应列 |
| 删除返回 `false` | 主键不存在，或后续启用逻辑删除后记录已处于删除状态 |
| 校验没有执行 | 写入参数是否为带校验注解的 `@View` 类型 |

## 下一步

当前列表只按主键查询全部数据。下一节在同一个服务上加入搜索条件、年龄区间、创建时间范围、稳定排序和分页结果说明：

[继续阅读：条件查询与分页](/tutorial/query-and-page)

相关参考：

- [模板操作](/usage/template)
- [数据填充与校验](/reference/validation)
- [表类与视图类](/core/table-view)
