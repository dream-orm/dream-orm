package com.dream.flex.def;

import com.dream.antlr.smt.*;
import com.dream.util.exception.DreamRunTimeException;

import java.util.Arrays;

/**
 * Flex 窗口规格构造器。
 *
 * <p>用于声明窗口函数的 {@code PARTITION BY}、{@code ORDER BY} 以及
 * {@code ROWS}/{@code RANGE}/{@code GROUPS} frame。窗口函数本身仍定义在
 * {@link FunctionDef} 中，实例通过 {@link ColumnDef#over(WindowDef)} 绑定窗口规格。</p>
 */
public final class WindowDef {
    private final WindowSpecificationStatement statement;

    private WindowDef() {
        this(new WindowSpecificationStatement());
    }

    private WindowDef(WindowSpecificationStatement statement) {
        this.statement = statement;
    }

    /**
     * 创建空窗口规格，对应 {@code OVER()}。
     *
     * @return 空窗口规格
     */
    public static WindowDef spec() {
        return new WindowDef();
    }

    /**
     * 设置窗口分区字段，重复调用时以后一次声明为准。
     *
     * @param columns 分区字段
     * @return 当前窗口规格
     */
    public WindowDef partitionBy(ColumnDef... columns) {
        if (columns == null || columns.length == 0) {
            throw new DreamRunTimeException("窗口分区字段不能为空");
        }
        ListColumnStatement listColumnStatement = new ListColumnStatement(",");
        listColumnStatement.add(
                Arrays.stream(columns)
                        .map(ColumnDef::getStatement)
                        .toArray(Statement[]::new)
        );
        WindowSpecificationStatement.PartitionStatement partitionStatement =
                new WindowSpecificationStatement.PartitionStatement();
        partitionStatement.setStatement(listColumnStatement);
        statement.setPartitionStatement(partitionStatement);
        return this;
    }

    /**
     * 设置窗口排序项，重复调用时以后一次声明为准。
     *
     * @param sorts 排序项
     * @return 当前窗口规格
     */
    public WindowDef orderBy(SortDef... sorts) {
        if (sorts == null || sorts.length == 0) {
            throw new DreamRunTimeException("窗口排序项不能为空");
        }
        ListColumnStatement listColumnStatement = new ListColumnStatement(",");
        listColumnStatement.add(
                Arrays.stream(sorts)
                        .map(SortDef::getStatement)
                        .toArray(Statement[]::new)
        );
        OrderStatement orderStatement = new OrderStatement();
        orderStatement.setStatement(listColumnStatement);
        statement.setOrderStatement(orderStatement);
        return this;
    }

    /**
     * 声明单边界 {@code ROWS} frame。
     *
     * @param start frame 起始边界
     * @return 当前窗口规格
     */
    public WindowDef rows(Bound start) {
        return frame(WindowFrameStatement.Unit.ROWS, start, null);
    }

    /**
     * 声明双边界 {@code ROWS BETWEEN ... AND ...} frame。
     *
     * @param start frame 起始边界
     * @param end   frame 结束边界
     * @return 当前窗口规格
     */
    public WindowDef rowsBetween(Bound start, Bound end) {
        return frame(WindowFrameStatement.Unit.ROWS, start, end);
    }

    /**
     * 声明单边界 {@code RANGE} frame。
     *
     * @param start frame 起始边界
     * @return 当前窗口规格
     */
    public WindowDef range(Bound start) {
        return frame(WindowFrameStatement.Unit.RANGE, start, null);
    }

    /**
     * 声明双边界 {@code RANGE BETWEEN ... AND ...} frame。
     *
     * @param start frame 起始边界
     * @param end   frame 结束边界
     * @return 当前窗口规格
     */
    public WindowDef rangeBetween(Bound start, Bound end) {
        return frame(WindowFrameStatement.Unit.RANGE, start, end);
    }

    /**
     * 声明单边界 {@code GROUPS} frame。
     *
     * @param start frame 起始边界
     * @return 当前窗口规格
     */
    public WindowDef groups(Bound start) {
        return frame(WindowFrameStatement.Unit.GROUPS, start, null);
    }

    /**
     * 声明双边界 {@code GROUPS BETWEEN ... AND ...} frame。
     *
     * @param start frame 起始边界
     * @param end   frame 结束边界
     * @return 当前窗口规格
     */
    public WindowDef groupsBetween(Bound start, Bound end) {
        return frame(WindowFrameStatement.Unit.GROUPS, start, end);
    }

