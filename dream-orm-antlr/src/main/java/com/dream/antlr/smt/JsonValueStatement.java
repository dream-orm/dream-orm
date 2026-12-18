package com.dream.antlr.smt;

/**
 * MySQL JSON_VALUE(json_doc, path [RETURNING type] [on_empty] [on_error])。
 */
public class JsonValueStatement extends Statement {
    private Statement source;
    private Statement path;
    private String returnType;
    private Statement returnTypeParams;
    private String returnTypeSuffix;
    private JsonTableStatement.OnClauseStatement onEmpty;
    private JsonTableStatement.OnClauseStatement onError;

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

    public String getReturnType() {
        return returnType;
    }

    public void setReturnType(String returnType) {
        this.returnType = returnType;
    }

    public Statement getReturnTypeParams() {
        return returnTypeParams;
    }

    public void setReturnTypeParams(Statement returnTypeParams) {
        this.returnTypeParams = returnTypeParams;
    }

    public String getReturnTypeSuffix() {
        return returnTypeSuffix;
    }

    public void setReturnTypeSuffix(String returnTypeSuffix) {
        this.returnTypeSuffix = returnTypeSuffix;
    }

    public JsonTableStatement.OnClauseStatement getOnEmpty() {
        return onEmpty;
    }

    public void setOnEmpty(JsonTableStatement.OnClauseStatement onEmpty) {
        this.onEmpty = onEmpty;
    }

    public JsonTableStatement.OnClauseStatement getOnError() {
        return onError;
    }

    public void setOnError(JsonTableStatement.OnClauseStatement onError) {
        this.onError = onError;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(
                source,
                path,
                returnTypeParams,
                onEmpty,
                onError
        );
    }

    @Override
    public JsonValueStatement clone() {
        JsonValueStatement jsonValueStatement =
                (JsonValueStatement) super.clone();
        jsonValueStatement.setSource(clone(source));
        jsonValueStatement.setPath(clone(path));
        jsonValueStatement.setReturnType(returnType);
        jsonValueStatement.setReturnTypeParams(clone(returnTypeParams));
        jsonValueStatement.setReturnTypeSuffix(returnTypeSuffix);
        jsonValueStatement.setOnEmpty(
                (JsonTableStatement.OnClauseStatement) clone(onEmpty)
        );
        jsonValueStatement.setOnError(
                (JsonTableStatement.OnClauseStatement) clone(onError)
        );
        return jsonValueStatement;
    }
}
