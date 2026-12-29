package com.dream.tests.system.mapper;

import com.dream.antlr.sql.ToSQL;
import com.dream.drive.factory.DefaultDriveFactory;
import com.dream.flex.def.ColumnDef;
import com.dream.flex.def.QueryDef;
import com.dream.flex.def.TableDef;
import com.dream.flex.mapper.FlexMapper;
import com.dream.mate.dynamic.inject.DynamicHandler;
import com.dream.mate.dynamic.inject.DynamicInject;
import com.dream.mate.logic.inject.LogicHandler;
import com.dream.mate.logic.inject.LogicInject;
import com.dream.mate.permission.inject.PermissionHandler;
import com.dream.mate.permission.inject.PermissionInject;
import com.dream.mate.tenant.inject.TenantHandler;
import com.dream.mate.tenant.inject.TenantInject;
import com.dream.mate.transform.inject.TransformHandler;
import com.dream.mate.transform.inject.TransformInject;
import com.dream.mate.version.inject.VersionHandler;
import com.dream.mate.version.inject.VersionInject;
import com.dream.system.config.Configuration;
import com.dream.system.config.MethodInfo;
import com.dream.system.inject.Inject;
import com.dream.system.inject.factory.DefaultInjectFactory;
import com.dream.system.inject.factory.InjectFactory;
import com.dream.template.mapper.TemplateMapper;
import com.dream.tests.fixtures.db.Account;
import com.dream.tests.fixtures.db.AccountMapper;
import com.dream.tests.fixtures.db.AccountQuery;
import com.dream.tests.fixtures.db.MappingCompilationMapper;
import com.dream.util.common.ObjectWrapper;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static com.dream.flex.def.FunctionDef.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 映射方式与 Inject 编译次数的确定性基线。
 *
 * <p>这里不比较耗时。耗时受机器和数据库影响，由独立 benchmark 测量；本测试稳定验证
 * Mapper、TemplateMapper 复用 MethodInfo，而当前 FlexMapper 每次执行都会再次经过编译和 Inject。
 */
class MappingCompilationReuseTest {
    private static final int EXECUTIONS = 6;

    @Test
    void methodInfoReuseControlsInjectCallsForStaticQueries() throws Exception {
        for (int injectWeight : new int[]{1, 4}) {
            assertStaticQueryCount(MappingStyle.MAPPER, injectWeight);
            assertStaticQueryCount(MappingStyle.TEMPLATE, injectWeight);
            assertStaticQueryCount(MappingStyle.FLEX, injectWeight);
        }
    }

    @Test
    void methodInfoReuseControlsInjectCallsForDynamicConditions() throws Exception {
        for (int injectWeight : new int[]{1, 4}) {
            assertDynamicQueryCount(MappingStyle.MAPPER, injectWeight);
            assertDynamicQueryCount(MappingStyle.TEMPLATE, injectWeight);
            assertDynamicQueryCount(MappingStyle.FLEX, injectWeight);
        }
    }

    @Test
    void everyGovernanceInjectPreservesResultsAcrossMappingStyles() throws Exception {
        for (InjectProfile profile : InjectProfile.values()) {
            Scenario scenario = new Scenario(profile, 0);
            assertEquals("Alice", queryName(scenario, MappingStyle.MAPPER, 1L), profile.name());
            assertEquals("Alice", queryName(scenario, MappingStyle.TEMPLATE, 1L), profile.name());
            assertEquals("Alice", queryName(scenario, MappingStyle.FLEX, 1L), profile.name());

            String secondName = profile.filtersSecondRow() ? null : "Bob";
            assertEquals(secondName, queryName(scenario, MappingStyle.MAPPER, 2L), profile.name());
            assertEquals(secondName, queryName(scenario, MappingStyle.TEMPLATE, 2L), profile.name());
            assertEquals(secondName, queryName(scenario, MappingStyle.FLEX, 2L), profile.name());
        }
    }

    private void assertStaticQueryCount(MappingStyle style, int injectWeight) throws Exception {
        Scenario scenario = new Scenario(InjectProfile.BASE, injectWeight);
        for (int i = 0; i < EXECUTIONS; i++) {
            assertEquals("Alice", queryName(scenario, style, 1L));
        }
        assertEquals(expectedInjectCalls(style, injectWeight, EXECUTIONS), scenario.injectFactory.calls.get());
    }

