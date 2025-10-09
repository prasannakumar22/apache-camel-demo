package com.rxcom.demo.processor.audit;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

public class PDXAuditIdMediator implements Processor {
    private static final String PDX_AUDIT_ID_HEADER = "PDX-AUDIT-ID";
    private final IAuditService auditService;

    public PDXAuditIdMediator(IAuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public void process(Exchange exchange) {
        String auditId = exchange.getProperty(PDX_AUDIT_ID_HEADER, String.class);
        if (auditId == null) {
            auditId = exchange.getIn().getHeader(PDX_AUDIT_ID_HEADER, String.class);
        }
        if (auditId == null) {
            auditId = auditService.generateAuditId();
        }
        exchange.setProperty(PDX_AUDIT_ID_HEADER, auditId);
        exchange.getIn().setHeader(PDX_AUDIT_ID_HEADER, auditId);
    }
}
