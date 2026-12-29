package com.dream.system.antlr.factory;

import com.dream.antlr.factory.AntlrInvokerFactory;
import com.dream.system.antlr.invoker.*;

/**
 * ORM 内置 SQL 函数 Invoker 注册工厂。
 * 集中注册扫描、参数标记、非空条件、循环、区间、分页和动态插入等内置函数，业务可通过父类工厂继续追加扩展。
 */
public class DefaultInvokerFactory extends AntlrInvokerFactory {
    public DefaultInvokerFactory() {
        addInvoker(ScanInvoker.FUNCTION, ScanInvoker::new);
        addInvoker(ArgInvoker.FUNCTION, ArgInvoker::new);
        addInvoker(RawInvoker.FUNCTION, RawInvoker::new);
        addInvoker(RemoveNullInvoker.FUNCTION, RemoveNullInvoker::new);
        addInvoker(RemoveEmptyInvoker.FUNCTION, RemoveEmptyInvoker::new);
        addInvoker(ForEachInvoker.FUNCTION, ForEachInvoker::new);
        addInvoker(BetweenInvoker.FUNCTION, BetweenInvoker::new);
        addInvoker(StarInvoker.FUNCTION, StarInvoker::new);
        addInvoker(LimitInvoker.FUNCTION, LimitInvoker::new);
        addInvoker(OffSetInvoker.FUNCTION, OffSetInvoker::new);
        addInvoker(InsertInvoker.FUNCTION, InsertInvoker::new);
        addInvoker(InsertMapInvoker.FUNCTION, InsertMapInvoker::new);
        addInvoker(InsertMapsInvoker.FUNCTION, InsertMapsInvoker::new);
    }
}
