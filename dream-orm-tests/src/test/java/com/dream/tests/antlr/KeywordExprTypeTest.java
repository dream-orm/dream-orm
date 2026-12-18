package com.dream.tests.antlr;

import com.dream.antlr.config.ExprType;
import com.dream.antlr.read.ExprReader;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

        for (Map.Entry<ExprType, String> entry : keywords.entrySet()) {
            assertEquals(
                    entry.getKey(),
                    new ExprReader(entry.getValue()).push().getExprType(),
                    entry.getValue()
            );
        }
    }

    @Test
    void keepsContextualWordsAsIdentifiers() {
        String[] identifiers = {
                "DATA",
                "FIELDS",
                "COLUMNS",
                "VALUE",
                "ERROR",
                "PATH",
                "NESTED",
                "KEY"
        };
        for (String identifier : identifiers) {
            assertEquals(
                    ExprType.LETTER,
                    new ExprReader(identifier).push().getExprType(),
                    identifier
            );
        }
    }

    @Test
    void keepsRowFunctionCallClassification() {
        assertEquals(
                ExprType.MY_FUNCTION,
                new ExprReader("ROW(1, 2)").push().getExprType()
        );
    }
}
