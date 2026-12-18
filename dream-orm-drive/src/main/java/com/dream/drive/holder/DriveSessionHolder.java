package com.dream.drive.holder;

import com.dream.drive.transaction.TransManager;
import com.dream.system.core.session.Session;
import com.dream.system.core.session.SessionFactory;
import com.dream.template.session.SessionHolder;

/**
 * 模板层的驱动 Session 创建与生命周期适配器。
 * 每次调用创建非自动提交的 Session，并让 SessionTemplate 根据 TransManager 是否处于事务中决定提交。
 */
public class DriveSessionHolder implements SessionHolder {
    private SessionFactory sessionFactory;

    public DriveSessionHolder(SessionFactory sessionFactory) {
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
        return TransManager.isTrans();
    }
}
