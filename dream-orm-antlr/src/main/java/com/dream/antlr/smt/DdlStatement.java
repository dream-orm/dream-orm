package com.dream.antlr.smt;

import java.util.ArrayList;
import java.util.List;

/**
 * DDL 语句抽象树。
 *
 * <p>统一承载 CREATE/DROP/ALTER/RENAME/TRUNCATE TABLE、CREATE/DROP INDEX、
 * CREATE TABLE LIKE/AS SELECT/分区、CREATE/ALTER/DROP VIEW 以及基础
 * CREATE/ALTER/DROP DATABASE。列类型与列修饰使用结构化节点，DEFAULT、CHECK、
 * 生成列、函数索引、视图属性、分区维护、ALTER 表选项和 CTAS 查询复用 SQL AST，
 * 因此可以继续经过方言的标识符与表达式翻译。</p>
 */
public class DdlStatement extends Statement {
    private final Kind kind;
    private Statement name;
    private Statement targetTable;
    private Statement sourceTable;
    private Statement query;
    private boolean temporary;
    private boolean ifExists;
    private boolean ifNotExists;
    private boolean unique;
    private boolean replace;
    private String indexType;
    private String behavior;
    private String checkOption;
    private String viewAlgorithm;
    private String viewDefiner;
    private String viewSqlSecurity;
    private Partitioning partitioning;
    private List<Statement> names = new ArrayList<>();
    private List<Statement> viewColumns = new ArrayList<>();
    private List<ColumnDefinition> columns = new ArrayList<>();
    private List<TableConstraint> constraints = new ArrayList<>();
    private List<TableOption> tableOptions = new ArrayList<>();
    private List<AlterAction> alterActions = new ArrayList<>();
    private List<IndexColumn> indexColumns = new ArrayList<>();
    private List<RenameTable> renameTables = new ArrayList<>();

    public DdlStatement(Kind kind) {
        this.kind = kind;
    }

    private static List<IndexColumn> cloneIndexColumns(List<IndexColumn> source) {
        List<IndexColumn> result = new ArrayList<>();
        if (source != null) {
            for (IndexColumn item : source) {
                result.add(item.clone());
            }
        }
        return result;
    }

    public Kind getKind() {
        return kind;
    }

    public Statement getName() {
        return name;
    }

    public void setName(Statement name) {
        this.name = name;
    }

    public Statement getTargetTable() {
        return targetTable;
    }

    public void setTargetTable(Statement targetTable) {
        this.targetTable = targetTable;
    }

    public Statement getSourceTable() {
        return sourceTable;
    }

    public void setSourceTable(Statement sourceTable) {
        this.sourceTable = sourceTable;
    }

    public Statement getQuery() {
        return query;
    }

    public void setQuery(Statement query) {
        this.query = query;
    }

    public boolean isTemporary() {
        return temporary;
    }

    public void setTemporary(boolean temporary) {
        this.temporary = temporary;
    }

    public boolean isIfExists() {
        return ifExists;
    }

    public void setIfExists(boolean ifExists) {
        this.ifExists = ifExists;
    }

    public boolean isIfNotExists() {
        return ifNotExists;
    }

    public void setIfNotExists(boolean ifNotExists) {
        this.ifNotExists = ifNotExists;
    }

    public boolean isUnique() {
        return unique;
    }

    public void setUnique(boolean unique) {
        this.unique = unique;
    }

    public boolean isReplace() {
        return replace;
    }

    public void setReplace(boolean replace) {
        this.replace = replace;
    }

    public String getIndexType() {
        return indexType;
    }

    public void setIndexType(String indexType) {
        this.indexType = indexType;
    }

    public String getBehavior() {
        return behavior;
    }

    public void setBehavior(String behavior) {
        this.behavior = behavior;
    }

    public String getCheckOption() {
        return checkOption;
    }

    public void setCheckOption(String checkOption) {
        this.checkOption = checkOption;
    }

    public String getViewAlgorithm() {
        return viewAlgorithm;
    }

    public void setViewAlgorithm(String viewAlgorithm) {
        this.viewAlgorithm = viewAlgorithm;
    }

    public String getViewDefiner() {
        return viewDefiner;
    }

    public void setViewDefiner(String viewDefiner) {
        this.viewDefiner = viewDefiner;
    }

