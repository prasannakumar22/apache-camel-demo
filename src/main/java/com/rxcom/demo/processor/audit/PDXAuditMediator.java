package com.rxcom.demo.processor.audit;

import com.rxcom.demo.model.AuditEntry;
import com.rxcom.demo.model.AuditSite;
import com.rxcom.demo.model.AuditType;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import javax.xml.parsers.DocumentBuilder;

public class PDXAuditMediator implements Processor {
    private static final String RXCOM_SECURITY_CHAIN_KEY = "RXCOM_SECURITY_CHAIN_KEY";
    private static final String RXCOM_SECURITY_CLIENT_KEY = "RXCOM_SECURITY_CLIENT_KEY";
    private static final String AUDIT_SITE_REQUEST_OPERATION = "AUDIT_SITE_REQUEST_OPERATION";

    private final IAuditService auditService;
    private final String applicationId;
    private final String sourceService;
    private final String sourceAction;
    private final String destinationService;
    private final String destinationAction;
    private final String destinationURL;
    private final String terminalId;
    private final boolean saveTransportHeaders;
    private final boolean saveSynapseProperties;
    private final boolean critical;
    private final boolean logPayload;
    private final AuditType auditType;

    public PDXAuditMediator(IAuditService auditService,
                            String applicationId,
                            String sourceService,
                            String sourceAction,
                            String destinationService,
                            String destinationAction,
                            String destinationURL,
                            String terminalId,
                            boolean saveTransportHeaders,
                            boolean saveSynapseProperties,
                            boolean critical,
                            boolean logPayload,
                            AuditType auditType) {
        this.auditService = auditService;
        this.applicationId = applicationId;
        this.sourceService = sourceService;
        this.sourceAction = sourceAction;
        this.destinationService = destinationService;
        this.destinationAction = destinationAction;
        this.destinationURL = destinationURL;
        this.terminalId = terminalId;
        this.saveTransportHeaders = saveTransportHeaders;
        this.saveSynapseProperties = saveSynapseProperties;
        this.critical = critical;
        this.logPayload = logPayload;
        this.auditType = auditType;
    }

    @Override
    public void process(Exchange exchange) {
        // Get security info
        String chainId = exchange.getProperty(RXCOM_SECURITY_CHAIN_KEY, String.class);
        String clientId = exchange.getProperty(RXCOM_SECURITY_CLIENT_KEY, String.class);
        if (chainId == null || clientId == null) {
            throw new IllegalStateException("Security info missing. Run RxComSecurityMediator first.");
        }

        // Get audit ID
        String auditId = exchange.getProperty("PDX-AUDIT-ID", String.class);
        if (auditId == null) return;

        // Get operation
        String operation = exchange.getProperty(AUDIT_SITE_REQUEST_OPERATION, String.class);
        if (operation == null) {
            operation = getOperation(exchange);
            exchange.setProperty(AUDIT_SITE_REQUEST_OPERATION, operation);
        }

        // Build AuditSite
        AuditSite site = new AuditSite(
                applicationId,
                sourceService, sourceAction,
                destinationService, destinationAction,
                destinationURL, operation
        );

        // Build entry
        AuditEntry entry = new AuditEntry(auditId, auditType, site)
                .withCustomer(chainId, clientId, terminalId)
                .setCritical(critical)
                .withPayload(getPayload(exchange));

        // Add optional info
        if (saveSynapseProperties) {
            exchange.getProperties().forEach((k, v) ->
                    entry.withProperty(k.toString(), v == null ? null : v.toString()));
        }
        if (saveTransportHeaders) {
            exchange.getIn().getHeaders().forEach((k, v) ->
                    entry.withProperty(k.toString(), v == null ? null : v.toString()));
        }

        // Post audit
        auditService.postAudit(entry);
    }

    private String getOperation(Exchange exchange) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new StringReader(
                    exchange.getIn().getBody(String.class)
            )));
            return doc.getDocumentElement().getFirstChild().getLocalName();
        } catch (Exception e) {
            return "unknown";
        }
    }

    private String getPayload(Exchange exchange) {
        if (logPayload) {
            // Return first child of body
            try {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                DocumentBuilder builder = factory.newDocumentBuilder();
                Document doc = builder.parse(new InputSource(new StringReader(
                        exchange.getIn().getBody(String.class)
                )));
                if (doc.getDocumentElement().hasChildNodes()) {
                    return doc.getDocumentElement().getFirstChild().getTextContent();
                }
            } catch (Exception e) {
                // fallback
            }
        }
        return exchange.getIn().getBody(String.class);
    }
}