package com.dream.system.antlr.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.invoker.AbstractInvoker;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;
import com.dream.antlr.sql.ToSQL;
import com.dream.system.antlr.handler.scan.*;
import com.dream.util.common.LowHashMap;
import com.dream.util.common.ObjectUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;


/**
 * SQL 表扫描调用器。
 * 聚合查询、插入、更新、删除、LOAD DATA 和 DDL 的扫描结果，形成统一命令类型与表访问信息。
 */
public class ScanInvoker extends AbstractInvoker {

    public static final String FUNCTION = "scan";

    private final QueryScanHandler queryScanHandler;

    private final InsertScanHandler insertScanHandler;

    private final UpdateScanHandler updateScanHandler;

    private final DeleteScanHandler deleteScanHandler;

    private final LoadDataScanHandler loadDataScanHandler;

    private final DdlScanHandler ddlScanHandler;

    private final InvokerScanHandler invokerScanHandler;

    private final ScanInfo scanInfo = new ScanInfo();

    public ScanInvoker() {
        queryScanHandler = new QueryScanHandler(scanInfo);
        insertScanHandler = new InsertScanHandler(scanInfo);
        updateScanHandler = new UpdateScanHandler(scanInfo);
        deleteScanHandler = new DeleteScanHandler(scanInfo);
        loadDataScanHandler = new LoadDataScanHandler(scanInfo);
        ddlScanHandler = new DdlScanHandler(scanInfo);
        invokerScanHandler = new InvokerScanHandler(scanInfo);
    }

    @Override
    public String invoker(InvokerStatement invokerStatement, Assist assist, ToSQL toSQL, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) invokerStatement.getParamStatement()).getColumnList();
        if (columnList.length != 1) {
            throw new AntlrException("@" + this.function() + "参数个数错误");
        }
        String sql = toSQL.toStr(columnList[0], assist, invokerList);
        PackageStatement packageStatement = assist.getCustom(PackageStatement.class);
        packageStatement.setValue(ScanInfo.class, scanInfo);
        invokerStatement.setActualStatement(columnList[0]);
        List<InvokerStatement> invokerStatementList = scanInfo.getInvokerStatementList();
        if (!ObjectUtil.isNull(invokerStatementList)) {
            int i = 0;
            for (; i < invokerStatementList.size(); i++) {
                InvokerStatement invoker = invokerStatementList.get(i);
                if (!invoker.getFunction().equals(MarkInvoker.FUNCTION)) {
                    break;
                }
            }
            if (i == invokerStatementList.size()) {
                for (InvokerStatement invoker : invokerStatementList) {
                    invoker.setActualStatement(new SymbolStatement.MarkStatement());
                }
                MarkInvoker markInvoker = (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
                scanInfo.setParamInfoList(markInvoker.getParamInfoList());
                scanInfo.sql = sql;
            }
        } else {
            scanInfo.sql = sql;
        }
        return sql;
    }


    @Override
    public Handler[] handler() {
        return new Handler[]{
                queryScanHandler,
                insertScanHandler,
                updateScanHandler,
                deleteScanHandler,
                loadDataScanHandler,
                ddlScanHandler,
                invokerScanHandler
        };
    }

    public ScanInfo getScanInfo() {
        return scanInfo;
    }

    @Override
    public String function() {
        return FUNCTION;
    }

    /**
     * 单次 SQL 扫描结果。
     * 汇总命令类型、涉及表、调用器参数以及可缓存的最终 SQL。
     */
    public static class ScanInfo {
        private final Map<String, TableScanInfo> tableScanInfoMap = new LowHashMap<>();
        private final List<InvokerStatement> invokerStatementList = new ArrayList<>();
        private String command = "NONE";
        private List<MarkInvoker.ParamInfo> paramInfoList;
        /**
         * 静态 SQL 的渲染结果；volatile 保证 sql 之前的 command/paramInfoList/tableScanInfoMap 对并发线程可见
         */
        private volatile String sql;

        public void add(TableScanInfo tableScanInfo) {
            tableScanInfoMap.put(tableScanInfo.getTable(), tableScanInfo);
        }

        public void add(InvokerStatement invokerStatement) {
            invokerStatementList.add(invokerStatement);
        }

        public String getCommand() {
            return command;
        }

        public void setCommand(String command) {
            this.command = command;
        }

        public Map<String, TableScanInfo> getTableScanInfoMap() {
            return tableScanInfoMap;
        }

        public List<InvokerStatement> getInvokerStatementList() {
            return invokerStatementList;
        }

        public List<MarkInvoker.ParamInfo> getParamInfoList() {
            return paramInfoList;
        }

        public void setParamInfoList(List<MarkInvoker.ParamInfo> paramInfoList) {
            this.paramInfoList = paramInfoList;
        }

        public String getSql() {
            return sql;
        }
    }

    /**
     * 单个表引用信息。
     * 保存数据库、真实表名、有效别名及是否为主表的标记。
     */
    public static class TableScanInfo {
        private final String database;
        private final String table;
        private final String alias;
        private final boolean master;

        public TableScanInfo(String database, String table, String alias, boolean master) {
            if (alias == null || alias.isEmpty()) {
                alias = table;
            }
            this.database = database;
            this.table = table;
            this.alias = alias;
            this.master = master;
        }

        public String getDatabase() {
            return database;
        }

        public String getTable() {
            return table;
        }

        public String getAlias() {
            return alias;
        }

        public boolean isMaster() {
            return master;
        }

    }
}
