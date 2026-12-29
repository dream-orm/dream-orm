package com.dream.flex.def;

import com.dream.antlr.smt.CaseStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;

/**
 * Flex CASE 表达式结果的列定义，用于组装 CASE WHEN 分支的返回列。
 */
public class CaseColumnDef extends ColumnDef {
    public CaseColumnDef(Statement statement) {
        super(statement);
    }

    public static class Builder {

        ListColumnStatement listColumnStatement = new ListColumnStatement(" ");
        CaseStatement.WhenThenStatement whenThenStatement;
        private CaseStatement caseStatement = new CaseStatement();

        public Builder(ColumnDef columnDef) {
            caseStatement.setCaseColumn(columnDef.getStatement());
        }

        public Then when(Object column) {
            if (column instanceof Number) {
                return when(new ColumnDef(new SymbolStatement.LetterStatement(String.valueOf(column))));
            } else {
                return when(new ColumnDef(new SymbolStatement.StrStatement(String.valueOf(column))));
            }
        }

        public Then when(ColumnDef columnDef) {
            this.whenThenStatement = new CaseStatement.WhenThenStatement();
            this.whenThenStatement.setWhen(columnDef.getStatement());
            listColumnStatement.add(whenThenStatement);
            return new Then(this);
        }

        public Builder else_(Object elseValue) {
            if (elseValue instanceof Number) {
                return else_(new ColumnDef(new SymbolStatement.LetterStatement(String.valueOf(elseValue))));
            } else {
                return else_(new ColumnDef(new SymbolStatement.StrStatement(String.valueOf(elseValue))));
            }
        }

        public Builder else_(ColumnDef columnDef) {
            caseStatement.setElseColumn(columnDef.getStatement());
            return this;
        }

        public CaseColumnDef end() {
            caseStatement.setWhenThenList(listColumnStatement);
            return new CaseColumnDef(caseStatement);
        }

        public static class Then {

            private Builder builder;

            public Then(Builder builder) {
                this.builder = builder;
            }

            public Builder then(Object column) {
                if (column instanceof Number) {
                    return then(new ColumnDef(new SymbolStatement.LetterStatement(String.valueOf(column))));
                } else {
                    return then(new ColumnDef(new SymbolStatement.StrStatement(String.valueOf(column))));
                }
            }

            public Builder then(ColumnDef columnDef) {
                builder.whenThenStatement.setThen(columnDef.getStatement());
                return builder;
            }
        }
    }
}
