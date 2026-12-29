package com.dream.antlr.smt;

/**
 * ORDER BY 子句 AST。
 * 保存排序项列表，排序项由内部 ASC/DESC 节点明确方向，以便方言进行空值排序、参数占位等转换。
 */
public class OrderStatement extends Statement {
    private Statement statement;

    public Statement getStatement() {
        return statement;
    }

    public void setStatement(Statement statement) {
        this.statement = statement;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(statement);
    }

    @Override
    public OrderStatement clone() {
        OrderStatement orderStatement = (OrderStatement) super.clone();
        orderStatement.setStatement(clone(statement));
        return orderStatement;
    }

    /**
     * ORDER BY 的升序排序项。
     */
    public static class AscStatement extends Statement {
        private Statement statement;

        public AscStatement(Statement statement) {
            setStatement(statement);
        }

        public void setStatement(Statement statement) {
            this.statement = statement;
        }

        public Statement getSort() {
            return statement;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return true;
        }

        @Override
        public AscStatement clone() {
            AscStatement ascStatement = (AscStatement) super.clone();
            ascStatement.setStatement(clone(statement));
            return ascStatement;
        }
    }

    /**
     * ORDER BY 的降序排序项。
     */
    public static class DescStatement extends Statement {
        private Statement statement;

        public DescStatement(Statement statement) {
            setStatement(statement);
        }

        public void setStatement(Statement statement) {
            this.statement = statement;
        }

        public Statement getSort() {
            return statement;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return true;
        }

        @Override
        public DescStatement clone() {
            DescStatement descStatement = (DescStatement) super.clone();
            descStatement.setStatement(clone(statement));
            return descStatement;
        }
    }


}
