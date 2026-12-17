package com.dream.tests.mate;

import com.dream.antlr.smt.*;
import com.dream.antlr.sql.ToMySQL;
import com.dream.mate.share.annotation.Share;
import com.dream.mate.share.holder.DataSourceHolder;
import com.dream.mate.share.strategy.DefaultShardStrategy;
import com.dream.mate.util.MateUtil;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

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

        assertNull(DataSourceHolder.get());
        assertEquals("restored", DataSourceHolder.use("temporary", () -> {
            assertEquals("temporary", DataSourceHolder.get());
            return "restored";
        }));
        assertNull(DataSourceHolder.get());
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
