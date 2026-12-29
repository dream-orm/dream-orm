package com.dream.system.antlr.handler.page;


import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.system.core.action.InitAction;
import com.dream.system.core.session.Session;
import com.dream.util.common.ObjectMap;
import com.dream.util.common.ObjectWrapper;

import java.util.Map;

/**
 * 分页总数补查动作。
 * 在分页查询执行前检查总数属性，缺失或为零时执行 PageHandler 生成的 COUNT 查询并回填参数对象。
 */
public class PageAction implements InitAction {
    private MethodInfo methodInfo;
    private String property;

    public PageAction(MethodInfo methodInfo, String property) {
        this.methodInfo = methodInfo;
        this.property = property;
    }

    @Override
    public void init(MappedStatement mappedStatement, Session session) {
        Object arg = mappedStatement.getArg();
        Map<String, Object> argMap;
        if (arg instanceof Map) {
            argMap = (Map<String, Object>) arg;
        } else {
            argMap = new ObjectMap(arg);
        }
        ObjectWrapper wrapper = ObjectWrapper.wrapper(arg);
        Long total = (Long) wrapper.get(property);
        if (total == null || total == 0) {
            Object result = session.execute(methodInfo, argMap);
            wrapper.set(property, result);
        }
    }
}
