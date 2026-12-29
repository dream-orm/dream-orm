package com.dream.tests.fixtures.db;

import com.dream.system.annotation.Mapper;
import com.dream.system.annotation.Param;
import com.dream.system.annotation.Sql;

import java.util.List;

/**
 * 映射缓存与 Inject 基线使用的显式列 Mapper。
 */
@Mapper
public interface MappingCompilationMapper {
    @Sql("select id,name,age from account where id=@arg(id)")
    Account selectById(@Param("id") Long id);

    @Sql("select id,name,age from account where name=@arg(name) order by id")
    List<Account> selectByName(@Param("name") String name);
}
