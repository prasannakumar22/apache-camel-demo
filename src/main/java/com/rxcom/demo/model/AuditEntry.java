package com.rxcom.demo.model;

import java.util.HashMap;
import java.util.Map;

public class AuditEntry {
    private final String auditId;
    private final AuditType auditType;
    private final AuditSite auditSite;
    private String chainId, clientId, terminalId;
    private boolean critical;
    private String payload;
    private final Map<String, String> properties = new HashMap<>();
    private Exception exception;
    private long sequence;
    private String host;

    public AuditEntry(String auditId, AuditType auditType, AuditSite auditSite) {
        this.auditId = auditId;
        this.auditType = auditType;
        this.auditSite = auditSite;
    }

    public AuditEntry withCustomer(String chainId, String clientId, String terminalId) {
        this.chainId = chainId;
        this.clientId = clientId;
        this.terminalId = terminalId;
        return this;
    }

    public AuditEntry setCritical(boolean critical) {
        this.critical = critical;
        return this;
    }

    public AuditEntry withPayload(String payload) {
        this.payload = payload;
        return this;
    }

    public AuditEntry withProperty(String key, String value) {
        if (key != null) {
            this.properties.put(key, value);
        }
        return this;
    }

    public AuditEntry withException(Exception ex) {
        this.exception = ex;
        return this;
    }

    public void setSequence(long sequence) { this.sequence = sequence; }
    public void setHost(String host) { this.host = host; }

    // Getters
    public String getAuditId() { return auditId; }
    public AuditType getAuditType() { return auditType; }
    public AuditSite getAuditSite() { return auditSite; }
    public String getChainId() { return chainId; }
    public String getClientId() { return clientId; }
    public String getTerminalId() { return terminalId; }
    public boolean isCritical() { return critical; }
    public String getPayload() { return payload; }
    public Map<String, String> getProperties() { return properties; }
    public Exception getException() { return exception; }
    public long getSequence() { return sequence; }
    public String getHost() { return host; }
}