    private void assertDynamicQueryCount(MappingStyle style, int injectWeight) throws Exception {
        Scenario scenario = new Scenario(InjectProfile.BASE, injectWeight);
        for (int i = 0; i < EXECUTIONS; i++) {
            assertEquals("Alice", queryDynamicName(scenario, style));
        }
        assertEquals(expectedInjectCalls(style, injectWeight, EXECUTIONS), scenario.injectFactory.calls.get());
    }

    private int expectedInjectCalls(MappingStyle style, int injectWeight, int executions) {
        return style.cachesMethodInfo ? injectWeight : injectWeight * executions;
    }

    private String queryName(Scenario scenario, MappingStyle style, Long id) {
        Account account = style.queryName(scenario, id);
        return account == null ? null : account.getName();
    }

    private String queryDynamicName(Scenario scenario, MappingStyle style) {
        List<Account> accountList = style.queryDynamic(scenario, "Alice");
        assertEquals(1, accountList.size());
        return accountList.get(0).getName();
    }

    private enum MappingStyle {
        MAPPER(true) {
            @Override
            Account queryName(Scenario scenario, Long id) {
                return scenario.mapper.selectById(id);
            }

            @Override
            List<Account> queryDynamic(Scenario scenario, String name) {
                return scenario.mapper.selectByName(name);
            }
        },
        TEMPLATE(true) {
            @Override
            Account queryName(Scenario scenario, Long id) {
                return scenario.templateMapper.selectById(Account.class, id);
            }

            @Override
            List<Account> queryDynamic(Scenario scenario, String name) {
                return scenario.templateMapper.selectList(Account.class, new AccountQuery(name, null));
            }
        },
        FLEX(false) {
            @Override
            Account queryName(Scenario scenario, Long id) {
                TableDef account = table("account");
                ColumnDef idColumn = column("id");
                QueryDef query = select(
                        column("id"),
                        column("name"),
                        column("age")
                ).from(account).where(idColumn.eq(id));
                return scenario.flexMapper.selectOne(query, Account.class);
            }

            @Override
            List<Account> queryDynamic(Scenario scenario, String name) {
                TableDef account = table("account");
                ColumnDef nameColumn = column("name");
                QueryDef query = select(
                        column("id"),
                        column("name"),
                        column("age")
                ).from(account).where(nameColumn.eq(name).when(name != null));
                return scenario.flexMapper.selectList(query, Account.class);
            }
        };

        private final boolean cachesMethodInfo;

        MappingStyle(boolean cachesMethodInfo) {
            this.cachesMethodInfo = cachesMethodInfo;
        }

        abstract Account queryName(Scenario scenario, Long id);

        abstract List<Account> queryDynamic(Scenario scenario, String name);
    }

    private enum InjectProfile {
        BASE(false),
        TENANT(true),
        LOGIC(true),
        PERMISSION(true),
        DYNAMIC(false),
        TRANSFORM(false),
        VERSION(false),
        ALL(true);

        private final boolean filtersSecondRow;

        InjectProfile(boolean filtersSecondRow) {
            this.filtersSecondRow = filtersSecondRow;
        }

        private static Inject tenantInject() {
            return new TenantInject(new TenantHandler() {
                @Override
                public boolean isTenant(MethodInfo methodInfo, String table) {
                    return "account".equals(table);
                }

                @Override
                public Object getTenantObject() {
                    return 7;
                }
            });
        }

        private static Inject logicInject() {
            return new LogicInject(new LogicHandler() {
                @Override
                public boolean isLogic(MethodInfo methodInfo, String table) {
                    return "account".equals(table);
                }

                @Override
                public String getLogicColumn(String table) {
                    return "deleted";
                }
            });
        }

        private static Inject permissionInject() {
            return new PermissionInject(new PermissionHandler() {
                @Override
                public boolean isPermissionInject(MethodInfo methodInfo, String table) {
                    return "account".equals(table);
                }

                @Override
                public String getPermission(String table, String alias, ToSQL toSQL) {
                    return "`age`>=0";
                }
            });
        }

        private static Inject dynamicInject() {
            return new DynamicInject(new DynamicHandler() {
                @Override
                public boolean isDynamic(MethodInfo methodInfo, String table) {
                    return "account".equals(table);
                }

                @Override
                public String process(String table) {
                    // 实际表名改写由 MateSqlPipelineTest 覆盖；执行矩阵保留逻辑表名，
                    // 让同一实体元数据可继续用于结果映射，同时仍完整经过 Dynamic Invoker。
                    return table;
                }
            });
        }

