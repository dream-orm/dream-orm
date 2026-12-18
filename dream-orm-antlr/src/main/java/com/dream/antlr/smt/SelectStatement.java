package com.dream.antlr.smt;

import java.util.ArrayList;
import java.util.List;

/**
 * SELECT 字段列表 AST。
 * 保存 DISTINCT、MySQL 查询修饰符、optimizer hint 和选择列表达式。
 */
public class SelectStatement extends Statement {
    private Statement hint;
    private boolean distinct;
    private List<String> modifiers = new ArrayList<>();
    private ListColumnStatement selectList;

    public Statement getHint() {
        return hint;
    }

    public void setHint(Statement hint) {
        this.hint = hint;
    }

    public boolean isDistinct() {
        return distinct;
    }

    public void setDistinct(boolean distinct) {
        this.distinct = distinct;
    }

    public List<String> getModifiers() {
        return modifiers;
    }

    public void setModifiers(List<String> modifiers) {
        this.modifiers = modifiers;
    }

    public void addModifier(String modifier) {
        modifiers.add(modifier);
    }

    public ListColumnStatement getSelectList() {
        return selectList;
    }

    public void setSelectList(ListColumnStatement selectList) {
        this.selectList = selectList;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(hint, selectList);
    }

    @Override
    public SelectStatement clone() {
        SelectStatement selectStatement = (SelectStatement) super.clone();
        selectStatement.setHint(clone(hint));
        selectStatement.setDistinct(distinct);
        selectStatement.setModifiers(new ArrayList<>(modifiers));
        selectStatement.setSelectList((ListColumnStatement) clone(selectList));
        return selectStatement;
    }
}