    public String getViewSqlSecurity() {
        return viewSqlSecurity;
    }

    public void setViewSqlSecurity(String viewSqlSecurity) {
        this.viewSqlSecurity = viewSqlSecurity;
    }

    public Partitioning getPartitioning() {
        return partitioning;
    }

    public void setPartitioning(Partitioning partitioning) {
        this.partitioning = partitioning;
    }

    public List<Statement> getNames() {
        return names;
    }

    public void setNames(List<Statement> names) {
        this.names = names == null ? new ArrayList<>() : names;
    }

    public List<Statement> getViewColumns() {
        return viewColumns;
    }

    public void setViewColumns(List<Statement> viewColumns) {
        this.viewColumns = viewColumns == null
                ? new ArrayList<>()
                : viewColumns;
    }

    public List<ColumnDefinition> getColumns() {
        return columns;
    }

    public void setColumns(List<ColumnDefinition> columns) {
        this.columns = columns == null ? new ArrayList<>() : columns;
    }

    public List<TableConstraint> getConstraints() {
        return constraints;
    }

    public void setConstraints(List<TableConstraint> constraints) {
        this.constraints = constraints == null ? new ArrayList<>() : constraints;
    }

    public List<TableOption> getTableOptions() {
        return tableOptions;
    }

    public void setTableOptions(List<TableOption> tableOptions) {
        this.tableOptions = tableOptions == null ? new ArrayList<>() : tableOptions;
    }

    public List<AlterAction> getAlterActions() {
        return alterActions;
    }

    public void setAlterActions(List<AlterAction> alterActions) {
        this.alterActions = alterActions == null ? new ArrayList<>() : alterActions;
    }

    public List<IndexColumn> getIndexColumns() {
        return indexColumns;
    }

    public void setIndexColumns(List<IndexColumn> indexColumns) {
        this.indexColumns = indexColumns == null ? new ArrayList<>() : indexColumns;
    }

    public List<RenameTable> getRenameTables() {
        return renameTables;
    }

    public void setRenameTables(List<RenameTable> renameTables) {
        this.renameTables = renameTables == null ? new ArrayList<>() : renameTables;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return false;
    }

    @Override
    public DdlStatement clone() {
        DdlStatement clone = (DdlStatement) super.clone();
        clone.name = clone(name);
        clone.targetTable = clone(targetTable);
        clone.sourceTable = clone(sourceTable);
        clone.query = clone(query);
        clone.names = new ArrayList<>();
        for (Statement item : names) {
            clone.names.add(clone(item));
        }
        clone.viewColumns = new ArrayList<>();
        for (Statement item : viewColumns) {
            clone.viewColumns.add(clone(item));
        }
        clone.columns = new ArrayList<>();
        for (ColumnDefinition column : columns) {
            clone.columns.add(column.clone());
        }
        clone.constraints = new ArrayList<>();
        for (TableConstraint constraint : constraints) {
            clone.constraints.add(constraint.clone());
        }
        clone.tableOptions = new ArrayList<>();
        for (TableOption option : tableOptions) {
            clone.tableOptions.add(option.clone());
        }
        clone.alterActions = new ArrayList<>();
        for (AlterAction action : alterActions) {
            clone.alterActions.add(action.clone());
        }
        clone.indexColumns = new ArrayList<>();
        for (IndexColumn indexColumn : indexColumns) {
            clone.indexColumns.add(indexColumn.clone());
        }
        clone.renameTables = new ArrayList<>();
        for (RenameTable renameTable : renameTables) {
            clone.renameTables.add(renameTable.clone());
        }
        clone.partitioning = partitioning == null
                ? null
                : partitioning.clone();
        return clone;
    }

    /**
     * DDL 语句种类。
     */
    public enum Kind {
        CREATE_DATABASE,
        DROP_DATABASE,
        CREATE_TABLE,
        ALTER_TABLE,
        DROP_TABLE,
        TRUNCATE_TABLE,
        CREATE_INDEX,
        DROP_INDEX,
        RENAME_TABLE,
        CREATE_VIEW,
        ALTER_VIEW,
        DROP_VIEW,
        ALTER_DATABASE
    }

