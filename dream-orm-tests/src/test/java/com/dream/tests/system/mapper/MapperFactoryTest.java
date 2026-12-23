package com.dream.tests.system.mapper;

import com.dream.system.action.ActionProvider;
import com.dream.system.annotation.*;
import com.dream.system.config.Configuration;
import com.dream.system.config.MethodInfo;
import com.dream.system.core.session.Session;
import com.dream.system.mapper.DefaultMapperFactory;
import com.dream.util.common.NonCollection;
import com.dream.util.common.ObjectMap;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MapperFactoryTest {

    @Test
    void registersAnnotatedMapperMethodsAndTheirMetadata() throws Exception {
        DefaultMapperFactory factory = new DefaultMapperFactory();
        Configuration configuration = new Configuration();

        assertTrue(factory.addMapper(configuration, GoodMapper.class));
        assertFalse(factory.addMapper(configuration, GoodMapper.class));
        assertFalse(factory.addMapper(configuration, NotAMapper.class));

        MethodInfo query = factory.get(GoodMapper.class.getName() + ".query");
        assertNotNull(query);
        assertEquals("select from account where id=@arg(id)", query.getSql());
        assertEquals(9, query.getTimeOut());
        assertEquals("pageValue", query.getPage());
        assertSame(List.class, query.getRowType());
        assertSame(String.class, query.getColType());
        assertEquals("id", query.getMethodParamList()[0].getParamName());
        assertEquals(Long.class, query.getMethodParamList()[0].getParamType());
        assertEquals("page", query.getMethodParamList()[1].getParamName());

        MethodInfo inherited = factory.get(BaseMapper.class.getName() + ".inherited");
        assertEquals("select inherited", inherited.getSql());
        assertSame(NonCollection.class, inherited.getRowType());
        assertEquals(1, factory.getMapperTypeList().size());
        assertTrue(factory.getMapperTypeList().contains(GoodMapper.class));
    }

    @Test
    void providerCanReturnSqlOrAFullActionProvider() {
        DefaultMapperFactory factory = new DefaultMapperFactory();
        Configuration configuration = new Configuration();
        factory.addMapper(configuration, GoodMapper.class);

        MethodInfo sqlProvider = factory.get(GoodMapper.class.getName() + ".generated");
        assertEquals("select 'generated'", sqlProvider.getSql());
        assertSame(NonCollection.class, sqlProvider.getRowType());
        assertSame(String.class, sqlProvider.getColType());

        MethodInfo actionProvider = factory.get(GoodMapper.class.getName() + ".fromAction");
        assertEquals("select action", actionProvider.getSql());
        assertEquals(7, actionProvider.getTimeOut());
        assertEquals("providerPage", actionProvider.getPage());
        assertSame(List.class, actionProvider.getRowType());
        assertSame(Integer.class, actionProvider.getColType());
        assertNotNull(actionProvider.getInitActionList());
        assertNotNull(actionProvider.getLoopActionList());
        assertNotNull(actionProvider.getDestroyActionList());
        assertNotNull(actionProvider.getStatementHandler());
        assertNotNull(actionProvider.getResultSetHandler());
    }

    @Test
    void rejectsMissingSqlDuplicateMethodsAndDuplicateIds() {
        DefaultMapperFactory factory = new DefaultMapperFactory();
        Configuration configuration = new Configuration();

        DreamRunTimeException missing = assertThrows(
                DreamRunTimeException.class,
                () -> factory.addMapper(configuration, MissingSqlMapper.class)
        );
        assertTrue(missing.getMessage().contains("未绑定SQL"));

        DreamRunTimeException duplicate = assertThrows(
                DreamRunTimeException.class,
                () -> factory.addMapper(configuration, DuplicateMethodMapper.class)
        );
        assertTrue(duplicate.getMessage().contains("方法名'query'重复定义"));

        MethodInfo info = new MethodInfo().setId("same");
        factory.add(info);
        DreamRunTimeException duplicateId = assertThrows(
                DreamRunTimeException.class,
                () -> factory.add(new MethodInfo().setId("same"))
        );
        assertEquals("same已注入到Mapper", duplicateId.getMessage());
    }

    @Test
    void proxyRoutesMethodsToSessionAndExecutesDefaultMethodsLocally() {
        DefaultMapperFactory factory = new DefaultMapperFactory();
        Configuration configuration = new Configuration();
        factory.addMapper(configuration, GoodMapper.class);
        final MethodInfo[] capturedInfo = new MethodInfo[1];
        final Object[] capturedArg = new Object[1];
        Session session = (Session) Proxy.newProxyInstance(
                Session.class.getClassLoader(),
                new Class[]{Session.class},
                (proxy, method, args) -> {
                    if ("execute".equals(method.getName())
                            && args != null && args.length == 2
                            && args[0] instanceof MethodInfo) {
                        capturedInfo[0] = (MethodInfo) args[0];
                        capturedArg[0] = args[1];
                        return Collections.emptyList();
                    }
                    return null;
                }
        );

        GoodMapper mapper = factory.getMapper(GoodMapper.class, session);
        assertEquals(Collections.emptyList(), mapper.query(42L, new Object[]{1}));
        assertEquals(GoodMapper.class.getName() + ".query", capturedInfo[0].getId());
        assertInstanceOf(Map.class, capturedArg[0]);
        assertEquals(42L, ((Map) capturedArg[0]).get("id"));
        assertEquals(mapper.localDefault(), "default-value");
    }

    @Test
    void singleUnwrappedParameterIsAvailableAsAnObjectMap() {
        DefaultMapperFactory factory = new DefaultMapperFactory();
        Configuration configuration = new Configuration();
        factory.addMapper(configuration, ObjectParameterMapper.class);
        final Object[] capturedArg = new Object[1];
        Session session = (Session) Proxy.newProxyInstance(
                Session.class.getClassLoader(),
                new Class[]{Session.class},
                (proxy, method, args) -> {
                    if ("execute".equals(method.getName()) && args.length == 2) {
                        capturedArg[0] = args[1];
                        return "ok";
                    }
                    return null;
                }
        );

        ObjectParameterMapper mapper = factory.getMapper(ObjectParameterMapper.class, session);

        assertEquals("ok", mapper.query(new Payload()));
        ObjectMap map = (ObjectMap) capturedArg[0];
        assertEquals("mapped", map.get("name"));
        assertThrows(DreamRunTimeException.class, () -> map.get("missing"));
    }

    @Mapper
    interface BaseMapper {
        @Sql("select inherited")
        String inherited();
    }

    @Mapper
    public interface GoodMapper extends BaseMapper {
        @Sql(value = "select from account where id=@arg(id)", timeOut = 9)
        @PageQuery("pageValue")
        List<String> query(@Param("id") Long id, @Param("page") Object page);

        @Provider(type = ProviderMethods.class)
        String generated();

        @Provider(type = ProviderMethods.class, method = "action")
        Integer fromAction();

        default String localDefault() {
            return "default-value";
        }
    }

    @Mapper
    interface MissingSqlMapper {
        String query();
    }

    @Mapper
    interface DuplicateMethodMapper {
        @Sql("select 1")
        String query();

        @Sql("select 2")
        Integer query(int value);
    }

    interface NotAMapper {
        String query();
    }

    @Mapper
    interface ObjectParameterMapper {
        @Sql("select @arg(name)")
        String query(Payload payload);
    }

    public static class ProviderMethods {
        public String generated() {
            return "select 'generated'";
        }

        public ActionProvider action() {
            return new ActionProvider() {
                @Override
                public String sql() {
                    return "select action";
                }

                @Override
                public com.dream.system.core.action.InitAction initAction() {
                    return (statement, session) -> {
                    };
                }

                @Override
                public com.dream.system.core.action.LoopAction loopAction() {
                    return (row, statement, session) -> {
                    };
                }

                @Override
                public com.dream.system.core.action.DestroyAction destroyAction() {
                    return (value, statement, session) -> value;
                }

                @Override
                public Class<? extends java.util.Collection> rowType() {
                    return List.class;
                }

                @Override
                public Class<?> colType() {
                    return Integer.class;
                }

                @Override
                public Integer timeOut() {
                    return 7;
                }

                @Override
                public String page() {
                    return "providerPage";
                }

                @Override
                public com.dream.system.core.statementhandler.StatementHandler statementHandler() {
                    return (com.dream.system.core.statementhandler.StatementHandler)
                            Proxy.newProxyInstance(
                                    com.dream.system.core.statementhandler.StatementHandler.class.getClassLoader(),
                                    new Class[]{com.dream.system.core.statementhandler.StatementHandler.class},
                                    (proxy, method, args) -> null
                            );
                }

                @Override
                public com.dream.system.core.resultsethandler.ResultSetHandler resultSetHandler() {
                    return (com.dream.system.core.resultsethandler.ResultSetHandler)
                            Proxy.newProxyInstance(
                                    com.dream.system.core.resultsethandler.ResultSetHandler.class.getClassLoader(),
                                    new Class[]{com.dream.system.core.resultsethandler.ResultSetHandler.class},
                                    (proxy, method, args) -> null
                            );
                }
            };
        }
    }

    public static class Payload {
        public String getName() {
            return "mapped";
        }
    }
}
