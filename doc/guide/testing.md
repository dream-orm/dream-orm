---
description: "dream-orm-tests 测试结构、SQL 语法契约测试方法、Spring Boot 2/3/4 冒烟与回归命令。"
---

# 测试指南

所有正式自动化测试统一放在 `dream-orm-tests`。该模块不发布制品，用于覆盖解析器、方言翻译、系统执行链路、模板、Flex、插件、JDBC、框架集成和代码生成器。

## 测试模块分布

| 目录 | 覆盖内容 |
| --- | --- |
| `antlr` | SQL 解析、AST、MySQL 扩展语法、方言翻译矩阵和契约测试 |
| `integration` | H2/SQLite 上的完整 Session / Mapper / 模板 / 事务链路，以及可选的 MySQL/PostgreSQL 容器 DDL 测试 |
| `system` | 类型转换、映射模型、缓存、Session、方言编译、Invoker 和表元数据 |
| `template` | 条件、校验、Wrapper、Sequence 和模板元数据 |
| `flex` | 链式定义、函数矩阵和变更语句 |
| `mate` | 多租户、数据权限、逻辑删除、乐观锁、动态表名等插件 |
| `jdbc` | Statement 组件、参数绑定和行映射 |
| `drive` | 事务管理、审计/调试监听器、版本缓存 |
| `framework` | Spring、Spring Boot、Solon 自动配置 |
| `tdengine` | TDengine 方言与链式函数 |
| `generator` | 数据库元数据和生成器逻辑 |
| `util` | 反射、对象包装、资源扫描 |

## 运行测试

日常回归直接构建测试模块及其依赖：

```bash
mvn -pl dream-orm-tests -am test
```

只运行一个测试类：

```bash
mvn -pl dream-orm-tests -am \
  -Dtest=SqlMysqlOperationalSyntaxTest \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test
```

`-Dsurefire.failIfNoSpecifiedTests=false` 用于跳过上游模块中没有匹配测试类的 Surefire 执行。

### Spring Boot 冒烟测试

默认 profile 使用 Spring Boot 2.7：

```bash
mvn -pl dream-orm-tests -am \
  -Dtest=SpringBootStarterSmokeTest \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test
```

Spring Boot 3 需要 JDK 17+：

```bash
mvn -Pspring-boot-3 -pl dream-orm-tests -am \
  -Dtest=SpringBootStarterSmokeTest \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test
```

Spring Boot 4 需要 JDK 17+：

```bash
mvn -Pspring-boot-4 -pl dream-orm-tests -am \
  -Dtest=SpringBootStarterSmokeTest \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test
```

冒烟测试覆盖 `DreamConfig`、自动配置、包扫描、Mapper 注册、Template/Flex/JdbcMapper 共用 Session、H2 读写和 Spring 事务提交/回滚。

### MySQL / PostgreSQL DDL 容器测试

DDL 方言的容器测试默认关闭。安装 Docker 后使用：

```bash
mvn -Pddl-integration -pl dream-orm-tests -am \
  -Dtest=DdlContainerIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

测试会启动 MySQL 8.4 与 PostgreSQL 16，验证生成列、表达式默认值、IDENTITY、`MODIFY COLUMN`、视图、函数索引、索引选项、`CHECK ENFORCED`、分区、`CREATE TABLE ... LIKE`、CTAS 和 `RENAME TABLE`。macOS Docker Desktop 若未被自动识别，可设置：

```bash
export DOCKER_HOST=unix://$HOME/.docker/run/docker.sock
```

## SQL 语法测试规范

新增一条 SQL 语法时，不应只验证“能解析”。完整改动应覆盖以下层次：

1. **AST 与解析结果**：重要节点断言字段、标志位或克隆/缓存行为。
2. **MySQL 渲染**：验证规范化空格、关键字、标识符引用和子句顺序。
3. **参数扫描**：包含 `@?()` 时检查占位符与参数名顺序一致。
4. **方言边界**：能无损翻译的方言验证输出；不能翻译的方言断言抛出 `AntlrException`。
5. **非法语法**：缺少关键字、括号、列名或表达式时，断言错误信息包含 `SQL语法错误`。
6. **执行链路**：语法能在 H2 执行时补集成测试；MySQL 专属语句可验证编译后的 `Command`、表集合与最终 SQL。

### 直接翻译测试

只验证方言输出时，使用普通 `?` 作为占位符，不要把渲染参数与方言测试混在一起：

```java
@Test
void rendersMysqlExtension() throws Exception {
    String sql = translate(
            "SELECT JSON_OBJECT('id', `id`) FROM `account`",
            new ToMySQL()
    );
    assertEquals(
            "SELECT JSON_OBJECT('id', `id`) FROM `account`",
            sql
    );
}
```

### 参数扫描测试

验证 `@?()` 时必须构造 `Assist`，提供 `ObjectWrapper` 和当前 `PackageStatement`：

```java
PackageStatement statement = parse(
        "SELECT JSON_VALUE(@?(payload), @?(path)) FROM `account`"
);