    /**
     * 建表或新增列时的列定义。
     */
    public static class ColumnDefinition extends Statement {
        private Statement name;
        private TypeDefinition typeDefinition;
        private List<ColumnModifier> modifiers = new ArrayList<>();

        public ColumnDefinition(Statement name, TypeDefinition typeDefinition) {
            this.name = name;
            this.typeDefinition = typeDefinition;
        }

        public Statement getName() {
            return name;
        }

        public TypeDefinition getTypeDefinition() {
            return typeDefinition;
        }

        public List<ColumnModifier> getModifiers() {
            return modifiers;
        }

        public void addModifier(ColumnModifier modifier) {
            modifiers.add(modifier);
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(name);
        }

        @Override
        public ColumnDefinition clone() {
            ColumnDefinition clone = new ColumnDefinition(name.clone(), typeDefinition);
            clone.modifiers = new ArrayList<>();
            for (ColumnModifier modifier : modifiers) {
                clone.modifiers.add(modifier.clone());
            }
            return clone;
        }
    }

    /**
     * 列数据类型定义。
     *
     * <p>类型名与括号参数分开保存，例如 {@code DECIMAL(10,2)} 会保存为名称
     * {@code DECIMAL} 和参数 {@code (10,2)}，便于方言决定是否转换或丢弃参数。</p>
     */
    public static class TypeDefinition {
        private String name;
        private String arguments;

        public TypeDefinition(String name, String arguments) {
            this.name = name;
            this.arguments = arguments == null ? "" : arguments;
        }

        public static TypeDefinition parse(String definition) {
            String normalized = definition == null ? "" : definition.trim();
            int leftBrace = normalized.indexOf('(');
            if (leftBrace < 0) {
                return new TypeDefinition(normalized, "");
            }
            return new TypeDefinition(
                    normalized.substring(0, leftBrace).trim(),
                    normalized.substring(leftBrace)
            );
        }

        public String getName() {
            return name;
        }

        public String getArguments() {
            return arguments;
        }

        public String getDefinition() {
            return name + arguments;
        }
    }

    /**
     * 列修饰符。
     *
     * <p>简单关键字使用 {@link Type} 表达；默认值、CHECK、ON UPDATE 和生成列
     * 保存表达式 AST，因此可以继续参与目标方言的函数和标识符翻译。</p>
     */
    public static class ColumnModifier extends Statement {
        private final Type type;
        private Statement expression;
        private String value;
        private String storage;
        private Boolean checkEnforced;
        private ColumnReference reference;

        public ColumnModifier(Type type) {
            this.type = type;
        }

        public Type getType() {
            return type;
        }

        public Statement getExpression() {
            return expression;
        }

        public void setExpression(Statement expression) {
            this.expression = expression;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public String getStorage() {
            return storage;
        }

        public void setStorage(String storage) {
            this.storage = storage;
        }

        public Boolean getCheckEnforced() {
            return checkEnforced;
        }

        public void setCheckEnforced(Boolean checkEnforced) {
            this.checkEnforced = checkEnforced;
        }

        public ColumnReference getReference() {
            return reference;
        }

        public void setReference(ColumnReference reference) {
            this.reference = reference;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(expression);
        }

        @Override
        public ColumnModifier clone() {
            ColumnModifier clone = new ColumnModifier(type);
            clone.expression = expression == null ? null : expression.clone();
            clone.value = value;
            clone.storage = storage;
            clone.checkEnforced = checkEnforced;
            clone.reference = reference == null ? null : reference.clone();
            return clone;
        }

        /**
         * 列修饰符种类。
         */
        public enum Type {
            NULL,
            NOT_NULL,
            DEFAULT,
            AUTO_INCREMENT,
            PRIMARY_KEY,
            UNIQUE,
            COMMENT,
            COLLATE,
            CHARACTER_SET,
            ON_UPDATE,
            CHECK,
            REFERENCES,
            UNSIGNED,
            ZEROFILL,
            BINARY,
            GENERATED
        }
    }

    /**
     * 列级 REFERENCES 定义。
     */
    public static class ColumnReference {
        private Statement table;
        private List<IndexColumn> columns = new ArrayList<>();
        private String onDelete;
        private String onUpdate;

        public ColumnReference(Statement table, List<IndexColumn> columns) {
            this.table = table;
            this.columns = columns == null ? new ArrayList<>() : columns;
        }

