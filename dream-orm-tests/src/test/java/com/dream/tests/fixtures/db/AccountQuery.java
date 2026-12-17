package com.dream.tests.fixtures.db;

import com.dream.template.annotation.Conditional;
import com.dream.template.condition.EqCondition;
import com.dream.template.condition.GtCondition;

public class AccountQuery {
    @Conditional(EqCondition.class)
    private String name;

    @Conditional(GtCondition.class)
    private Integer age;

    public AccountQuery() {
    }

    public AccountQuery(String name, Integer age) {
        this.name = name;
        this.age = age;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }
}