Map<String, Object> args = new HashMap<>();
args.put("payload", "{}");
args.put("path", "$.name");

Map<Class, Object> custom = new HashMap<>();
custom.put(ObjectWrapper.class, ObjectWrapper.wrapper(args));
custom.put(PackageStatement.class, statement);

Assist assist = new Assist(new DefaultInvokerFactory(), custom);
String sql = new ToMySQL().toStr(statement, assist, null);
```

然后同时断言最终 SQL 中的 `?` 顺序和 `MarkInvoker.getParamInfoList()` 中的参数名顺序。遇到 `@*()`、`@foreach()`、`@non()` 或查询子句重排时，参数顺序测试尤其重要。

## 方言契约测试

方言测试应同时覆盖正向和负向路径：

```java
@Test
void translatesPortableFeatureAndRejectsUnsupportedDialect() {
    assertEquals(
            "SELECT \"id\" FROM \"account\" FOR SHARE",
            translate(
                    "SELECT `id` FROM `account` FOR SHARE",
                    new ToPostgreSQL()
            )
    );
    assertThrows(
            AntlrException.class,
            () -> translate(
                    "SELECT `id` FROM `account` FOR SHARE",
                    new ToSQLServer()
            )
    );
}
```

需要覆盖的核心方言实例：

- `ToMySQL`
- `ToDoris` / `ToStarRocks`
- `ToSQLite`
- `ToPostgreSQL`
- `ToOracle` / `ToOracle11`
- `ToSQLServer` / `ToSQLServer08`
- `ToDM`
- `ToClickHouse`
- 涉及时序库时增加 `ToTdEngine` 或 `ToIoTDB`

现有测试入口包括：

- `SqlTranslationContractTest`
- `SqlDialectMatrixTest`
- `SqlNativeDialectContractTest`（原生方言函数、NULL 语义、参数顺序、版本能力拒绝与 H2 兼容模式执行）
- `SqlMysqlAdvancedSyntaxTest`
- `SqlMysqlExpressionAndDmlTest`
- `SqlMysqlModernSyntaxTest`
- `SqlMysqlOperationalSyntaxTest`
- `SqlMysqlQueryExtensionsTest`
- `SqlEnhancedSyntaxTest`
- `SqlSQLiteDialectTest`（SQLite 翻译契约、真实 JDBC 执行、拒绝边界与参数顺序）
- `SqlAnalyticDialectTest`（Doris、StarRocks 继承关系、支持子集、产品差异与拒绝边界）
- `SqlJoinDialectTest`（NATURAL JOIN、JOIN USING 的支持方言与拒绝边界）
- `SqlParserFeatureTest`
- `FlexFunctionMatrixTest`（Flex 函数 AST、JSON 参数绑定与函数输出）
- `FlexWindowDefinitionTest`（窗口函数、分区排序、frame、方言拒绝与参数绑定）

## H2 端到端测试

`H2EndToEndTest` 使用 H2 MySQL 模式创建真实表，验证编译、注入、翻译、参数绑定和结果映射的完整链路。适合覆盖：

- TemplateMapper CRUD、分页和批处理
- Mapper 接口
- Flex 查询
- 原始 Session 参数
- 递归 CTE
- MySQL UPSERT、`INSERT SET` 和带排序的更新

H2 不能执行的 MySQL 专属语句，例如 `LOAD DATA INFILE`、`SELECT ... INTO OUTFILE` 和全文索引，不要为了集成测试修改 H2；应使用方言测试验证 SQL 输出，并通过 `DefaultDialectFactory` 验证 `Command`、表集合和参数列表。

类型处理器除 mock JDBC 的精确方法断言外，还应在 H2 上执行真实写入与读取往返；`TypeHandlerJdbcRoundTripTest` 覆盖数值、日期时间、时区、UUID、二进制字段和数组编码。

对于 PostgreSQL、Oracle、达梦和 SQL Server 的公式型函数，可以在 H2 对应兼容模式中执行渲染后的 SQL，验证 `FIND_IN_SET`、`LOCATE`、`SUBSTR`、`TRUNCATE` 等边界语义；涉及目标库独有函数的场景仍需同时保留精确 SQL 契约断言。

## 插件流水线测试

`MateSqlPipelineTest` 直接渲染 SQL 并检查插件改写结果。新增插件交互时，至少覆盖：

- 查询主表和 JOIN 表
- INSERT 自动补字段
- UPDATE / DELETE 条件组合
- `OR` 条件括号
- 逻辑删除对 DELETE 的改写
- 动态表名与分区节点

插件测试既验证 SQL，也验证插件之间的顺序；不要只检查最终字符串包含某个片段，必要时应断言括号、表别名和参数位置。

## 编译与静态检查

提交前建议执行：

```bash
git diff --check
```

文档改动额外执行 VitePress 构建：

```bash
cd doc
npm run build
```

## 相关

- [MySQL 风格 SQL 兼容](/reference/sql-compatibility)
- [方言兼容矩阵](/reference/dialect-matrix)
- [集成方式](/guide/integration)
- [架构与执行链路](/guide/architecture)
