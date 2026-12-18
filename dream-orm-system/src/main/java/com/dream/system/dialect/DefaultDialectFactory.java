package com.dream.system.dialect;

import com.dream.antlr.config.Assist;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.system.antlr.invoker.ScanInvoker;
import com.dream.system.config.*;
import com.dream.system.typehandler.factory.TypeHandlerFactory;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.util.common.ObjectUtil;
import com.dream.util.common.ObjectWrapper;

import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 默认方言工厂。
 * 使用已配置的 ToSQL 渲染 SQL，绑定 MarkInvoker 参数与 TypeHandler，并构建带命令和表信息的 MappedStatement。
 */
public class DefaultDialectFactory extends AbstractDialectFactory {
    protected ToSQL toSQL;

    @Override
    public MappedStatement compileAntlr(MethodInfo methodInfo, Object arg) throws Exception {
        Configuration configuration = methodInfo.getConfiguration();
        PackageStatement statement = methodInfo.getStatement();
        Object paramArg = arg == null ? new HashMap<>(4) : arg;
        ObjectWrapper paramWrapper = ObjectWrapper.wrapper(paramArg);
        ScanInvoker.ScanInfo scanInfo = statement.getValue(ScanInvoker.ScanInfo.class);
        String sql;
        List<MarkInvoker.ParamInfo> paramInfoList;
        boolean staticSql;
        if (scanInfo != null && scanInfo.getSql() != null) {
            // 静态 SQL：直接复用渲染结果，不再修改共享 AST
            sql = scanInfo.getSql();
            paramInfoList = scanInfo.getParamInfoList();
            staticSql = true;
        } else {
            // 动态 SQL 或首次编译：渲染过程会改写抽象树，需要按方法串行
            synchronized (methodInfo) {
                scanInfo = statement.getValue(ScanInvoker.ScanInfo.class);
                if (scanInfo != null && scanInfo.getSql() != null) {
                    sql = scanInfo.getSql();
                    paramInfoList = scanInfo.getParamInfoList();
                    staticSql = true;
                } else {
                    Assist assist = getAssist(methodInfo, arg);
                    assist.setCustom(PackageStatement.class, statement);
                    sql = toSQL.toStr(methodInfo.getStatement(), assist, null);
                    scanInfo = statement.getValue(ScanInvoker.ScanInfo.class);
                    paramInfoList = getParamInfoList(assist);
                    staticSql = false;
                }
            }
        }
        List<MappedParam> mappedParamList = new ArrayList<>();
        if (!ObjectUtil.isNull(paramInfoList)) {
            TypeHandlerFactory typeHandlerFactory = configuration.getTypeHandlerFactory();
            for (MarkInvoker.ParamInfo paramInfo : paramInfoList) {
                String paramName = paramInfo.getParamName();
                // 静态缓存没有重新渲染，普通 @? 需要从当前参数对象取值；
                // 首次/动态渲染时 ParamInfo 里已经是本次渲染的值（@foreach、flex 字面量也在这里）
                Object value = staticSql ? paramWrapper.get(paramName) : paramInfo.getParamValue();
                TypeHandler typeHandler = typeHandlerFactory.getTypeHandler(value == null ? Object.class : value.getClass(), Types.NULL);
                mappedParamList.add(new MappedParam().setParamName(paramName).setParamValue(value).setJdbcType(Types.NULL).setTypeHandler(typeHandler));
            }
        }
        return new MappedStatement
                .Builder()
                .methodInfo(methodInfo)
                .command(Command.valueOf(scanInfo.getCommand()))
                .sql(sql)
                .tableSet(scanInfo.getTableScanInfoMap().keySet())
                .mappedParamList(mappedParamList)
                .arg(arg)
                .build();
    }

    protected List<MarkInvoker.ParamInfo> getParamInfoList(Assist assist) {
        MarkInvoker invoker = (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        return invoker.getParamInfoList();
    }

    protected Assist getAssist(MethodInfo methodInfo, Object arg) {
        Map<Class, Object> customMap = new HashMap<>(4);
        Configuration configuration = methodInfo.getConfiguration();
        customMap.put(MethodInfo.class, methodInfo);
        customMap.put(Configuration.class, configuration);
        if (arg == null) {
            arg = new HashMap<>(4);
        }
        customMap.put(ObjectWrapper.class, ObjectWrapper.wrapper(arg));
        return new Assist(configuration.getInvokerFactory(), customMap);
    }

    public void setToSQL(ToSQL toSQL) {
        this.toSQL = toSQL;
    }
}
