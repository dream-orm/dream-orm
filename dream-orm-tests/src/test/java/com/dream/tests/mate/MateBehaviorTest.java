package com.dream.tests.mate;

import com.dream.antlr.smt.*;
import com.dream.antlr.sql.ToMySQL;
import com.dream.mate.share.annotation.Share;
import com.dream.mate.share.connection.ShareConnection;
import com.dream.mate.share.datasource.ShareDataSource;
import com.dream.mate.share.holder.DataSourceHolder;
import com.dream.mate.share.listener.ShardListener;
import com.dream.mate.share.strategy.DefaultShardStrategy;
import com.dream.mate.util.MateUtil;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class MateBehaviorTest {

    @AfterEach
    void clearDataSource() {
        DataSourceHolder.remove();
    }

    @Test
    void appendsConditionsToWhereWithLogicalAnd() throws Exception {
        WhereStatement where = where(condition("a", "b", new OperStatement.EQStatement()));

        MateUtil.appendWhere(where, new SymbolStatement.LetterStatement("tenant.id=1"));

        ConditionStatement combined = (ConditionStatement) where.getStatement();
        assertInstanceOf(OperStatement.ANDStatement.class, combined.getOper());
        assertEquals("WHERE `a`=`b` AND tenant.id=1", render(where));
    }

    @Test
    void wrapsAnExistingTopLevelOrConditionBeforeAppending() throws Exception {
        WhereStatement where = where(condition("a", "b", new OperStatement.ORStatement()));

        MateUtil.appendWhere(where, new SymbolStatement.LetterStatement("tenant.id=1"));

        ConditionStatement combined = (ConditionStatement) where.getStatement();
        assertInstanceOf(BraceStatement.class, combined.getLeft());
        assertEquals("WHERE (`a` OR `b`) AND tenant.id=1", render(where));
    }

    @Test
    void dataSourceHolderRestoresThePreviousStateAfterUse() {
        DataSourceHolder.set("outer");

        DataSourceHolder.use("inner", () -> {
            assertEquals("inner", DataSourceHolder.get());
            return null;
        });

        assertEquals("outer", DataSourceHolder.get());
        DataSourceHolder.remove();
        assertEquals("restored", DataSourceHolder.use("temporary", () -> {
            assertEquals("temporary", DataSourceHolder.get());
            return "restored";
        }));
        assertNull(DataSourceHolder.get());
    }

    @Test
    void shardListenerRestoresOuterDataSourceAfterSuccessAndFailure()
            throws Exception {
        ShardListener listener = new ShardListener(
                statement -> "slave"
        );
        MappedStatement mappedStatement =
                statement(
                        MethodTargets.class.getDeclaredMethod("plain")
                );

        DataSourceHolder.set("outer");
        listener.before(mappedStatement, null);
        assertEquals("slave", DataSourceHolder.get());
        listener.afterReturn(null, mappedStatement, null);
        assertEquals("outer", DataSourceHolder.get());

        listener.before(mappedStatement, null);
        assertEquals("slave", DataSourceHolder.get());
        listener.exception(new RuntimeException("test"), mappedStatement, null);
        assertEquals("outer", DataSourceHolder.get());

        ShardListener noOpListener = new ShardListener(
                statement -> null
        );
        noOpListener.before(mappedStatement, null);
        noOpListener.afterReturn(null, mappedStatement, null);
        assertEquals("outer", DataSourceHolder.get());
    }

    @Test
    void shareConnectionAppliesSettingsToOpenedConnection() throws Exception {
        AtomicBoolean autoCommit = new AtomicBoolean(true);
        AtomicBoolean closed = new AtomicBoolean(false);
        DatabaseMetaData metaData = (DatabaseMetaData) Proxy.newProxyInstance(
                DatabaseMetaData.class.getClassLoader(),
                new Class[]{DatabaseMetaData.class},
                (proxy, method, arguments) -> null
        );
        Connection delegate = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class[]{Connection.class},
                (proxy, method, arguments) -> {
                    if ("getMetaData".equals(method.getName())) {
                        return metaData;
                    }
                    if ("setAutoCommit".equals(method.getName())) {
                        autoCommit.set((Boolean) arguments[0]);
                        return null;
                    }
                    if ("close".equals(method.getName())) {
                        closed.set(true);
                        return null;
                    }
                    if ("isClosed".equals(method.getName())) {
                        return closed.get();
                    }
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    return null;
                }
        );
        ShareDataSource dataSource = new ShareDataSource(
                "master",
                Collections.emptyMap()
        ) {
            @Override
            public Connection getConnection(String dataSourceName) {
                return delegate;
            }
        };
        ShareConnection connection =
                new ShareConnection(dataSource);

        assertNotNull(connection.getMetaData());
        connection.setAutoCommit(false);
        assertFalse(autoCommit.get());
        connection.close();
        assertTrue(closed.get());
        assertTrue(connection.isClosed());
    }

    @Test
    void shardStrategyReadsMethodThenTypeAnnotationsWhenNoOverrideExists() throws Exception {
        DefaultShardStrategy strategy = new DefaultShardStrategy();

        assertEquals("method_ds", strategy.strategy(statement(MethodTargets.class.getDeclaredMethod("methodLevel"))));
        assertEquals("type_ds", strategy.strategy(statement(MethodTargets.class.getDeclaredMethod("typeLevel"))));
        assertEquals("type_ds", strategy.strategy(statement(MethodTargets.class.getDeclaredMethod("plain"))));
        assertNull(strategy.strategy(statement(
                UnsharedTargets.class.getDeclaredMethod("plain")
        )));
    }

    @Test
    void holderValueSuppressesAnnotationLookup() throws Exception {
        DataSourceHolder.set("explicit_ds");

        assertNull(new DefaultShardStrategy().strategy(
                statement(MethodTargets.class.getDeclaredMethod("methodLevel"))
        ));
    }

    private WhereStatement where(ConditionStatement condition) {
        WhereStatement where = new WhereStatement();
        where.setStatement(condition);
        return where;
    }

    private ConditionStatement condition(String left, String right, OperStatement operator) {
        ConditionStatement condition = new ConditionStatement();
        condition.setLeft(new SymbolStatement.SingleMarkStatement(left));
        condition.setOper(operator);
        condition.setRight(new SymbolStatement.SingleMarkStatement(right));
        return condition;
    }

    private MappedStatement statement(Method method) {
        return new MappedStatement.Builder()
                .methodInfo(new MethodInfo().setMethod(method))
                .build();
    }

    private String render(com.dream.antlr.smt.Statement statement) throws Exception {
        return new ToMySQL().toStr(statement, null, null);
    }

    @Share("type_ds")
    static class MethodTargets {
        @Share("method_ds")
        public void methodLevel() {
        }

        public void typeLevel() {
        }

        public void plain() {
        }
    }

    static class UnsharedTargets {
        public void plain() {
        }
    }
}