        public Statement getTable() {
            return table;
        }

        public List<IndexColumn> getColumns() {
            return columns;
        }

        public String getOnDelete() {
            return onDelete;
        }

        public void setOnDelete(String onDelete) {
            this.onDelete = onDelete;
        }

        public String getOnUpdate() {
            return onUpdate;
        }

        public void setOnUpdate(String onUpdate) {
            this.onUpdate = onUpdate;
        }

        public ColumnReference clone() {
            ColumnReference clone = new ColumnReference(
                    table == null ? null : table.clone(),
                    cloneIndexColumns(columns)
            );
            clone.onDelete = onDelete;
            clone.onUpdate = onUpdate;
            return clone;
        }
    }

    /**
     * 表级约束或索引定义。
     */
    public static class TableConstraint extends Statement {
        private Type type;
        private Statement name;
        private List<IndexColumn> columns = new ArrayList<>();
        private Statement referenceTable;
        private List<IndexColumn> referenceColumns = new ArrayList<>();
        private String onDelete;
        private String onUpdate;
        private Statement checkExpression;
        private Boolean checkEnforced;
        private String indexType;
        private List<TableOption> options = new ArrayList<>();

        public TableConstraint(Type type) {
            this.type = type;
        }

        public Type getType() {
            return type;
        }

        public Statement getName() {
            return name;
        }

        public void setName(Statement name) {
            this.name = name;
        }

        public List<IndexColumn> getColumns() {
            return columns;
        }

        public void setColumns(List<IndexColumn> columns) {
            this.columns = columns == null ? new ArrayList<>() : columns;
        }

        public Statement getReferenceTable() {
            return referenceTable;
        }

        public void setReferenceTable(Statement referenceTable) {
            this.referenceTable = referenceTable;
        }

        public List<IndexColumn> getReferenceColumns() {
            return referenceColumns;
        }

        public void setReferenceColumns(List<IndexColumn> referenceColumns) {
            this.referenceColumns = referenceColumns == null ? new ArrayList<>() : referenceColumns;
        }

        public String getOnDelete() {
            return onDelete;
        }

        public void setOnDelete(String onDelete) {
            this.onDelete = onDelete;
        }

        public String getOnUpdate() {
            return onUpdate;
        }

        public void setOnUpdate(String onUpdate) {
            this.onUpdate = onUpdate;
        }

        public Statement getCheckExpression() {
            return checkExpression;
        }

        public void setCheckExpression(Statement checkExpression) {
            this.checkExpression = checkExpression;
        }

        public Boolean getCheckEnforced() {
            return checkEnforced;
        }

        public void setCheckEnforced(Boolean checkEnforced) {
            this.checkEnforced = checkEnforced;
        }

        public String getIndexType() {
            return indexType;
        }

        public void setIndexType(String indexType) {
            this.indexType = indexType;
        }

        public List<TableOption> getOptions() {
            return options;
        }

        public void setOptions(List<TableOption> options) {
            this.options = options == null ? new ArrayList<>() : options;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(
                    name,
                    referenceTable,
                    checkExpression
            );
        }

        @Override
        public TableConstraint clone() {
            TableConstraint clone = new TableConstraint(type);
            clone.name = name == null ? null : name.clone();
            clone.columns = cloneIndexColumns(columns);
            clone.referenceTable = referenceTable == null ? null : referenceTable.clone();
            clone.referenceColumns = cloneIndexColumns(referenceColumns);
            clone.onDelete = onDelete;
            clone.onUpdate = onUpdate;
            clone.checkExpression = checkExpression == null
                    ? null
                    : checkExpression.clone();
            clone.checkEnforced = checkEnforced;
            clone.indexType = indexType;
            clone.options = new ArrayList<>();
            for (TableOption option : options) {
                clone.options.add(option.clone());
            }
            return clone;
        }

        /**
         * 约束种类。
         */
        public enum Type {
            PRIMARY_KEY,
            UNIQUE,
            INDEX,
            FOREIGN_KEY,
            CHECK
        }
    }

    /**
     * 索引中的单个列项，可包含前缀长度和排序方向。
     */
    public static class IndexColumn {
        private Statement name;
        private Statement expression;
        private String length;
        private String direction;

