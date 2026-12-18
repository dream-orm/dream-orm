package com.dream.system.core.listener.factory;

import com.dream.system.core.listener.Listener;

/**
 * SQL 监听器工厂。
 * 为执行链提供有序的 {@link com.dream.system.core.listener.Listener} 集合。
 */
public interface ListenerFactory {
    void listeners(Listener... listeners);

    Listener[] getListeners();

}
