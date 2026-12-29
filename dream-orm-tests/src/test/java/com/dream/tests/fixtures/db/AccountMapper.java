package com.dream.tests.fixtures.db;

import com.dream.system.annotation.Mapper;
import com.dream.system.annotation.PageQuery;
import com.dream.system.annotation.Param;
import com.dream.system.annotation.Sql;
import com.dream.system.config.Page;

import java.util.List;
import java.util.Map;

@Mapper
public interface AccountMapper {
    @Sql("select @*() from account where name=@arg(name) order by id")
    List<Account> selectByName(@Param("name") String name);

    @Sql("update account set name=@arg(newName) where name=@arg(oldName)")
    int rename(@Param("oldName") String oldName, @Param("newName") String newName);

    @Sql("select @*() from account where id=@arg(id)")
    Account selectById(@Param("id") Long id);

    @Sql("select name from account where id=@arg(id)")
    String selectNameById(@Param("id") Long id);

    @Sql("select count(*) from account")
    Long countAll();

    @Sql("select id,name,age from account order by id")
    List<Map> selectRows();

    @PageQuery
    @Sql("select @*() from account order by id")
    List<Account> selectPage(@Param("page") Page page);

    @Sql("insert into account(name,age) values(@arg(name),@arg(age))")
    int insertAccount(@Param("name") String name, @Param("age") Integer age);

    @Sql("update account set name=@arg(name),age=@arg(age) where id=@arg(id)")
    int updateAccount(@Param("id") Long id,
                      @Param("name") String name,
                      @Param("age") Integer age);

    @Sql("delete from account where id=@arg(id)")
    int deleteAccount(@Param("id") Long id);
}
