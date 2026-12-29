package com.dream.antlr.smt;

/**
 * MySQL 用户变量，例如 @name。
 */
public class UserVariableStatement extends Statement {
    private String name;

    public UserVariableStatement(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return true;
    }

    @Override
    public UserVariableStatement clone() {
        UserVariableStatement userVariableStatement =
                (UserVariableStatement) super.clone();
        userVariableStatement.setName(name);
        return userVariableStatement;
    }
}
