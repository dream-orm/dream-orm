# dream-orm 测试模块

本模块是 dream-orm 唯一的正式自动化测试工程，集中存放单元测试、跨模块回归测试、公开 API 契约测试和数据库端到端测试。它只以 `test` scope 依赖被测模块和测试库，不属于 dream-orm 的发布产物。

## 测试约定

- `src/test/java/**/**Test.java`：默认测试；可包含纯逻辑用例和 H2 进程内数据库用例，不依赖外部服务。
- `src/test/java/**/**IT.java`：外部环境集成测试，通过 `integration` profile 执行。
- 断言优先针对公开行为和稳定的 SQL 结果，不依赖反射读取私有实现。
- 一个可复现的问题保留为一个独立回归用例；涉及多个方言时使用参数化用例，避免复制粘贴。
- 外部数据库集成测试使用唯一表名或数据前缀，并在结束后清理数据。

测试按能力和模块分目录：

```text
com.dream.tests
├── antlr        # SQL 解析与方言翻译矩阵
├── util         # 公共数据结构、反射、资源扫描
├── system       # 类型转换、缓存、映射模型、编译和元数据
├── template     # 模板条件、校验、包装器和主键策略
├── flex         # 链式 AST 构建与 SQL 结果
├── jdbc         # JDBC 参数绑定和行映射
├── mate         # 条件注入和动态数据源
├── drive        # 驱动装配、二级版本缓存
├── framework    # Spring、Solon 配置 Bean
├── tdengine     # TDengine 方言和时序查询
├── generator    # 数据库元数据和生成命名
└── integration  # H2 端到端链路；外部环境用例使用 *IT
```

## 执行

运行默认测试：

```bash
mvn -pl dream-orm-tests -am test
```

仅运行本模块中的一个测试类时，推荐先在 IDE 中执行，避免连同 `-am` 拉起的上游模块一起应用 `-Dtest` 过滤器。

Spring Boot 启动冒烟测试默认使用 root POM 中的 Spring Boot 2.7：

```bash
mvn -pl dream-orm-tests -am -Dtest=SpringBootStarterSmokeTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

启动场景位于
`src/test/java/com/dream/tests/framework/springboot/SpringBootStarterSmokeTest.java`，测试应用通过同目录的 `DreamConfig` 声明主数据源、`ConfigurationBean`、主键策略、监听器和 `JdbcMapper`，与典型业务项目的启动架构一致。

使用 JDK 17 验证 Spring Boot 3 自动配置和启动链路：

```bash
mvn -Pspring-boot-3 -pl dream-orm-tests -am \
  -Dtest=SpringBootStarterSmokeTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

使用 JDK 17 验证 Spring Boot 4 自动配置和启动链路：

```bash
mvn -Pspring-boot-4 -pl dream-orm-tests -am \
  -Dtest=SpringBootStarterSmokeTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Spring Boot 4 profile 使用 Boot 4.2、JUnit 6 和 Surefire 3.5；默认 Boot 2.7 构建仍保持 JDK 8、JUnit 5 与 Surefire 3.2。

需要外部数据库、消息系统或容器时，把用例命名为 `*IT`，再显式执行：

```bash
mvn -pl dream-orm-tests -am verify -Pintegration
```

本模块设置了 `maven.install.skip` 和 `maven.deploy.skip`，不会被安装或发布到 Maven 仓库。
