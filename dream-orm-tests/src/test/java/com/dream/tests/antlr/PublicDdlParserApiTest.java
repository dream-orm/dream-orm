package com.dream.tests.antlr;

import com.dream.antlr.expr.*;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.smt.WithStatement;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 验证可从其他模块直接调用的 DDL 表达式解析入口。
 */
class PublicDdlParserApiTest {

    @Test
    void parsesCompleteDdlStatementsThroughPublicClasses()
            throws Exception {
        assertEquals(
                DdlStatement.Kind.CREATE_TABLE,
                createStatement(
                        "CREATE TABLE account(id INT)"
                ).getKind()
        );
        assertEquals(
                DdlStatement.Kind.ALTER_TABLE,
                alterStatement(
                        "ALTER TABLE account ADD COLUMN name VARCHAR(32)"
                ).getKind()
        );
        assertEquals(
                DdlStatement.Kind.DROP_TABLE,
                dropStatement("DROP TABLE account").getKind()
        );
        assertEquals(
                DdlStatement.Kind.RENAME_TABLE,
                renameStatement(
                        "RENAME TABLE account TO account_v2"
                ).getKind()
        );
        assertEquals(
                DdlStatement.Kind.TRUNCATE_TABLE,
                truncateStatement(
                        "TRUNCATE TABLE account"
                ).getKind()
        );
    }

    @Test
    void parsesStandaloneDdlFragmentsThroughPublicClasses()
            throws Exception {
        DdlStatement.ColumnDefinition columnDefinition =
                new ColumnDefinitionExpr(
                        new ExprReader(
                                "name VARCHAR(32) NOT NULL"
                        ),
                        null,
                        false
                ).parse();
        assertEquals(
                "VARCHAR(32)",
                columnDefinition.getTypeDefinition().getDefinition()
        );

        DdlStatement.ColumnPosition position =
                (DdlStatement.ColumnPosition)
                        new ColumnPositionExpr(
                                new ExprReader("AFTER id"),
                                null
                        ).expr();
        assertEquals(
                "id",
                ((SymbolStatement) position.getColumn()).getValue()
        );

        DdlStatement.TableConstraint constraint =
                (DdlStatement.TableConstraint)
                        new TableConstraintExpr(
                                new ExprReader("PRIMARY KEY(id)"),
                                null
                        ).expr();
        assertEquals(
                DdlStatement.TableConstraint.Type.PRIMARY_KEY,
                constraint.getType()
        );

        DdlStatement.AlterAction action =
                (DdlStatement.AlterAction)
                        new AlterActionExpr(
                                new ExprReader(
                                        "ADD COLUMN age INT"
                                ),
                                null
                        ).expr();
        assertEquals(
                DdlStatement.AlterAction.Type.ADD_COLUMN,
                action.getType()
        );

        List<DdlStatement.IndexColumn> indexColumns =
                new DdlIndexColumnListExpr(
                        new ExprReader("(id,name DESC)"),
                        null
                ).parse();
        assertEquals(2, indexColumns.size());
        assertEquals("DESC", indexColumns.get(1).getDirection());

        DdlStatement.ColumnReference reference =
                new DdlColumnReferenceExpr(
                        new ExprReader(
                                "account(id) ON DELETE CASCADE"
                        ),
                        null
                ).parseReference();
        assertEquals("CASCADE", reference.getOnDelete());

        List<DdlStatement.PartitionDefinition> definitions =
                new DdlPartitionDefinitionExpr(
                        new ExprReader(
                                "(PARTITION p0 VALUES LESS THAN (10))"
                        ),
                        null
                ).parseDefinitions();
        assertEquals(1, definitions.size());
        assertTrue(definitions.get(0).getName() != null);
    }

    @Test
    void parsesCteAliasThroughPublicExpressionClass()
            throws Exception {
        WithStatement.WithAliasStatement alias =
                (WithStatement.WithAliasStatement)
                        new WithAliasExpr(
                                new ExprReader(
                                        "cte(id) AS ("
                                                + "SELECT id FROM account)"
                                ),
                                null
                        ).expr();
        assertNotNull(alias.getAliasStatement());
        assertNotNull(alias.getColumns());
        assertNotNull(alias.getStatement());
    }

    private DdlStatement createStatement(String sql) throws Exception {
        return (DdlStatement) new CreateDdlExpr(
                new ExprReader(sql),
                null
        ).expr();
    }

    private DdlStatement alterStatement(String sql) throws Exception {
        return (DdlStatement) new AlterDdlExpr(
                new ExprReader(sql),
                null
        ).expr();
    }

    private DdlStatement dropStatement(String sql) throws Exception {
        return (DdlStatement) new DropDdlExpr(
                new ExprReader(sql),
                null
        ).expr();
    }

    private DdlStatement renameStatement(String sql) throws Exception {
        return (DdlStatement) new RenameDdlExpr(
                new ExprReader(sql),
                null
        ).expr();
    }

    private DdlStatement truncateStatement(String sql) throws Exception {
        return (DdlStatement) new TruncateDdlExpr(
                new ExprReader(sql),
                null
        ).expr();
    }
}