    /**
     * 返回底层窗口规格 AST。
     *
     * @return 窗口规格 AST
     */
    public WindowSpecificationStatement getStatement() {
        return statement;
    }

    private WindowDef frame(
            WindowFrameStatement.Unit unit,
            Bound start,
            Bound end
    ) {
        if (start == null) {
            throw new DreamRunTimeException("窗口 frame 起始边界不能为空");
        }
        if (end == null && (start.type == WindowBoundStatement.BoundType.UNBOUNDED_FOLLOWING
                || start.type == WindowBoundStatement.BoundType.FOLLOWING)) {
            throw new DreamRunTimeException("窗口 frame 起始边界不能为 FOLLOWING 或无界后置");
        }
        if (end != null && end.type == WindowBoundStatement.BoundType.UNBOUNDED_PRECEDING) {
            throw new DreamRunTimeException("窗口 frame 结束边界不能为无界前置");
        }
        WindowFrameStatement frameStatement = new WindowFrameStatement();
        frameStatement.setUnit(unit);
        frameStatement.setStart(start.statement);
        frameStatement.setEnd(end == null ? null : end.statement);
        statement.setFrameStatement(frameStatement);
        return this;
    }

    /**
     * 窗口 frame 边界。
     * 提供无界前后、当前行以及前后 N 行/值等标准 SQL 边界。
     */
    public static final class Bound {
        private final WindowBoundStatement.BoundType type;
        private final WindowBoundStatement statement;

        private Bound(
                WindowBoundStatement.BoundType type,
                Statement offset
        ) {
            this.type = type;
            this.statement = new WindowBoundStatement();
            this.statement.setType(type);
            this.statement.setOffset(offset);
        }

        /**
         * 创建 {@code UNBOUNDED PRECEDING} 边界。
         *
         * @return 窗口边界
         */
        public static Bound unboundedPreceding() {
            return new Bound(WindowBoundStatement.BoundType.UNBOUNDED_PRECEDING, null);
        }

        /**
         * 创建指定偏移量的 {@code PRECEDING} 边界。
         *
         * @param offset 偏移量
         * @return 窗口边界
         */
        public static Bound preceding(int offset) {
            requireNonNegative(offset);
            return new Bound(
                    WindowBoundStatement.BoundType.PRECEDING,
                    new SymbolStatement.LetterStatement(String.valueOf(offset))
            );
        }

        /**
         * 使用列表达式创建 {@code PRECEDING} 边界。
         *
         * @param offset 偏移表达式
         * @return 窗口边界
         */
        public static Bound preceding(ColumnDef offset) {
            if (offset == null) {
                throw new DreamRunTimeException("窗口 frame 偏移表达式不能为空");
            }
            return new Bound(WindowBoundStatement.BoundType.PRECEDING, offset.getStatement());
        }

        /**
         * 创建 {@code CURRENT ROW} 边界。
         *
         * @return 窗口边界
         */
        public static Bound currentRow() {
            return new Bound(WindowBoundStatement.BoundType.CURRENT_ROW, null);
        }

        /**
         * 创建指定偏移量的 {@code FOLLOWING} 边界。
         *
         * @param offset 偏移量
         * @return 窗口边界
         */
        public static Bound following(int offset) {
            requireNonNegative(offset);
            return new Bound(
                    WindowBoundStatement.BoundType.FOLLOWING,
                    new SymbolStatement.LetterStatement(String.valueOf(offset))
            );
        }

        /**
         * 使用列表达式创建 {@code FOLLOWING} 边界。
         *
         * @param offset 偏移表达式
         * @return 窗口边界
         */
        public static Bound following(ColumnDef offset) {
            if (offset == null) {
                throw new DreamRunTimeException("窗口 frame 偏移表达式不能为空");
            }
            return new Bound(WindowBoundStatement.BoundType.FOLLOWING, offset.getStatement());
        }

        /**
         * 创建 {@code UNBOUNDED FOLLOWING} 边界。
         *
         * @return 窗口边界
         */
        public static Bound unboundedFollowing() {
            return new Bound(WindowBoundStatement.BoundType.UNBOUNDED_FOLLOWING, null);
        }

        private static void requireNonNegative(int offset) {
            if (offset < 0) {
                throw new DreamRunTimeException("窗口 frame 偏移量不能小于 0");
            }
        }
    }
}
