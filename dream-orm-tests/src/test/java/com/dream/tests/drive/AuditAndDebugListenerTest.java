package com.dream.tests.drive;

import com.dream.drive.listener.AbstractAuditListener;
import com.dream.drive.listener.DebugListener;
import com.dream.system.config.*;
import com.dream.system.core.session.Session;
import com.dream.system.table.ColumnInfo;
import com.dream.system.table.TableInfo;
import com.dream.system.table.factory.DefaultTableFactory;
import com.dream.tests.fixtures.db.Account;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class AuditAndDebugListenerTest {

    @Test
    void insertCapturesNewValuesAfterPrimaryKeyValidation() {
        RecordingAuditListener listener = new RecordingAuditListener();
        MappedStatement statement = statement(
                Command.INSERT,
                params("account.id", 7L, "account.name", "new-name", "account.age", 20)
        );

        listener.before(statement, session(null));
        listener.afterReturn(1, statement, session(null));

        assertEquals(Command.INSERT, listener.command);
        assertEquals(Long.valueOf(7L), listener.primary.get("id"));
        assertEquals(2, listener.columns.size());
        assertEquals("new-name", findColumn(listener.columns, "name").getNewValue());
        assertNull(findColumn(listener.columns, "name").getOldValue());
        assertFalse(listener.columns.stream().anyMatch(column -> "id".equals(column.getColumn())));
    }

    @Test
    void updateOnlyRecordsValuesWhoseDatabaseValueChanged() {
        RecordingAuditListener listener = new RecordingAuditListener();
        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("name", "same");
        oldValues.put("age", 21);
        MappedStatement statement = statement(
                Command.UPDATE,
                params("account.id", 7L, "account.name", "same",
                        "account.age", 21)
        );

        listener.before(statement, session(oldValues));
        listener.afterReturn(1, statement, session(oldValues));

        assertTrue(listener.columns.isEmpty());
        assertEquals(Long.valueOf(7L), listener.primary.get("id"));
    }

    @Test
    void updateRecordsScalarChanges() {
        RecordingAuditListener listener = new RecordingAuditListener();
        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("name", "old");
        MappedStatement statement = statement(
                Command.UPDATE,
                params("account.id", 7L, "account.name", "new")
        );

        listener.before(statement, session(oldValues));
        listener.afterReturn(1, statement, session(oldValues));

        assertEquals(1, listener.columns.size());
        assertEquals("old", findColumn(listener.columns, "name").getOldValue());
        assertEquals("new", findColumn(listener.columns, "name").getNewValue());
    }

    @Test
    void deleteQueriesInterceptableColumnsAndRecordsTheirOldValues() {
        RecordingAuditListener listener = new RecordingAuditListener();
        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("name", "deleted");
        oldValues.put("age", 30);
        MappedStatement statement = statement(
                Command.DELETE,
                params("account.id", 7L)
        );

        listener.before(statement, session(oldValues));
        listener.afterReturn(1, statement, session(oldValues));

        assertEquals(2, listener.columns.size());
        assertEquals("deleted", findColumn(listener.columns, "name").getOldValue());
        assertNull(findColumn(listener.columns, "name").getNewValue());
    }

    @Test
    void listenerSkipsIncompleteOrUnregisteredPrimaryKeysAndQueries() {
        RecordingAuditListener listener = new RecordingAuditListener();
        MappedStatement missingKey = statement(
                Command.UPDATE,
                params("account.id", null, "account.name", "new")
        );
        listener.before(missingKey, session(Collections.emptyMap()));
        listener.afterReturn(0, missingKey, session(null));
        assertNull(listener.command);

        MappedStatement query = statement(Command.QUERY, params("x", 1));
        listener.before(query, session(null));
        assertNull(listener.command);

        ListenerFiltered filtered = new ListenerFiltered();
        filtered.before(missingKey, session(null));
        filtered.afterReturn(0, missingKey, session(null));
        assertNull(((RecordingAuditListener) filtered).command);
    }

    @Test
    void auditContextIsIsolatedPerMappedStatementEvenWhenMethodInfoIsShared() {
        RecordingAuditListener listener = new RecordingAuditListener();
        MethodInfo methodInfo = methodInfo();
        MappedStatement first = statement(
                methodInfo,
                Command.INSERT,
                params("account.id", 1L, "account.name", "first")
        );
        MappedStatement second = statement(
                methodInfo,
                Command.INSERT,
                params("account.id", 2L, "account.name", "second")
        );

        listener.before(first, session(null));
        listener.before(second, session(null));
        listener.afterReturn(1, first, session(null));

        assertEquals(Long.valueOf(1L), listener.primary.get("id"));
        assertEquals(
                "first",
                findColumn(listener.columns, "name").getNewValue()
        );

        listener.afterReturn(1, second, session(null));
        assertEquals(Long.valueOf(2L), listener.primary.get("id"));
        assertEquals(
                "second",
                findColumn(listener.columns, "name").getNewValue()
        );
    }

    @Test
    void debugListenerPrintsSqlParametersAndTimingForBothOutcomes() {
        CapturingDebugListener listener = new CapturingDebugListener();
        MappedStatement statement = statement(Command.QUERY, params("id", 9));

        listener.before(statement, session(null));
        listener.afterReturn("result", statement, session(null));
        listener.exception(new IllegalStateException("failed"), statement, session(null));

        assertEquals(2, listener.infoMessages.size());
        assertTrue(
                listener.infoMessages.get(0).contains("select @arg(id)"),
                listener.infoMessages.get(0)
        );
        assertTrue(listener.infoMessages.get(0).contains("[9]"));
        assertTrue(listener.infoMessages.get(0).contains("ms"));
        assertEquals("异常：failed", listener.errorMessages.get(0));
    }

    private MappedStatement statement(Command command, List<MappedParam> params) {
        return statement(methodInfo(), command, params);
    }

    private MethodInfo methodInfo() {
        Configuration configuration = new Configuration();
        DefaultTableFactory tableFactory = new DefaultTableFactory();
        tableFactory.addTableInfo(Account.class);
        configuration.setTableFactory(tableFactory);
        return new MethodInfo()
                .setConfiguration(configuration)
                .setId("audit-operation")
                .setSql("select @arg(id)");
    }

    private MappedStatement statement(
            MethodInfo methodInfo,
            Command command,
            List<MappedParam> params
    ) {
        return new MappedStatement.Builder()
                .methodInfo(methodInfo)
                .command(command)
                .tableSet(Collections.singleton("account"))
                .mappedParamList(params)
                .sql("select @arg(id)")
                .build();
    }

    private List<MappedParam> params(Object... pairs) {
        List<MappedParam> result = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            result.add(new MappedParam()
                    .setParamName((String) pairs[i])
                    .setParamValue(pairs[i + 1]));
        }
        return result;
    }

    private Session session(final Map<String, Object> result) {
        return (Session) Proxy.newProxyInstance(
                Session.class.getClassLoader(),
                new Class[]{Session.class},
                (proxy, method, args) -> "selectOne".equals(method.getName()) ? result : null
        );
    }

    private AbstractAuditListener.AuditColumn findColumn(
            List<AbstractAuditListener.AuditColumn> columns,
            String name
    ) {
        for (AbstractAuditListener.AuditColumn column : columns) {
            if (name.equals(column.getColumn())) {
                return column;
            }
        }
        throw new AssertionError("Missing audit column " + name);
    }

    private static class RecordingAuditListener extends AbstractAuditListener {
        private Command command;
        private Map<String, Object> primary;
        private List<AuditColumn> columns = Collections.emptyList();

        @Override
        protected void handle(
                Command command,
                TableInfo tableInfo,
                Map<String, Object> primValueMap,
                List<AuditColumn> auditColumnList,
                Session session
        ) {
            this.command = command;
            this.primary = primValueMap;
            this.columns = auditColumnList;
        }

        @Override
        protected boolean intercept(TableInfo tableInfo, ColumnInfo columnInfo) {
            return true;
        }
    }

    private static class ListenerFiltered extends RecordingAuditListener {
        @Override
        protected boolean intercept(MappedStatement mappedStatement) {
            return false;
        }
    }

    private static class CapturingDebugListener extends DebugListener {
        private final List<String> infoMessages = new ArrayList<>();
        private final List<String> errorMessages = new ArrayList<>();

        @Override
        protected void info(String msg) {
            infoMessages.add(msg);
        }

        @Override
        protected void error(String msg) {
            errorMessages.add(msg);
        }
    }
}
