package com.dream.antlr.smt;

/**
 * MySQL SELECT ... INTO 子句。
 */
public class SelectIntoStatement extends Statement {
    private Mode mode;
    private Statement targets;
    private String characterSet;
    private Statement fieldsTerminated;
    private Statement fieldsOptionallyEnclosed;
    private boolean optionallyKeyword;
    private Statement fieldsEscaped;
    private Statement linesStarting;
    private Statement linesTerminated;

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public Statement getTargets() {
        return targets;
    }

    public void setTargets(Statement targets) {
        this.targets = targets;
    }

    public String getCharacterSet() {
        return characterSet;
    }

    public void setCharacterSet(String characterSet) {
        this.characterSet = characterSet;
    }

    public Statement getFieldsTerminated() {
        return fieldsTerminated;
    }

    public void setFieldsTerminated(Statement fieldsTerminated) {
        this.fieldsTerminated = fieldsTerminated;
    }

    public Statement getFieldsOptionallyEnclosed() {
        return fieldsOptionallyEnclosed;
    }

    public void setFieldsOptionallyEnclosed(Statement fieldsOptionallyEnclosed) {
        this.fieldsOptionallyEnclosed = fieldsOptionallyEnclosed;
    }

    public boolean isOptionallyKeyword() {
        return optionallyKeyword;
    }

    public void setOptionallyKeyword(boolean optionallyKeyword) {
        this.optionallyKeyword = optionallyKeyword;
    }

    public Statement getFieldsEscaped() {
        return fieldsEscaped;
    }

    public void setFieldsEscaped(Statement fieldsEscaped) {
        this.fieldsEscaped = fieldsEscaped;
    }

    public Statement getLinesStarting() {
        return linesStarting;
    }

    public void setLinesStarting(Statement linesStarting) {
        this.linesStarting = linesStarting;
    }

    public Statement getLinesTerminated() {
        return linesTerminated;
    }

    public void setLinesTerminated(Statement linesTerminated) {
        this.linesTerminated = linesTerminated;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(
                targets,
                fieldsTerminated,
                fieldsOptionallyEnclosed,
                fieldsEscaped,
                linesStarting,
                linesTerminated
        );
    }

    @Override
    public SelectIntoStatement clone() {
        SelectIntoStatement selectIntoStatement =
                (SelectIntoStatement) super.clone();
        selectIntoStatement.setMode(mode);
        selectIntoStatement.setTargets(clone(targets));
        selectIntoStatement.setCharacterSet(characterSet);
        selectIntoStatement.setFieldsTerminated(clone(fieldsTerminated));
        selectIntoStatement.setFieldsOptionallyEnclosed(
                clone(fieldsOptionallyEnclosed)
        );
        selectIntoStatement.setOptionallyKeyword(optionallyKeyword);
        selectIntoStatement.setFieldsEscaped(clone(fieldsEscaped));
        selectIntoStatement.setLinesStarting(clone(linesStarting));
        selectIntoStatement.setLinesTerminated(clone(linesTerminated));
        return selectIntoStatement;
    }

    /**
     * SELECT INTO 的目标类型：用户变量、OUTFILE 或 DUMPFILE。
     */
    public enum Mode {
        VARIABLES,
        OUTFILE,
        DUMPFILE
    }
}
