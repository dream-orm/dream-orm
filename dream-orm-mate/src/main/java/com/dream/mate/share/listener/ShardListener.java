package com.dream.mate.share.listener;

import com.dream.mate.share.holder.DataSourceHolder;
import com.dream.mate.share.strategy.DefaultShardStrategy;
import com.dream.mate.share.strategy.ShardStrategy;
import com.dream.system.config.MappedStatement;
import com.dream.system.core.listener.Listener;
import com.dream.system.core.session.Session;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * 分片数据源执行监听器。
 * 在 SQL 执行前按策略压入数据源选择，在成功或异常退出时恢复上一层值，保证嵌套调用和线程复用下的上下文正确。
 */
public class ShardListener implements Listener {
    private final ShardStrategy shardStrategy;
    private final ThreadLocal<Deque<Optional<String>>> previousValues =
            ThreadLocal.withInitial(ArrayDeque::new);

    public ShardListener() {
        this(new DefaultShardStrategy());
    }

    public ShardListener(ShardStrategy shardStrategy) {
        this.shardStrategy = shardStrategy;
    }

    @Override
    public void before(MappedStatement mappedStatement, Session session) {
        String strategy = shardStrategy.strategy(mappedStatement);
        if (strategy != null) {
            previousValues.get().push(
                    Optional.ofNullable(DataSourceHolder.get())
            );
            DataSourceHolder.set(strategy);
        }
    }

    @Override
    public void afterReturn(Object result, MappedStatement mappedStatement, Session session) {
        restore();
    }

    @Override
    public void exception(Throwable e, MappedStatement mappedStatement, Session session) {
        restore();
    }

    private void restore() {
        Deque<Optional<String>> stack = previousValues.get();
        if (stack.isEmpty()) {
            previousValues.remove();
            return;
        }
        Optional<String> previous = stack.pop();
        if (previous.isPresent()) {
            DataSourceHolder.set(previous.get());
        } else {
            DataSourceHolder.remove();
        }
        if (stack.isEmpty()) {
            previousValues.remove();
        }
    }
}
