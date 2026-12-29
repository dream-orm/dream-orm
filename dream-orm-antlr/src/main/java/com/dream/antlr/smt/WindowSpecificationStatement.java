package com.dream.antlr.smt;

/**
 * 窗口定义内容：[基础窗口] [PARTITION BY ...] [ORDER BY ...] [窗口帧]。
 */
public class WindowSpecificationStatement extends Statement {
    private Statement baseWindowName;
    private Statement partitionStatement;
    private Statement orderStatement;
    private Statement frameStatement;

    public Statement getBaseWindowName() {
        return baseWindowName;
    }

    public void setBaseWindowName(Statement baseWindowName) {
        this.baseWindowName = baseWindowName;
    }

    public Statement getPartitionStatement() {
        return partitionStatement;
    }

    public void setPartitionStatement(Statement partitionStatement) {
        this.partitionStatement = partitionStatement;
    }

    public Statement getOrderStatement() {
        return orderStatement;
    }

    public void setOrderStatement(Statement orderStatement) {
        this.orderStatement = orderStatement;
    }

    public Statement getFrameStatement() {
        return frameStatement;
    }

    public void setFrameStatement(Statement frameStatement) {
        this.frameStatement = frameStatement;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(
                baseWindowName,
                partitionStatement,
                orderStatement,
                frameStatement
        );
    }

    @Override
    public WindowSpecificationStatement clone() {
        WindowSpecificationStatement specificationStatement =
                (WindowSpecificationStatement) super.clone();
        specificationStatement.setBaseWindowName(clone(baseWindowName));
        specificationStatement.setPartitionStatement(clone(partitionStatement));
        specificationStatement.setOrderStatement(clone(orderStatement));
        specificationStatement.setFrameStatement(clone(frameStatement));
        return specificationStatement;
    }

    /**
     * 窗口 PARTITION BY 子句 AST。
     * 保存分区表达式并在渲染时输出 PARTITION BY 前缀。
     */
    public static class PartitionStatement extends Statement {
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
        public PartitionStatement clone() {
            PartitionStatement partitionStatement =
                    (PartitionStatement) super.clone();
            partitionStatement.setStatement(clone(statement));
            return partitionStatement;
        }
    }
}
