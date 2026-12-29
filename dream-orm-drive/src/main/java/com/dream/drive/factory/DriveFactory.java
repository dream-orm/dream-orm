package com.dream.drive.factory;

import com.dream.antlr.sql.ToSQL;
import com.dream.flex.mapper.FlexMapper;
import com.dream.system.core.session.Session;
import com.dream.template.mapper.TemplateMapper;

/**
 * 驱动工厂接口。
 * 对外提供 Session、TemplateMapper、FlexMapper 和底层 JDBC 组件，是驱动模块的总入口。
 */
public interface DriveFactory {
    /**
     * session会话
     *
     * @return session会话
     */
    Session session();

    /**
     * 模板操作接口
     *
     * @return 模板操作接口
     */
    TemplateMapper templateMapper();

    /**
     * Flex操作接口
     *
     * @return Flex操作接口
     */
    FlexMapper flexMapper();

    /**
     * 目标数据库方言
     *
     * @return 目标数据库方言
     */
    ToSQL toSQL();
}
