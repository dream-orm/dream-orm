package com.dream.solon.holder;

import com.dream.system.core.session.Session;
import com.dream.system.core.session.SessionFactory;
import com.dream.template.session.SessionHolder;
import org.noear.solon.data.tran.TranUtils;

/**
 * Solon 事务感知的 Session 持有器。
 * 每次获取时打开一个非事务托管会话，并把当前会话是否处于 Solon 事务交给 SessionTemplate 决定提交或回滚。
 */
public class SolonSessionHolder implements SessionHolder {
    private SessionFactory sessionFactory;

    public SolonSessionHolder(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Session getSession() {
        return sessionFactory.openSession(false);
    }

    @Override
    public void closeSession(Session session) {
        session.close();
    }

    @Override
    public boolean isSessionTransactional(Session session) {
        return TranUtils.inTrans();
    }
}
