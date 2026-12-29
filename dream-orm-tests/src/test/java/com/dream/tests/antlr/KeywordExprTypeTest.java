package com.dream.tests.antlr;

import com.dream.antlr.config.ExprType;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.util.ExprUtil;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证词法层对 SQL 语法关键字和上下文标识符的分类边界。
 */
class KeywordExprTypeTest {

    @Test
    void classifiesSyntaxKeywordsAsExprTypes() {
        Map<ExprType, String> keywords =
                new LinkedHashMap<ExprType, String>();
        keywords.put(ExprType.CREATE, "CREATE");
        keywords.put(ExprType.ALTER, "ALTER");
        keywords.put(ExprType.DROP, "DROP");
        keywords.put(ExprType.RENAME, "RENAME");
        keywords.put(ExprType.TRUNCATE, "TRUNCATE");
        keywords.put(ExprType.LOAD, "LOAD");
        keywords.put(ExprType.TABLE, "TABLE");
        keywords.put(ExprType.OUTFILE, "OUTFILE");
        keywords.put(ExprType.DUMPFILE, "DUMPFILE");
        keywords.put(ExprType.INFILE, "INFILE");
        keywords.put(ExprType.LOW_PRIORITY, "LOW_PRIORITY");
        keywords.put(ExprType.HIGH_PRIORITY, "HIGH_PRIORITY");
        keywords.put(ExprType.DELAYED, "DELAYED");
        keywords.put(ExprType.QUICK, "QUICK");
        keywords.put(ExprType.DISTINCTROW, "DISTINCTROW");
        keywords.put(ExprType.RECURSIVE, "RECURSIVE");
        keywords.put(ExprType.STRAIGHT_JOIN, "STRAIGHT_JOIN");
        keywords.put(ExprType.ANY, "ANY");
        keywords.put(ExprType.SOME, "SOME");
        keywords.put(ExprType.CURRENT, "CURRENT");
        keywords.put(ExprType.ROW, "ROW");
        keywords.put(ExprType.ROWS, "ROWS");
        keywords.put(ExprType.RANGE, "RANGE");
        keywords.put(ExprType.GROUPS, "GROUPS");
        keywords.put(ExprType.UNBOUNDED, "UNBOUNDED");
        keywords.put(ExprType.PRECEDING, "PRECEDING");
        keywords.put(ExprType.FOLLOWING, "FOLLOWING");
        keywords.put(ExprType.SHARE, "SHARE");
        keywords.put(ExprType.SKIP, "SKIP");
        keywords.put(ExprType.LOCKED, "LOCKED");
        keywords.put(ExprType.OF, "OF");
        keywords.put(ExprType.RETURNING, "RETURNING");
        keywords.put(ExprType.EMPTY, "EMPTY");
        keywords.put(ExprType.DEFAULT, "DEFAULT");
        keywords.put(ExprType.CHARACTER, "CHARACTER");
        keywords.put(ExprType.LINES, "LINES");
        keywords.put(ExprType.TERMINATED, "TERMINATED");
        keywords.put(ExprType.STARTING, "STARTING");
        keywords.put(ExprType.OPTIONALLY, "OPTIONALLY");
        keywords.put(ExprType.ENCLOSED, "ENCLOSED");
        keywords.put(ExprType.ESCAPED, "ESCAPED");
        keywords.put(ExprType.DUPLICATE, "DUPLICATE");
        keywords.put(ExprType.MODE, "MODE");
        keywords.put(ExprType.BOOLEAN, "BOOLEAN");
        keywords.put(ExprType.LANGUAGE, "LANGUAGE");
        keywords.put(ExprType.QUERY, "QUERY");
        keywords.put(ExprType.EXPANSION, "EXPANSION");
        keywords.put(ExprType.BOTH, "BOTH");
        keywords.put(ExprType.LEADING, "LEADING");
        keywords.put(ExprType.TRAILING, "TRAILING");
        keywords.put(ExprType.DATA, "DATA");
        keywords.put(ExprType.CONCURRENT, "CONCURRENT");
        keywords.put(ExprType.FIELDS, "FIELDS");
        keywords.put(ExprType.NESTED, "NESTED");
        keywords.put(ExprType.PATH, "PATH");
        keywords.put(ExprType.ERROR, "ERROR");
        keywords.put(ExprType.VALUE, "VALUE");
        keywords.put(ExprType.ROLLUP, "ROLLUP");
        keywords.put(ExprType.JSON, "JSON");
        keywords.put(ExprType.SQL_SMALL_RESULT, "SQL_SMALL_RESULT");
        keywords.put(ExprType.SQL_BIG_RESULT, "SQL_BIG_RESULT");
        keywords.put(ExprType.SQL_BUFFER_RESULT, "SQL_BUFFER_RESULT");
        keywords.put(ExprType.SQL_NO_CACHE, "SQL_NO_CACHE");
        keywords.put(ExprType.SQL_CACHE, "SQL_CACHE");
        keywords.put(
                ExprType.SQL_CALC_FOUND_ROWS,
                "SQL_CALC_FOUND_ROWS"
        );

        for (Map.Entry<ExprType, String> entry : keywords.entrySet()) {
            assertEquals(
                    entry.getKey(),
                    new ExprReader(entry.getValue()).push().getExprType(),
                    entry.getValue()
            );
        }
        assertEquals(
                ExprType.POSITION,
                new ExprReader("POSITION('a' IN name)").push().getExprType()
        );
    }

    @Test
    void marksContextualWordsAsIdentifierCompatible() {
        String[] words = {
                "DATA",
                "FIELDS",
                "VALUE",
                "ERROR",
                "PATH",
                "NESTED"
        };
        for (String word : words) {
            ExprType type = new ExprReader(word).push().getExprType();
            assertTrue(
                    ExprUtil.isIdentifierKeyword(type),
                    word
            );
        }
    }

    @Test
    void classifiesRowFunctionWithRowExprType() {
        assertEquals(
                ExprType.ROW,
                new ExprReader("ROW(1, 2)").push().getExprType()
        );
    }
}
