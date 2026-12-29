package com.dream.antlr.smt;

/**
 * MySQL JSON_TABLE 表函数。
 */
public class JsonTableStatement extends Statement {
    private Statement source;
    private Statement path;
    private Statement columns;

    public Statement getSource() {
        return source;
    }

    public void setSource(Statement source) {
        this.source = source;
    }

    public Statement getPath() {
        return path;
    }

    public void setPath(Statement path) {
        this.path = path;
    }

    public Statement getColumns() {
        return columns;
    }

    public void setColumns(Statement columns) {
        this.columns = columns;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(source, path, columns);
    }

    @Override
    public JsonTableStatement clone() {
        JsonTableStatement jsonTableStatement = (JsonTableStatement) super.clone();
        jsonTableStatement.setSource(clone(source));
        jsonTableStatement.setPath(clone(path));
        jsonTableStatement.setColumns(clone(columns));
        return jsonTableStatement;
    }

    /**
     * JSON_TABLE 列定义 AST。
     * 保存普通列或 NESTED PATH 的列名、类型参数、字符集、路径及 ON EMPTY/ERROR 规则。
     */
    public static class ColumnStatement extends Statement {
        private boolean nested;
        private Statement name;
        private String typeName;
        private Statement typeParams;
        private String typeSuffix;
        private Statement characterSet;
        private Statement collation;
        private boolean exists;
        private Statement path;
        private Statement columns;
        private OnClauseStatement onEmpty;
        private OnClauseStatement onError;

        public boolean isNested() {
            return nested;
        }

        public void setNested(boolean nested) {
            this.nested = nested;
        }

        public Statement getName() {
            return name;
        }

        public void setName(Statement name) {
            this.name = name;
        }

        public String getTypeName() {
            return typeName;
        }

        public void setTypeName(String typeName) {
            this.typeName = typeName;
        }

        public Statement getTypeParams() {
            return typeParams;
        }

        public void setTypeParams(Statement typeParams) {
            this.typeParams = typeParams;
        }

        public String getTypeSuffix() {
            return typeSuffix;
        }

        public void setTypeSuffix(String typeSuffix) {
            this.typeSuffix = typeSuffix;
        }

        public Statement getCharacterSet() {
            return characterSet;
        }

        public void setCharacterSet(Statement characterSet) {
            this.characterSet = characterSet;
        }

        public Statement getCollation() {
            return collation;
        }

        public void setCollation(Statement collation) {
            this.collation = collation;
        }

        public boolean isExists() {
            return exists;
        }

        public void setExists(boolean exists) {
            this.exists = exists;
        }

        public Statement getPath() {
            return path;
        }

        public void setPath(Statement path) {
            this.path = path;
        }

        public Statement getColumns() {
            return columns;
        }

        public void setColumns(Statement columns) {
            this.columns = columns;
        }

        public OnClauseStatement getOnEmpty() {
            return onEmpty;
        }

        public void setOnEmpty(OnClauseStatement onEmpty) {
            this.onEmpty = onEmpty;
        }

        public OnClauseStatement getOnError() {
            return onError;
        }

        public void setOnError(OnClauseStatement onError) {
            this.onError = onError;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(
                    name,
                    typeParams,
                    characterSet,
                    collation,
                    path,
                    columns,
                    onEmpty,
                    onError
            );
        }

        @Override
        public ColumnStatement clone() {
            ColumnStatement columnStatement = (ColumnStatement) super.clone();
            columnStatement.setNested(nested);
            columnStatement.setName(clone(name));
            columnStatement.setTypeName(typeName);
            columnStatement.setTypeParams(clone(typeParams));
            columnStatement.setTypeSuffix(typeSuffix);
            columnStatement.setCharacterSet(clone(characterSet));
            columnStatement.setCollation(clone(collation));
            columnStatement.setExists(exists);
            columnStatement.setPath(clone(path));
            columnStatement.setColumns(clone(columns));
            columnStatement.setOnEmpty((OnClauseStatement) clone(onEmpty));
            columnStatement.setOnError((OnClauseStatement) clone(onError));
            return columnStatement;
        }
    }

    /**
     * JSON_TABLE 的 ON EMPTY/ON ERROR 行为 AST。
     * 由事件类型、处理模式和可选默认值组成。
     */
    public static class OnClauseStatement extends Statement {
        private Event event;
        private Mode mode;
        private Statement value;

        public Event getEvent() {
            return event;
        }

        public void setEvent(Event event) {
            this.event = event;
        }

        public Mode getMode() {
            return mode;
        }

        public void setMode(Mode mode) {
            this.mode = mode;
        }

        public Statement getValue() {
            return value;
        }

        public void setValue(Statement value) {
            this.value = value;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(value);
        }

        @Override
        public OnClauseStatement clone() {
            OnClauseStatement onClauseStatement =
                    (OnClauseStatement) super.clone();
            onClauseStatement.setEvent(event);
            onClauseStatement.setMode(mode);
            onClauseStatement.setValue(clone(value));
            return onClauseStatement;
        }

        /**
         * ON 子句处理的事件类型：空值或解析错误。
         */
        public enum Event {
            EMPTY,
            ERROR
        }

        /**
         * ON 子句的处理方式：返回 NULL、采用默认值或抛出错误。
         */
        public enum Mode {
            NULL,
            DEFAULT,
            ERROR
        }
    }
}
