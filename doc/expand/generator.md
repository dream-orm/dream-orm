---
description: "dream-orm-generator 的 GeneratorHandler 全部方法、生成内容、模板覆写与运行示例。"
---

# 代码生成器

`dream-orm-generator` 按数据库表生成实体、视图、Service、Controller 等骨架代码，模板可替换。该模块**不在 starter 传递依赖中**，需要显式引入：

```xml
<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-generator</artifactId>
    <version>1.4.3</version>
</dependency>
```

## 入口

```java
new Generator(dataSource, new MyGeneratorHandler()).generate();
```

`com.dream.generator.Generator` 只有构造器 `Generator(DataSource, GeneratorHandler)` 与 `public void generate()`，类内没有 `main`，需要从测试类或自己的入口调用。

## GeneratorHandler

`com.dream.generator.GeneratorHandler` 共 19 个方法：

| 类别 | 方法 | 默认 | 说明 |
| --- | --- | --- | --- |
| 基础 | `String author()` | 抽象 | 作者名，写入类注释 |
| 基础 | `String sourceDir()` | 抽象 | 生成目录 |
| 基础 | `String dateTime()` | `yyyy-MM-dd HH:mm:ss` | 生成时间 |
| 基础 | `boolean override(String table)` | `false` | 同名文件是否覆盖 |
| 基础 | `boolean support(String table)` | 抽象 | 哪些表参与生成 |
| 命名 | `controllerClassName(String table)` | 抽象 | Controller 全类名 |
| 命名 | `serviceClassName(String table)` | 抽象 | Service 接口全类名 |
| 命名 | `serviceImplClassName(String table)` | 抽象 | Service 实现全类名 |
| 命名 | `tableClassName(String table)` | 抽象 | 表实体全类名 |
| 命名 | `voClassName(String table)` | 抽象 | VO 全类名 |
| 命名 | `boClassName(String table)` | 抽象 | BO 全类名 |
| 命名 | `dtoClassName(String table)` | 抽象 | DTO 全类名 |
| 模板 | `InputStream tableTemplate()` | `./template/table.ftl` | 表实体模板 |
| 模板 | `InputStream voTemplate()` | `./template/vo.ftl` | VO 模板 |
| 模板 | `InputStream boTemplate()` | `./template/bo.ftl` | BO 模板 |
| 模板 | `InputStream dtoTemplate()` | `./template/dto.ftl` | DTO 模板 |
| 模板 | `InputStream serviceTemplate()` | `./template/service.ftl` | Service 模板 |
| 模板 | `InputStream serviceImplTemplate()` | `./template/serviceImpl.ftl` | ServiceImpl 模板 |
| 模板 | `InputStream controllerTemplate()` | `./template/controller.ftl` | Controller 模板 |

::: info
旧文档只列了 12 个方法，漏掉了 7 个 `xxxTemplate()`。要自定义生成内容的版式，覆写对应的 `InputStream` 方法即可。
:::

## AbstractGeneratorHandler

`com.dream.generator.AbstractGeneratorHandler` 实现了 7 个 `*ClassName` 方法，只需再提供：

```java
public class MyGeneratorHandler extends AbstractGeneratorHandler {
    @Override
    protected String basePackage() {
        return "com.example.demo";
    }

    @Override
    public String author() {
        return "moxa";
    }

    @Override
    public String sourceDir() {
        return "src/main/java";
    }

    @Override
    public boolean support(String table) {
        return table.startsWith("sys_");
    }
}
```

`className(String table)` 会把下划线表名转成大驼峰；`moduleName(String table)` 默认返回 `null`。默认命名规则大致为 `<basePackage>.controller.XxxController`、`.service.IXxxService`、`.table.Xxx`、`.view.XxxVo/XxxBo/XxxDto`。

## 生成内容

对每张 `support(table) == true` 的表，`generate()` 按 `sourceDir + 全类名路径` 生成 7 个文件：

| 模板 | 产物 |
| --- | --- |
| `table.ftl` | `Xxx`（`@Table` 实体） |
| `vo.ftl` | `XxxVo` |
| `bo.ftl` | `XxxBo` |
| `dto.ftl` | `XxxDto` |
| `service.ftl` | `IXxxService` |
| `serviceImpl.ftl` | `XxxServiceImpl` |
| `controller.ftl` | `XxxController` |

文件已存在且 `override(table)` 为 `false` 时跳过，不会覆盖已有代码。

## 运行示例

参考 `dream-orm-hello-world/dream-orm-hello-world-generator` 模块：

```java
HikariDataSource dataSource = new HikariDataSource();
dataSource.setJdbcUrl("jdbc:mysql://localhost:3306/demo");
dataSource.setUsername("root");
dataSource.setPassword("123456");

new Generator(dataSource, new GeneratorHandlerImpl()).generate();
```

::: warning
示例模块 `dream-orm-hello-world` 的父 pom 使用 `dream-orm.version = 1.4.2`，`hello-springboot3` 子模块写死 `1.4.0`，均落后于根 pom 的 `1.4.3`。在自己的项目里请以 `1.4.3` 为准。
:::

## 相关

- [表类与视图类](/core/table-view)
- [IService 业务层](/usage/service)
- [生态](/ecology/)
