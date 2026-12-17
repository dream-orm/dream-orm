package com.dream.tests.system.table;

import com.dream.system.annotation.Column;
import com.dream.system.annotation.Id;
import com.dream.system.annotation.Table;
import com.dream.system.annotation.View;
import com.dream.system.table.ColumnInfo;
import com.dream.system.table.TableInfo;
import com.dream.system.table.factory.DefaultTableFactory;
import com.dream.system.util.SystemUtil;
import org.junit.jupiter.api.Test;

import java.sql.Types;

import static org.junit.jupiter.api.Assertions.*;

class TableMetadataTest {

    @Test
    void registersFieldsByBothJavaNameAndDatabaseColumn() {
        DefaultTableFactory factory = new DefaultTableFactory();
        factory.addTableInfo(AuditLog.class);

        TableInfo table = factory.getTableInfo("audit_log");

        assertNotNull(table);
        assertEquals("audit_log", table.getTable());
        assertSame(AuditLog.class, table.getType());
        assertEquals(5, table.getColumnInfoList().size());
        assertEquals(1, table.getPrimKeys().size());

        ColumnInfo id = table.getColumnInfo("id");
        assertEquals("id", id.getColumn());
        assertEquals("id", id.getName());
        assertEquals(Types.BIGINT, id.getJdbcType());
        assertTrue(id.isPrimary());

        ColumnInfo displayName = table.getColumnInfo("displayName");
        assertSame(displayName, table.getColumnInfo("DISPLAY_NAME"));
        assertEquals("display_name", displayName.getColumn());
        assertEquals(Types.VARCHAR, displayName.getJdbcType());
    }

    @Test
    void derivesNamesFromCamelCaseWhenAnnotationValuesAreEmpty() {
        DefaultTableFactory factory = new DefaultTableFactory();
        factory.addTableInfo(AuditLog.class);
        factory.addTableInfo(CustomTable.class);

        ColumnInfo derived = factory.getTableInfo("audit_log").getColumnInfo("createdAt");
        assertEquals("created_at", derived.getColumn());
        assertNotNull(factory.getTableInfo("AUDIT_LOG"));
        assertNotNull(factory.getTableInfo("custom_log"));
    }

    @Test
    void ignoresTypesWithoutTableAnnotationAndDoesNotReplaceExistingMetadata() {
        DefaultTableFactory factory = new DefaultTableFactory();
        factory.addTableInfo(NotATable.class);
        assertTrue(factory.tableInfos().isEmpty());

        factory.addTableInfo(AuditLog.class);
        TableInfo first = factory.getTableInfo("audit_log");
        factory.addTableInfo(AuditLog.class);

        assertSame(first, factory.getTableInfo("audit_log"));
        assertEquals(1, factory.tableInfos().size());
    }

    @Test
    void resolvesTableNamesThroughViewsWithCycleProtection() {
        assertEquals("audit_log", SystemUtil.getTableName(AuditLog.class));
        assertEquals("audit_log", SystemUtil.getTableName(AuditLogView.class));
        assertEquals("custom_log", SystemUtil.getTableName(CustomTable.class));
        assertNull(SystemUtil.getTableName(NotATable.class));
        assertNull(SystemUtil.getTableName(CycleA.class));
    }

    @Table
    public static class AuditLog {
        @Id
        @Column(jdbcType = Types.BIGINT)
        private long id;

        @Column(value = "display_name", jdbcType = Types.VARCHAR)
        private String displayName;

        @Column
        private long createdAt;
    }

    @View(AuditLog.class)
    public static class AuditLogView {
    }

    @Table("custom_log")
    public static class CustomTable {
        @Column("custom_name")
        private String customName;
    }

    public static class NotATable {
        @Column
        private String value;
    }

    @View(CycleB.class)
    public static class CycleA {
    }

    @View(CycleA.class)
    public static class CycleB {
    }
}