        public IndexColumn(Statement name) {
            this.name = name;
        }

        public Statement getName() {
            return name;
        }

        public String getLength() {
            return length;
        }

        public void setLength(String length) {
            this.length = length;
        }

        public Statement getExpression() {
            return expression;
        }

        public void setExpression(Statement expression) {
            this.expression = expression;
        }

        public String getDirection() {
            return direction;
        }

        public void setDirection(String direction) {
            this.direction = direction;
        }

        public IndexColumn clone() {
            IndexColumn clone = new IndexColumn(
                    name == null ? null : name.clone()
            );
            clone.expression = expression == null ? null : expression.clone();
            clone.length = length;
            clone.direction = direction;
            return clone;
        }
    }

    /**
     * 表级或库级选项，例如 ENGINE、CHARSET、COMMENT。
     */
    public static class TableOption {
        private String name;
        private String value;

        public TableOption(String name, String value) {
            this.name = name;
            this.value = value;
        }

        public String getName() {
            return name;
        }

        public String getValue() {
            return value;
        }

        public TableOption clone() {
            return new TableOption(name, value);
        }
    }

    /**
     * ALTER TABLE 动作。
     */
    public static class AlterAction extends Statement {
        private Type type;
        private Statement name;
        private Statement newName;
        private ColumnDefinition column;
        private TableConstraint constraint;
        private Statement defaultValue;
        private ColumnPosition position;
        private List<Statement> names;
        private List<PartitionDefinition> partitions;
        private String visibility;
        private String characterSet;
        private String collation;

        public AlterAction(Type type) {
            this.type = type;
        }

        public Type getType() {
            return type;
        }

        public Statement getName() {
            return name;
        }

        public void setName(Statement name) {
            this.name = name;
        }

        public Statement getNewName() {
            return newName;
        }

        public void setNewName(Statement newName) {
            this.newName = newName;
        }

        public ColumnDefinition getColumn() {
            return column;
        }

        public void setColumn(ColumnDefinition column) {
            this.column = column;
        }

        public TableConstraint getConstraint() {
            return constraint;
        }

        public void setConstraint(TableConstraint constraint) {
            this.constraint = constraint;
        }

        public ColumnPosition getPosition() {
            return position;
        }

        public void setPosition(ColumnPosition position) {
            this.position = position;
        }

        public Statement getDefaultValue() {
            return defaultValue;
        }

        public void setDefaultValue(Statement defaultValue) {
            this.defaultValue = defaultValue;
        }

        public List<Statement> getNames() {
            return names;
        }

        public void setNames(List<Statement> names) {
            this.names = names == null ? new ArrayList<>() : names;
        }

        public List<PartitionDefinition> getPartitions() {
            return partitions;
        }

        public void setPartitions(List<PartitionDefinition> partitions) {
            this.partitions = partitions == null
                    ? new ArrayList<>()
                    : partitions;
        }

        public String getVisibility() {
            return visibility;
        }

        public void setVisibility(String visibility) {
            this.visibility = visibility;
        }

        public String getCharacterSet() {
            return characterSet;
        }

        public void setCharacterSet(String characterSet) {
            this.characterSet = characterSet;
        }

        public String getCollation() {
            return collation;
        }

        public void setCollation(String collation) {
            this.collation = collation;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(
                    name,
                    newName,
                    column,
                    constraint,
                    defaultValue,
                    position
            );
        }

        @Override
        public AlterAction clone() {
            AlterAction clone = new AlterAction(type);
            clone.name = name == null ? null : name.clone();
            clone.newName = newName == null ? null : newName.clone();
            clone.column = column == null ? null : column.clone();
            clone.constraint = constraint == null ? null : constraint.clone();
            clone.defaultValue = defaultValue == null ? null : defaultValue.clone();
            clone.position = position == null ? null : position.clone();
            clone.names = new ArrayList<>();
            if (names != null) {
                for (Statement item : names) {
                    clone.names.add(item.clone());
                }
            }
            clone.partitions = new ArrayList<>();
            if (partitions != null) {
                for (PartitionDefinition partition : partitions) {
                    clone.partitions.add(partition.clone());
                }
            }
            clone.visibility = visibility;
            clone.characterSet = characterSet;
            clone.collation = collation;
            return clone;
        }

