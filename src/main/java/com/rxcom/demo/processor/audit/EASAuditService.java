package com.rxcom.demo.processor.audit;

import com.rxcom.demo.model.AuditEntry;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class EASAuditService implements IAuditService {

    @Override
    public String generateAuditId() {
        return "AUDIT-" + UUID.randomUUID().toString();
    }

    @Override
    public void postAudit(AuditEntry entry) {
        // TODO: Integrate with real EAS (HTTP, JMS, Kafka, etc.)
        System.out.println("AUDIT [" + entry.getAuditType() + "] ID: " + entry.getAuditId());
        // In production, send to audit service
    }
}
