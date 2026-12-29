package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.CharacterTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;

/**
 * Character/char 类型处理器注册器。
 * 为 CHAR、VARCHAR 及国家字符类型注册单字符转换处理器。
 */
public class CharacterTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Character> getTypeHandler() {
        return new CharacterTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(char.class, Types.CHAR),
                TypeUtil.hash(Character.class, Types.CHAR),
                TypeUtil.hash(char.class, Types.VARCHAR),
                TypeUtil.hash(Character.class, Types.VARCHAR),
                TypeUtil.hash(char.class, Types.NCHAR),
                TypeUtil.hash(Character.class, Types.NCHAR),
                TypeUtil.hash(char.class, Types.NVARCHAR),
                TypeUtil.hash(Character.class, Types.NVARCHAR),
                TypeUtil.hash(char.class, Types.NULL),
                TypeUtil.hash(Character.class, Types.NULL)
        };
    }
}