        /**
         * ALTER TABLE 动作种类。
         */
        public enum Type {
            ADD_COLUMN,
            DROP_COLUMN,
            MODIFY_COLUMN,
            CHANGE_COLUMN,
            RENAME_COLUMN,
            RENAME_TABLE,
            ADD_CONSTRAINT,
            DROP_CONSTRAINT,
            DROP_INDEX,
            DROP_PRIMARY_KEY,
            DROP_FOREIGN_KEY,
            RENAME_INDEX,
            ALTER_SET_DEFAULT,
            ALTER_DROP_DEFAULT,
            ALTER_INDEX_VISIBILITY,
            CONVERT_CHARSET,
            ADD_PARTITION,
            DROP_PARTITION,
            REORGANIZE_PARTITION,
            TRUNCATE_PARTITION
        }
    }

    /**
     * ALTER TABLE ADD/MODIFY/CHANGE COLUMN 的列位置。
     */
    public static class ColumnPosition extends Statement {
        private final boolean first;
        private final Statement column;

        private ColumnPosition(boolean first, Statement column) {
            this.first = first;
            this.column = column;
        }

        public static ColumnPosition first() {
            return new ColumnPosition(true, null);
        }

        public static ColumnPosition after(Statement column) {
            return new ColumnPosition(false, column);
        }

        public boolean isFirst() {
            return first;
        }

        public Statement getColumn() {
            return column;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(column);
        }

        @Override
        public ColumnPosition clone() {
            return new ColumnPosition(
                    first,
                    column == null ? null : column.clone()
            );
        }
    }

    /**
     * RENAME TABLE 中的一组旧表名与新表名。
     */
    public static class RenameTable {
        private final Statement oldName;
        private final Statement newName;

        public RenameTable(Statement oldName, Statement newName) {
            this.oldName = oldName;
            this.newName = newName;
        }

        public Statement getOldName() {
            return oldName;
        }

        public Statement getNewName() {
            return newName;
        }

        public RenameTable clone() {
            return new RenameTable(oldName.clone(), newName.clone());
        }
    }

    /**
     * MySQL CREATE TABLE 分区定义。
     */
    public static class Partitioning {
        private String type;
        private Statement expression;
        private String partitions;
        private List<PartitionDefinition> definitions = new ArrayList<>();

        public Partitioning(
                String type,
                Statement expression,
                String partitions
        ) {
            this.type = type;
            this.expression = expression;
            this.partitions = partitions;
        }

        public String getType() {
            return type;
        }

        public Statement getExpression() {
            return expression;
        }

        public String getPartitions() {
            return partitions;
        }

        public List<PartitionDefinition> getDefinitions() {
            return definitions;
        }

        public void setDefinitions(
                List<PartitionDefinition> definitions
        ) {
            this.definitions = definitions == null
                    ? new ArrayList<>()
                    : definitions;
        }

        public Partitioning clone() {
            Partitioning clone = new Partitioning(
                    type,
                    expression == null ? null : expression.clone(),
                    partitions
            );
            clone.definitions = new ArrayList<>();
            for (PartitionDefinition definition : definitions) {
                clone.definitions.add(definition.clone());
            }
            return clone;
        }
    }

    /**
     * 分区范围或集合定义。
     */
    public static class PartitionDefinition {
        private Statement name;
        private String clauseType;
        private boolean maxValue;
        private List<Statement> values = new ArrayList<>();

        public PartitionDefinition(Statement name, String clauseType) {
            this.name = name;
            this.clauseType = clauseType;
        }

        public Statement getName() {
            return name;
        }

        public String getClauseType() {
            return clauseType;
        }

        public boolean isMaxValue() {
            return maxValue;
        }

        public void setMaxValue(boolean maxValue) {
            this.maxValue = maxValue;
        }

        public List<Statement> getValues() {
            return values;
        }

        public void setValues(List<Statement> values) {
            this.values = values == null ? new ArrayList<>() : values;
        }

        public PartitionDefinition clone() {
            PartitionDefinition clone = new PartitionDefinition(
                    name.clone(),
                    clauseType
            );
            clone.maxValue = maxValue;
            for (Statement value : values) {
                clone.values.add(value.clone());
            }
            return clone;
        }
    }
}
