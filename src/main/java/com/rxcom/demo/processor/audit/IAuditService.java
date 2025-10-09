package com.rxcom.demo.processor.audit;

import com.rxcom.demo.model.AuditEntry;

public interface IAuditService {

    /**
     * Generates a unique audit ID (e.g., UUID)
     */
    String generateAuditId();

    /**
     * Posts audit entry to EAS (Enterprise Audit Service)
     * @param entry the audit entry to log
     */
    void postAudit(AuditEntry entry);
}
