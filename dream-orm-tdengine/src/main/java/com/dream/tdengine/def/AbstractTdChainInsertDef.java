package com.dream.tdengine.def;

import com.dream.antlr.smt.InsertStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.flex.def.AbstractInsertDef;
import com.dream.flex.def.InsertDef;
import com.dream.flex.factory.FlexInsertFactory;
import com.dream.flex.mapper.FlexMapper;
import com.dream.tdengine.statement.TdFileStatement;
import com.dream.tdengine.statement.TdInsertStatement;

/**
 * TDengine 链式插入定义的公共基类。
 * 在普通 INSERT AST 上支持 {@code FILE} 文件导入子句，并负责把链式定义交给 FlexMapper 执行。
 */
public abstract class AbstractTdChainInsertDef extends AbstractInsertDef implements InsertDef, TdChainInsert {
    private FlexMapper flexMapper;

    public AbstractTdChainInsertDef(InsertStatement statement, FlexInsertFactory creatorFactory, FlexMapper flexMapper) {
        super(statement, creatorFactory);
        this.flexMapper = flexMapper;
    }

    protected TdChainInsertDef file(String file) {
        TdInsertStatement tdInsertStatement = (TdInsertStatement) statement();
        ListColumnStatement listColumnStatement = new ListColumnStatement(",");
        listColumnStatement.add(new SymbolStatement.StrStatement(file));
        TdFileStatement tdFileStatement = new TdFileStatement();
        tdFileStatement.setParamsStatement(listColumnStatement);
        tdInsertStatement.setValues(tdFileStatement);
        return (TdChainInsertDef) creatorFactory().newInsertDef(statement());
    }

    @Override
    public int execute() {
        return flexMapper.execute(this);
    }
}