        private static Inject transformInject() {
            return new TransformInject(new TransformHandler() {
                @Override
                public boolean intercept(String column, List<com.dream.antlr.invoker.Invoker> invokerList) {
                    return false;
                }
            });
        }

        private static Inject versionInject() {
            return new VersionInject(new VersionHandler() {
                @Override
                public boolean isVersion(MethodInfo methodInfo, String table) {
                    return "account".equals(table);
                }

                @Override
                public String getCurVersion(ObjectWrapper objectWrapper) {
                    return "1";
                }

                @Override
                public String getNextVersion(ObjectWrapper objectWrapper) {
                    return "2";
                }

                @Override
                public String getVersionColumn() {
                    return "version";
                }
            });
        }

        boolean filtersSecondRow() {
            return filtersSecondRow;
        }

        Inject[] injects() {
            Inject[] all = new Inject[]{
                    tenantInject(),
                    logicInject(),
                    permissionInject(),
                    versionInject(),
                    transformInject(),
                    dynamicInject()
            };
            switch (this) {
                case BASE:
                    return new Inject[0];
                case TENANT:
                    return new Inject[]{all[0]};
                case LOGIC:
                    return new Inject[]{all[1]};
                case PERMISSION:
                    return new Inject[]{all[2]};
                case VERSION:
                    return new Inject[]{all[3]};
                case TRANSFORM:
                    return new Inject[]{all[4]};
                case DYNAMIC:
                    return new Inject[]{all[5]};
                case ALL:
                    return all;
                default:
                    throw new IllegalStateException(name());
            }
        }
    }

    private static final class Scenario {
        private final CountingInjectFactory injectFactory;
        private final MappingCompilationMapper mapper;
        private final TemplateMapper templateMapper;
        private final FlexMapper flexMapper;

        private Scenario(InjectProfile profile, int injectWeight) throws Exception {
            DataSource dataSource = dataSource();
            createFixture(dataSource);
            DefaultDriveFactory drive = new DefaultDriveFactory(
                    dataSource,
                    Collections.singletonList(Account.class.getPackage().getName()),
                    Collections.singletonList(AccountMapper.class.getPackage().getName())
            );
            DefaultInjectFactory delegate = new DefaultInjectFactory();
            delegate.addInjects(profile.injects());
            injectFactory = new CountingInjectFactory(delegate, injectWeight);
            Configuration configuration = drive.session().getConfiguration();
            configuration.setInjectFactory(injectFactory);
            mapper = drive.session().getMapper(MappingCompilationMapper.class);
            templateMapper = drive.templateMapper();
            flexMapper = drive.flexMapper();
        }

        private static DataSource dataSource() {
            JdbcDataSource dataSource = new JdbcDataSource();
            dataSource.setURL("jdbc:h2:mem:mapping_reuse_"
                    + UUID.randomUUID().toString().replace("-", "")
                    + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
            dataSource.setUser("sa");
            dataSource.setPassword("");
            return dataSource;
        }

        private static void createFixture(DataSource dataSource) throws Exception {
            try (Connection connection = dataSource.getConnection();
                 Statement statement = connection.createStatement()) {
                statement.execute("create table account ("
                        + "id bigint primary key,"
                        + "name varchar(64),"
                        + "age int,"
                        + "tenant_id int,"
                        + "deleted int,"
                        + "version int"
                        + ")");
                statement.execute("insert into account"
                        + "(id,name,age,tenant_id,deleted,version) values"
                        + "(1,'Alice',20,7,0,1),"
                        + "(2,'Bob',-1,8,1,1)");
                try (ResultSet count = statement.executeQuery(
                        "select count(*) from account where id=1"
                )) {
                    count.next();
                    assertEquals(1, count.getInt(1));
                }
            }
        }
    }

    /**
     * 每次 InvokerFactory.inject 按 weight 计数，同时继续执行真实内置 Inject。
     * 这可以在不依赖计时的情况下模拟 1 个、4 个或更多治理 Inject 的编译成本。
     */
    private static final class CountingInjectFactory implements InjectFactory {
        private final DefaultInjectFactory delegate;
        private final int weight;
        private final AtomicInteger calls = new AtomicInteger();

        private CountingInjectFactory(DefaultInjectFactory delegate, int weight) {
            this.delegate = delegate;
            this.weight = weight;
        }

        @Override
        public void addInjects(Inject... injects) {
            delegate.addInjects(injects);
        }

        @Override
        public void inject(MethodInfo methodInfo) {
            if (weight > 0) {
                calls.addAndGet(weight);
            }
            delegate.inject(methodInfo);
        }
    }
}
