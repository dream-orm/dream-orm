package com.dream.tests.fixtures.db;

import com.dream.system.annotation.Mapper;
import com.dream.system.annotation.Param;
import com.dream.system.annotation.Sql;

import java.util.List;

@Mapper
public interface AccountMapper {
    @Sql("select @*() from account where name=@?(name) order by id")
    List<Account> selectByName(@Param("name") String name);

    @Sql("update account set name=@?(newName) where name=@?(oldName)")
    int rename(@Param("oldName") String oldName, @Param("newName") String newName);
}
