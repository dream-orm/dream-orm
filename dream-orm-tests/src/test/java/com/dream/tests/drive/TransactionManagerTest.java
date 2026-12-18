package com.dream.tests.drive;

import com.dream.drive.transaction.DriveTransaction;
import com.dream.drive.transaction.Propagation;
import com.dream.drive.transaction.TransManager;
import com.dream.util.exception.DreamRunTimeException;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionManagerTest {
    private JdbcDataSource dataSource;

    @BeforeEach
    void prepareDatabase() throws Exception {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:drive_tx_"
                + UUID.randomUUID().toString().replace("-", "")
                + ";DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        try (Connection connection = dataSource.getConnection();
             java.sql.Statement statement = connection.createStatement()) {
            statement.execute("create table journal (name varchar(32) primary key)");
        }
    }

    @Test
    void requiredCommitsAndReleasesTheThreadTransaction() {
        String result = TransManager.exec(() -> {
            assertTrue(TransManager.isTrans());
            insert("committed");
            return "result";
        });

        assertEquals("result", result);
        assertFalse(TransManager.isTrans());
        assertEquals(1, exists("committed"));
    }

    @Test
    void requiredRollsBackAndWrapsSupplierFailures() {
        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> TransManager.exec(() -> {
                    insert("rolled-back");
                    throw new IllegalStateException("boom");
                })
        );

        assertTrue(exception.getMessage().contains("已回滚"));
        assertFalse(TransManager.isTrans());
        assertEquals(0, exists("rolled-back"));
    }

    @Test
    void requiredNestedCallJoinsTheOuterTransaction() {
        assertThrows(DreamRunTimeException.class, () -> TransManager.exec(() -> {
            insert("outer");
            TransManager.exec(() -> {
                insert("inner");
                return null;
            }, Propagation.REQUIRED);
            throw new IllegalStateException("rollback both");
        }));

        assertEquals(0, countRows());
    }

    @Test
    void requiresNewCommitsIndependentlyWhenOuterRollsBack() {
        assertThrows(DreamRunTimeException.class, () -> TransManager.exec(() -> {
            insert("outer");
            TransManager.exec(() -> {
                insert("inner");
                return null;
            }, Propagation.REQUIRES_NEW);
            assertEquals(1, exists("inner"));
            throw new IllegalStateException("rollback outer");
        }));

        assertEquals(1, countRows());
        assertEquals(1, exists("inner"));
    }

    @Test
    void notSupportedRunsWithoutTheOuterTransactionAndRestoresIt() {
        assertThrows(DreamRunTimeException.class, () -> TransManager.exec(() -> {
            insert("outer");
            TransManager.exec(() -> {
                assertFalse(TransManager.isTrans());
                insert("independent");
                return null;
            }, Propagation.NOT_SUPPORTED);
            assertTrue(TransManager.isTrans());
            throw new IllegalStateException("rollback outer");
        }));

        assertEquals(1, countRows());
        assertEquals(1, exists("independent"));
    }

    @Test
    void supportDoesNotCreateOrOwnATransaction() {
        assertEquals("plain", TransManager.exec(() -> {
            assertFalse(TransManager.isTrans());
            return "plain";
        }, Propagation.SUPPORTS));
        assertFalse(TransManager.isTrans());
    }

    @Test
    void mandatoryNeverAndNestedRejectUnsupportedContexts() {
        DreamRunTimeException mandatory = assertThrows(
                DreamRunTimeException.class,
                () -> TransManager.exec(() -> null, Propagation.MANDATORY)
        );
        DreamRunTimeException nested = assertThrows(
                DreamRunTimeException.class,
                () -> TransManager.exec(() -> null, Propagation.NESTED)
        );
        assertTrue(mandatory.getMessage().contains("MANDATORY"));
        assertTrue(nested.getMessage().contains("不允许嵌套事务"));

        TransManager.exec(() -> {
            DreamRunTimeException never = assertThrows(
                    DreamRunTimeException.class,
                    () -> TransManager.exec(() -> null, Propagation.NEVER)
            );
            assertTrue(never.getMessage().contains("NEVER"));
            return null;
        });
        assertFalse(TransManager.isTrans());
    }

    @Test
    void driveTransactionLeavesAJoinedConnectionOpenUntilTheTransactionManagerFinishes() {
        TransManager.exec(() -> {
            DriveTransaction transaction = new DriveTransaction(dataSource);
            try {
                Connection connection = transaction.getConnection();
                assertFalse(connection.getAutoCommit());
                insert(connection, "joined");
                transaction.close();
                assertFalse(connection.isClosed());
            } catch (Exception e) {
                throw new AssertionError(e);
            }
            return null;
        });

        assertEquals(1, exists("joined"));
    }

    @Test
    void driveTransactionAppliesRequestedAutoCommitMode() throws Exception {
        DriveTransaction transaction = new DriveTransaction(dataSource);
        transaction.setAutoCommit(false);

        Connection connection = transaction.getConnection();
        assertFalse(connection.getAutoCommit());
        assertFalse(transaction.isAutoCommit());

        insert(connection, "manual-commit");
        transaction.commit();
        transaction.close();

        assertEquals(1, exists("manual-commit"));
    }

    private void insert(String name) {
        DriveTransaction transaction = new DriveTransaction(dataSource);
        try {
            insert(transaction.getConnection(), name);
            transaction.close();
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private void insert(Connection connection, String name) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into journal(name) values(?)")) {
            statement.setString(1, name);
            statement.executeUpdate();
        }
    }

    private int exists(String name) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "select count(*) from journal where name=?")) {
            statement.setString(1, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private int countRows() {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("select count(*) from journal");
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getInt(1);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }
}
