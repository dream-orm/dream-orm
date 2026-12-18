package com.dream.antlr.smt;

/**
 * MySQL LOAD DATA {@code [LOCAL] INFILE} 语句。
 */
public class LoadDataStatement extends Statement {
    private String priority;
    private boolean local;
    private Statement infile;
    private String conflictMode;
    private Statement table;
    private Statement characterSet;
    private boolean fieldsSpecified;
    private Statement fieldsTerminatedBy;
    private boolean optionallyEnclosed;
    private Statement enclosedBy;
    private Statement escapedBy;
    private boolean linesSpecified;
    private Statement linesStartingBy;
    private Statement linesTerminatedBy;
    private Statement ignoreLines;
    private Statement columns;
    private Statement setStatement;

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public boolean isLocal() {
        return local;
    }

    public void setLocal(boolean local) {
        this.local = local;
    }

    public Statement getInfile() {
        return infile;
    }

    public void setInfile(Statement infile) {
        this.infile = infile;
    }

    public String getConflictMode() {
        return conflictMode;
    }

    public void setConflictMode(String conflictMode) {
        this.conflictMode = conflictMode;
    }

    public Statement getTable() {
        return table;
    }

    public void setTable(Statement table) {
        this.table = table;
    }

    public Statement getCharacterSet() {
        return characterSet;
    }

    public void setCharacterSet(Statement characterSet) {
        this.characterSet = characterSet;
    }

    public boolean isFieldsSpecified() {
        return fieldsSpecified;
    }

    public void setFieldsSpecified(boolean fieldsSpecified) {
        this.fieldsSpecified = fieldsSpecified;
    }

    public Statement getFieldsTerminatedBy() {
        return fieldsTerminatedBy;
    }

    public void setFieldsTerminatedBy(Statement fieldsTerminatedBy) {
        this.fieldsTerminatedBy = fieldsTerminatedBy;
    }

    public boolean isOptionallyEnclosed() {
        return optionallyEnclosed;
    }

    public void setOptionallyEnclosed(boolean optionallyEnclosed) {
        this.optionallyEnclosed = optionallyEnclosed;
    }

    public Statement getEnclosedBy() {
        return enclosedBy;
    }

    public void setEnclosedBy(Statement enclosedBy) {
        this.enclosedBy = enclosedBy;
    }

    public Statement getEscapedBy() {
        return escapedBy;
    }

    public void setEscapedBy(Statement escapedBy) {
        this.escapedBy = escapedBy;
    }

    public boolean isLinesSpecified() {
        return linesSpecified;
    }

    public void setLinesSpecified(boolean linesSpecified) {
        this.linesSpecified = linesSpecified;
    }

    public Statement getLinesStartingBy() {
        return linesStartingBy;
    }

    public void setLinesStartingBy(Statement linesStartingBy) {
        this.linesStartingBy = linesStartingBy;
    }

    public Statement getLinesTerminatedBy() {
        return linesTerminatedBy;
    }

    public void setLinesTerminatedBy(Statement linesTerminatedBy) {
        this.linesTerminatedBy = linesTerminatedBy;
    }

    public Statement getIgnoreLines() {
        return ignoreLines;
    }

    public void setIgnoreLines(Statement ignoreLines) {
        this.ignoreLines = ignoreLines;
    }

    public Statement getColumns() {
        return columns;
    }

    public void setColumns(Statement columns) {
        this.columns = columns;
    }

    public Statement getSetStatement() {
        return setStatement;
    }

    public void setSetStatement(Statement setStatement) {
        this.setStatement = setStatement;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(
                infile,
                table,
                characterSet,
                fieldsTerminatedBy,
                enclosedBy,
                escapedBy,
                linesStartingBy,
                linesTerminatedBy,
                ignoreLines,
                columns,
                setStatement
        );
    }

    @Override
    public LoadDataStatement clone() {
        LoadDataStatement statement = (LoadDataStatement) super.clone();
        statement.setPriority(priority);
        statement.setLocal(local);
        statement.setInfile(clone(infile));
        statement.setConflictMode(conflictMode);
        statement.setTable(clone(table));
        statement.setCharacterSet(clone(characterSet));
        statement.setFieldsSpecified(fieldsSpecified);
        statement.setFieldsTerminatedBy(clone(fieldsTerminatedBy));
        statement.setOptionallyEnclosed(optionallyEnclosed);
        statement.setEnclosedBy(clone(enclosedBy));
        statement.setEscapedBy(clone(escapedBy));
        statement.setLinesSpecified(linesSpecified);
        statement.setLinesStartingBy(clone(linesStartingBy));
        statement.setLinesTerminatedBy(clone(linesTerminatedBy));
        statement.setIgnoreLines(clone(ignoreLines));
        statement.setColumns(clone(columns));
        statement.setSetStatement(clone(setStatement));
        return statement;
    }
}
