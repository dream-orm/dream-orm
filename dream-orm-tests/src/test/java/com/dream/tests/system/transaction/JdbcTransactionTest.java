package com.dream.tests.system.transaction;

import com.dream.system.transaction.JdbcTransaction;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcTransactionTest {
    private JdbcDataSource dataSource;

    @BeforeEach
    void prepareDatabase() throws Exception {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:jdbc_tx_"
                + UUID.randomUUID().toString().replace("-", "")
                + ";DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        try (Connection connection = dataSource.getConnection();
             java.sql.Statement statement = connection.createStatement()) {
            statement.execute("create table journal (id int primary key, note varchar(32))");
        }
    }

    @Test
    void opensOneConnectionWithTheConfiguredAutoCommitValueAndCommits() throws Exception {
        JdbcTransaction transaction = new JdbcTransaction(dataSource);
        transaction.setAutoCommit(false);

        Connection first = transaction.getConnection();
        Connection second = transaction.getConnection();

        assertEquals(first, second);
        assertFalse(first.getAutoCommit());
        assertFalse(transaction.isAutoCommit());
        insert(first, 1, "committed");
        transaction.commit();
        transaction.close();

        assertEquals(1, count());
    }

    @Test
    void rollbackDiscardsWritesAndCloseRemovesAnUncommittedTransaction() throws Exception {
        JdbcTransaction transaction = new JdbcTransaction(dataSource);
        transaction.setAutoCommit(false);
        Connection connection = transaction.getConnection();
        insert(connection, 1, "rolled back");

        transaction.rollback();
        transaction.close();

        assertEquals(0, count());
    }

    @Test
    void autoCommitConnectionsDoNotReceiveExplicitCommitOrRollback() throws Exception {
        JdbcTransaction transaction = new JdbcTransaction(dataSource);
        transaction.setAutoCommit(true);
        Connection connection = transaction.getConnection();
        insert(connection, 1, "automatic");

        transaction.rollback();
        transaction.commit();
        transaction.close();

        assertEquals(1, count());
        assertTrue(transaction.isAutoCommit());
    }

    @Test
    void wrapsSqlFailuresWithStableContext() {
        JdbcDataSource failing = new JdbcDataSource();
        JdbcTransaction transaction = new JdbcTransaction(failing);

        assertThrows(java.sql.SQLException.class, transaction::getConnection);
        transaction.commit();
        transaction.rollback();
        transaction.close();
    }

    private void insert(Connection connection, int id, String note) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into journal(id,note) values(?,?)")) {
            statement.setInt(1, id);
            statement.setString(2, note);
            statement.executeUpdate();
        }
    }

    private int count() throws Exception {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("select count(*) from journal");
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getInt(1);
        }
    }
}
