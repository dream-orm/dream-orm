package com.dream.antlr.sql;

import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.smt.SymbolStatement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class ToIoTDBTest {
    private final ToSQL toSQL = new ToIoTDB();

    @Test
    public void testIdentifier() throws AntlrException {
        assertEquals("SELECT \"t\".\"id\" FROM \"t\"", translate("SELECT `t`.`id` FROM `t`"));
        assertEquals("SELECT \"t\".\"id\" AS \"id\" FROM \"t\"", translate("SELECT `t`.`id` AS 'id' FROM `t`"));
        assertEquals("\"a\"\"b\"", toSQL.toStr(new SymbolStatement.SingleMarkStatement("a\"b"), null, null));
    }

    @Test
    public void testLimit() throws AntlrException {
        assertEquals("SELECT * FROM \"t\" LIMIT 10", translate("SELECT * FROM `t` LIMIT 10"));
        assertEquals("SELECT * FROM \"t\" OFFSET 5 LIMIT 10", translate("SELECT * FROM `t` LIMIT 5,10"));
        assertEquals("SELECT * FROM \"t\" OFFSET 20 LIMIT 10", translate("SELECT * FROM `t` LIMIT 10 OFFSET 20"));
    }

    @Test
    public void testInsert() throws AntlrException {
        assertEquals("INSERT INTO \"t\"(\"id\")VALUES(?)", translate("INSERT INTO `t`(`id`)VALUES(?)"));
    }

    @Test
    public void testInsertIgnoreRejected() throws AntlrException {
        try {
            translate("INSERT IGNORE INTO `t`(`id`)VALUES(?)");
            fail("INSERT IGNORE must be rejected");
        } catch (AntlrException e) {
            assertTrue(e.getMessage().contains("INSERT IGNORE"));
        }
    }

    @Test
    public void testReplaceIntoRejected() throws AntlrException {
        try {
            translate("REPLACE INTO `t`(`id`)VALUES(?)");
            fail("REPLACE INTO must be rejected");
        } catch (AntlrException e) {
            assertTrue(e.getMessage().contains("REPLACE INTO"));
        }
    }

    @Test
    public void testFunction() throws AntlrException {
        assertEquals("SELECT COALESCE(\"x\",0) FROM \"t\"", translate("SELECT IFNULL(`x`,0) FROM `t`"));
        assertEquals("SELECT LENGTH(\"x\") FROM \"t\"", translate("SELECT CHAR_LENGTH(`x`) FROM `t`"));
        assertEquals("SELECT LOWER(\"x\") FROM \"t\"", translate("SELECT LCASE(`x`) FROM `t`"));
        assertEquals("SELECT UPPER(\"x\") FROM \"t\"", translate("SELECT UCASE(`x`) FROM `t`"));
        assertEquals("SELECT SUBSTRING(\"x\",1,2) FROM \"t\"", translate("SELECT SUBSTR(`x`,1,2) FROM `t`"));
        assertEquals("SELECT STRPOS(\"x\",'a') FROM \"t\"", translate("SELECT INSTR(`x`,'a') FROM `t`"));
    }

    @Test
    public void testUpdateDelete() throws AntlrException {
        assertEquals("UPDATE \"t\" SET \"model\"='A' WHERE \"device_id\"='d1'",
                translate("UPDATE `t` SET `model`='A' WHERE `device_id`='d1'"));
        assertEquals("DELETE FROM \"t\" WHERE \"time\"=?",
                translate("DELETE FROM `t` WHERE `time`=?"));
    }

    private String translate(String sql) throws AntlrException {
        PackageStatement statement = (PackageStatement) new PackageExpr(new ExprReader(sql), null).expr();
        return toSQL.toStr(statement, null, null);
    }
}
