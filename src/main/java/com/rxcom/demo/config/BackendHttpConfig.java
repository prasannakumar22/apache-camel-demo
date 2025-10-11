package com.rxcom.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "rxcomws.backend.http")
public class BackendHttpConfig {

    // --- Generic HTTP Client Settings ---
    private int connectTimeoutMs = 10000; // Default connect timeout
    private int connectionRequestTimeoutMs = 10000; // Default connection request timeout
    private int socketTimeoutMs = 30000; // Default socket timeout (used as fallback if version-specific is not set)
    private boolean throwExceptionOnFailure = false; // Whether to throw an exception on HTTP errors (4xx, 5xx)
    private boolean transferExceptionOnFailure = false; // Whether to transfer the exception to the next route
    private String httpMethod = "POST"; // Default HTTP method
    private int maxTotalConnections = 200; // Example: Max total connections for the client
    private int defaultMaxPerRoute = 20; // Example: Max connections per route

    // Getters and Setters
    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getConnectionRequestTimeoutMs() {
        return connectionRequestTimeoutMs;
    }

    public void setConnectionRequestTimeoutMs(int connectionRequestTimeoutMs) {
        this.connectionRequestTimeoutMs = connectionRequestTimeoutMs;
    }

    public int getSocketTimeoutMs() {
        return socketTimeoutMs;
    }

    public void setSocketTimeoutMs(int socketTimeoutMs) {
        this.socketTimeoutMs = socketTimeoutMs;
    }

    public boolean isThrowExceptionOnFailure() {
        return throwExceptionOnFailure;
    }

    public void setThrowExceptionOnFailure(boolean throwExceptionOnFailure) {
        this.throwExceptionOnFailure = throwExceptionOnFailure;
    }

    public boolean isTransferExceptionOnFailure() {
        return transferExceptionOnFailure;
    }

    public void setTransferExceptionOnFailure(boolean transferExceptionOnFailure) {
        this.transferExceptionOnFailure = transferExceptionOnFailure;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
    }

    public int getMaxTotalConnections() {
        return maxTotalConnections;
    }

    public void setMaxTotalConnections(int maxTotalConnections) {
        this.maxTotalConnections = maxTotalConnections;
    }

    public int getDefaultMaxPerRoute() {
        return defaultMaxPerRoute;
    }

    public void setDefaultMaxPerRoute(int defaultMaxPerRoute) {
        this.defaultMaxPerRoute = defaultMaxPerRoute;
    }
}
