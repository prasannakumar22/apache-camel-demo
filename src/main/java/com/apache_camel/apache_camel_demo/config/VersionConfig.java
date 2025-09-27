package com.apache_camel.apache_camel_demo.config;

import java.util.Map;

public class VersionConfig {

    // We support multiple operations: query, select, update, etc.
    private OperationConfig query;
    private OperationConfig select;
    // Add more as needed: private OperationConfig update;

    // Transformer paths
    private String queryReqTransformer;
    private String queryRespTransformer;
    private String selectReqTransformer;
    private String selectRespTransformer;
    // ... others

    // Getters and Setters
    public OperationConfig getQuery() {
        return query;
    }

    public void setQuery(OperationConfig query) {
        this.query = query;
    }

    public OperationConfig getSelect() {
        return select;
    }

    public void setSelect(OperationConfig select) {
        this.select = select;
    }

    public String getQueryReqTransformer() {
        return queryReqTransformer;
    }

    public void setQueryReqTransformer(String queryReqTransformer) {
        this.queryReqTransformer = queryReqTransformer;
    }

    public String getQueryRespTransformer() {
        return queryRespTransformer;
    }

    public void setQueryRespTransformer(String queryRespTransformer) {
        this.queryRespTransformer = queryRespTransformer;
    }

    public String getSelectReqTransformer() {
        return selectReqTransformer;
    }

    public void setSelectReqTransformer(String selectReqTransformer) {
        this.selectReqTransformer = selectReqTransformer;
    }

    public String getSelectRespTransformer() {
        return selectRespTransformer;
    }

    public void setSelectRespTransformer(String selectRespTransformer) {
        this.selectRespTransformer = selectRespTransformer;
    }
}
