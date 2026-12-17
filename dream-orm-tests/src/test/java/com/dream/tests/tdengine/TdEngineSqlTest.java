package com.dream.tests.tdengine;

import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.flex.def.FunctionDef;
import com.dream.flex.def.QueryDef;
import com.dream.flex.def.TableDef;
import com.dream.flex.mapper.FlexMapper;
import com.dream.tdengine.def.TdChainFromDef;
import com.dream.tdengine.def.TdChainSelectDef;
import com.dream.tdengine.def.TdChainSlidingDef;
import com.dream.tdengine.def.TdChainWhereDef;
import com.dream.tdengine.factory.TdChainFlexQueryFactory;
import com.dream.tdengine.sql.ToTdEngine;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TdEngineSqlTest {

    @Test
    void translatesStandardSqlWithoutChangingUnsupportedExtensions() throws Exception {
        PackageStatement statement = (PackageStatement) new PackageExpr(
                new ExprReader("SELECT `device_id` FROM `sensor` WHERE `temp`>20 LIMIT 10"),
                null
        ).expr();

        assertEquals(
                "SELECT `device_id` FROM `sensor` WHERE `temp`>20 LIMIT 10",
                new ToTdEngine().toStr(statement, null, null)
        );
    }

    @Test
    void buildsTdEnginePartitionAndIntervalQueriesFromTheFlexFactory() throws Exception {
        FlexMapper mapper = (FlexMapper) Proxy.newProxyInstance(
                FlexMapper.class.getClassLoader(),
                new Class[]{FlexMapper.class},
                (proxy, method, args) -> null
        );
        TdChainFlexQueryFactory factory = new TdChainFlexQueryFactory(mapper);
        TdChainSelectDef select = factory.newSelectDef();
        TdChainFromDef from = select.select(FunctionDef.column("count"));
        TdChainWhereDef where = from.from(new TableDef("meter"));
        TdChainSlidingDef interval = where.partitionBy("device_id").interval("1m");

        assertEquals(
                "SELECT `count` FROM `meter`   PARTITION BY(device_id)  INTERVAL(1m)",
                new ToTdEngine().toStr(((QueryDef) interval).statement(), null, null)
        );
    }
}
