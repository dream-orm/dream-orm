package com.dream.drive.transaction;

/**
 * 事务线程上下文。
 * 仅保存当前线程的事务标识 XID，使事务传播以及连接复用能够定位到 TransManager 中对应的连接。
 */
class TransactionContext {

    private static final ThreadLocal<String> XID_HOLDER = new ThreadLocal<>();

    private TransactionContext() {
    }

    public static String getXID() {
        return XID_HOLDER.get();
    }

    public static void release() {
        XID_HOLDER.remove();
    }

    public static void holdXID(String xid) {
        XID_HOLDER.set(xid);
    }


}
