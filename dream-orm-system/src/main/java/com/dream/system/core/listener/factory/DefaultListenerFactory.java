package com.dream.system.core.listener.factory;

import com.dream.system.core.listener.Listener;

/**
 * 默认监听器工厂。
 * 按注册顺序返回监听器数组，供 ListenerExecutor 在 SQL 前后回调。
 */
public class DefaultListenerFactory implements ListenerFactory {
    private Listener[] listeners;

    @Override
    public void listeners(Listener... listeners) {
        this.listeners = listeners;
    }

    @Override
    public Listener[] getListeners() {
        return listeners;
    }

}
