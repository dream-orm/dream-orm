package com.dream.tests.template.sequence;

import com.dream.system.annotation.Column;
import com.dream.system.annotation.Id;
import com.dream.system.config.BatchMappedStatement;
import com.dream.system.config.MappedParam;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.system.table.ColumnInfo;
import com.dream.system.table.TableInfo;
import com.dream.template.sequence.AbstractSequence;
import com.dream.template.sequence.AutoIncrementSequence;
import com.dream.template.sequence.BatchSequence;
import com.dream.template.sequence.Sequence;
import org.junit.jupiter.api.Test;

import java.sql.Types;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class SequenceTest {

    @Test
    void abstractSequenceOnlyFillsEmptyPrimaryKeyParameters() throws Exception {
        TableInfo table = table();
        MappedParam empty = new MappedParam();
        MappedStatement statement = statement(empty);
        StubSequence sequence = new StubSequence(100L, 101L);

        sequence.sequence(table, statement, null);

        assertEquals(100L, empty.getParamValue());
        assertEquals(1, sequence.calls);
    }

    @Test
    void abstractSequenceDoesNotReplaceAnExistingPrimaryKeyValue() {
        MappedParam existing = new MappedParam().setParamValue(99L);
        StubSequence sequence = new StubSequence(100L);

        sequence.sequence(table(), statement(existing), null);

        assertEquals(99L, existing.getParamValue());
        assertEquals(0, sequence.calls);
    }

    @Test
    void abstractSequenceLeavesTheParameterNullWhenNoSequenceValueExists() throws Exception {
        MappedParam parameter = new MappedParam();
        StubSequence sequence = new StubSequence((Object[]) null);

        sequence.sequence(table(), statement(parameter), null);

        assertNull(parameter.getParamValue());
        assertEquals(1, sequence.calls);
    }

    @Test
    void autoIncrementSequenceIsADelegatingNoOp() {
        AutoIncrementSequence sequence = new AutoIncrementSequence();

        assertTrue(sequence.isAutoIncrement(table()));
        sequence.sequence(table(), statement(), "ignored");
    }

    @Test
    void batchSequenceDelegatesEveryChildWhenInheritedSequenceIsNotAutoIncrement() {
        final int[] calls = {0};
        Sequence delegate = new Sequence() {
            @Override
            public boolean isAutoIncrement(TableInfo tableInfo) {
                return false;
            }

            @Override
            public void sequence(TableInfo tableInfo, MappedStatement mappedStatement, Object result) {
                calls[0]++;
            }
        };
        BatchSequence sequence = new BatchSequence(delegate);
        BatchMappedStatement batch = new BatchMappedStatement(Arrays.asList(
                statement(),
                statement(),
                statement()
        ));

        assertFalse(sequence.isAutoIncrement(table()));
        sequence.sequence(table(), batch, null);

        assertEquals(3, calls[0]);
    }

    @Test
    void batchSequenceSkipsAutoIncrementDelegates() {
        AutoIncrementSequence autoIncrement = new AutoIncrementSequence();
        BatchSequence sequence = new BatchSequence(autoIncrement);
        BatchMappedStatement batch = new BatchMappedStatement(
                Collections.<MappedStatement>singletonList(statement())
        );

        assertTrue(sequence.isAutoIncrement(table()));
        sequence.sequence(table(), batch, null);
    }

    private StubSequence sequence(Object value) {
        return new StubSequence(value);
    }

    private MappedStatement statement(MappedParam... params) {
        return new MappedStatement.Builder()
                .methodInfo(new MethodInfo())
                .mappedParamList(Arrays.asList(params))
                .build();
    }

    private TableInfo table() {
        try {
            ColumnInfo primary = new ColumnInfo(
                    "account",
                    "id",
                    KeyBean.class.getDeclaredField("id"),
                    Types.BIGINT
            );
            return new TableInfo(
                    "account",
                    KeyBean.class,
                    Collections.singletonList(primary),
                    Collections.singletonMap("id", primary)
            );
        } catch (NoSuchFieldException e) {
            throw new AssertionError(e);
        }
    }

    private static class StubSequence extends AbstractSequence {
        private final Object[] values;
        private int calls;

        private StubSequence(Object... values) {
            this.values = values;
        }

        @Override
        protected Object sequence(ColumnInfo columnInfo) {
            Object value = values == null || calls >= values.length ? null : values[calls];
            calls++;
            return value;
        }
    }

    private static class KeyBean {
        @Id
        @Column("id")
        private long id;
    }
}
