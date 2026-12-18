package com.dream.system.antlr.handler.scan;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.system.antlr.invoker.ScanInvoker;

import java.util.List;

/**
 * DDL 语句扫描处理器。
 * 将 CREATE、ALTER、RENAME、TRUNCATE、DROP 映射为对应 Command，并登记受影响表名以支持缓存清理。
 */
public class DdlScanHandler extends AbstractHandler {
    private final ScanInvoker.ScanInfo scanInfo;

    public DdlScanHandler(ScanInvoker.ScanInfo scanInfo) {
        this.scanInfo = scanInfo;
    }

    @Override
    protected String handlerAfter(Statement statement, Assist assist, String sql, int life)
            throws AntlrException {
        DdlStatement ddl = (DdlStatement) statement;
        switch (ddl.getKind()) {
            case CREATE_DATABASE:
            case CREATE_TABLE:
            case CREATE_INDEX:
            case CREATE_VIEW:
                scanInfo.setCommand("CREATE");
                break;
            case ALTER_TABLE:
            case ALTER_VIEW:
            case ALTER_DATABASE:
                scanInfo.setCommand("ALTER");
                break;
            case RENAME_TABLE:
                scanInfo.setCommand("RENAME");
                break;
            case DROP_DATABASE:
            case DROP_TABLE:
            case DROP_INDEX:
            case DROP_VIEW:
                scanInfo.setCommand("DROP");
                break;
            case TRUNCATE_TABLE:
                scanInfo.setCommand("TRUNCATE");
                break;
            default:
                scanInfo.setCommand("NONE");
                break;
        }
        if (ddl.getKind() == DdlStatement.Kind.CREATE_INDEX
                || ddl.getKind() == DdlStatement.Kind.DROP_INDEX) {
            addTable(ddl.getTargetTable());
        } else if (ddl.getKind() == DdlStatement.Kind.CREATE_TABLE
                || ddl.getKind() == DdlStatement.Kind.ALTER_TABLE
                || ddl.getKind() == DdlStatement.Kind.CREATE_VIEW
                || ddl.getKind() == DdlStatement.Kind.ALTER_VIEW
                || ddl.getKind() == DdlStatement.Kind.TRUNCATE_TABLE) {
            addTable(ddl.getName());
        } else if (ddl.getKind() == DdlStatement.Kind.DROP_TABLE) {
            List<Statement> names = ddl.getNames();
            if (names != null) {
                for (Statement name : names) {
                    addTable(name);
                }
            }
        } else if (ddl.getKind() == DdlStatement.Kind.RENAME_TABLE) {
            for (DdlStatement.RenameTable renameTable
                    : ddl.getRenameTables()) {
                addTable(renameTable.getOldName());
                addTable(renameTable.getNewName());
            }
        } else if (ddl.getKind() == DdlStatement.Kind.DROP_VIEW) {
            List<Statement> names = ddl.getNames();
            if (names != null) {
                for (Statement name : names) {
                    addTable(name);
                }
            }
        }
        return super.handlerAfter(statement, assist, sql, life);
    }

    private void addTable(Statement table) {
        if (table == null) {
            return;
        }
        String database = null;
        String tableName = null;
        if (table instanceof SymbolStatement) {
            tableName = ((SymbolStatement) table).getValue();
        } else if (table instanceof ListColumnStatement) {
            Statement[] columns = ((ListColumnStatement) table).getColumnList();
            if (columns.length > 0) {
                Statement last = columns[columns.length - 1];
                if (last instanceof SymbolStatement) {
                    tableName = ((SymbolStatement) last).getValue();
                }
                if (columns.length > 1) {
                    Statement previous = columns[columns.length - 2];
                    if (previous instanceof SymbolStatement) {
                        database = ((SymbolStatement) previous).getValue();
                    }
                }
            }
        }
        if (tableName != null) {
            scanInfo.add(new ScanInvoker.TableScanInfo(database, tableName, null, true));
        }
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof DdlStatement;
    }
}
