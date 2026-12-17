package com.dream.tests.fixtures.db;

import com.dream.system.annotation.Column;
import com.dream.system.annotation.Table;
import com.dream.template.annotation.validate.NotExist;

@Table("unique_account")
public class UniqueAccount {
    @Column("name")
    @NotExist(table = "unique_account", column = "name", msg = "账号已存在")
    private String name;

    public UniqueAccount() {
    }

    public UniqueAccount(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
