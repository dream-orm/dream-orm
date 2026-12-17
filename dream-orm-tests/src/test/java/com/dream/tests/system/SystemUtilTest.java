package com.dream.tests.system;

import com.dream.antlr.sql.ToPostgreSQL;
import com.dream.system.cache.CacheKey;
import com.dream.system.util.SystemUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SystemUtilTest {

    @Test
    void convertsBetweenSnakeCaseAndCamelCase() {
        assertEquals("userName", SystemUtil.underlineToCamel("USER_NAME"));
        assertEquals("displayName", SystemUtil.underlineToCamel("display_name"));
        assertEquals("name", SystemUtil.underlineToCamel("name_"));
        assertEquals("X", SystemUtil.underlineToCamel("_x"));
        assertNull(SystemUtil.underlineToCamel(null));

        assertEquals("user_name", SystemUtil.camelToUnderline("userName"));
        assertEquals("user_name", SystemUtil.camelToUnderline("UserName"));
        assertEquals("already_snake", SystemUtil.camelToUnderline("already_snake"));
        assertNull(SystemUtil.camelToUnderline(null));
    }

    @Test
    void escapesColumnsForTheDefaultAndConfiguredDialect() {
        assertEquals("`display_name`", SystemUtil.key("display_name"));
        assertEquals("\"display_name\"", SystemUtil.key("display_name", new ToPostgreSQL()));
    }

    @Test
    void buildsEquivalentCacheKeysIgnoringCaseAndWhitespace() {
        CacheKey first = SystemUtil.cacheKey("SELECT id, name FROM account WHERE id=?", 4);
        CacheKey second = SystemUtil.cacheKey("  select id,name\tfrom account where id=?", 4);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, SystemUtil.cacheKey("select id from account where id=?", 4));
    }

    @Test
    void recognizesFieldsThatMustNotBecomeColumns() throws Exception {
        assertTrue(SystemUtil.ignoreField(Fields.class.getDeclaredField("constant")));
        assertTrue(SystemUtil.ignoreField(Fields.class.getDeclaredField("global")));
        assertFalse(SystemUtil.ignoreField(Fields.class.getDeclaredField("value")));
    }

    private static class Fields {
        private static final String constant = "constant";
        private static String global;
        private String value;
    }
}
