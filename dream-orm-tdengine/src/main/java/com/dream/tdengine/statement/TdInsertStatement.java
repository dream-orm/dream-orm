package com.dream.tdengine.statement;

import com.dream.antlr.smt.InsertStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;

/**
 * TDengine INSERT AST 扩展。
 * 在通用插入字段之外保存 USING 超级表、标签列和标签值，支持子表与标签的联合写入及深层复制。
 */
public class TdInsertStatement extends InsertStatement {
    private Statement stdTable;
    private Statement tagColumn;
    private ListColumnStatement tags;

    @Override
    public int getNameId() {
        return InsertStatement.class.getSimpleName().hashCode();
    }

    public Statement getStdTable() {
        return stdTable;
    }

    public void setStdTable(Statement stdTable) {
        this.stdTable = stdTable;
    }

    public Statement getTagColumn() {
        return tagColumn;
    }

    public void setTagColumn(Statement tagColumn) {
        this.tagColumn = tagColumn;
    }

    public ListColumnStatement getTags() {
        return tags;
    }

    public void setTags(ListColumnStatement tags) {
        this.tags = tags;
    }

    @Override
    public TdInsertStatement clone() {
        TdInsertStatement tdInsertStatement = (TdInsertStatement) super.clone();
        tdInsertStatement.setStdTable(clone(stdTable));
        tdInsertStatement.setTags((ListColumnStatement) clone(tags));
        return tdInsertStatement;
    }
}
