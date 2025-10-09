package com.rxcom.demo.processor.audit;

import com.rxcom.demo.model.AuditType;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;

@Component
public class AuditMediatorFactory {
    private final IAuditService auditService;

    public AuditMediatorFactory(IAuditService auditService) {
        this.auditService = auditService;
    }

    public Processor createAuditIdMediator() {
        return new PDXAuditIdMediator(auditService);
    }

    public Processor createRequestMediator(String version) {
        return new PDXAuditMediator(
                auditService,
                "rxcomws",
                "springboot", "proxy",
                "rxcompatientws", "service",
                getEndpointUrl(version),
                "0",
                true, // saveTransportHeaders
                true, // saveSynapseProperties
                true, // critical
                true, // logPayload
                AuditType.REQUEST
        );
    }

    public Processor createResponseMediator(String version) {
        return new PDXAuditMediator(
                auditService,
                "rxcomws",
                "springboot", "proxy",
                "rxcompatientws", "service",
                getEndpointUrl(version),
                "0",
                true,
                true,
                true,
                true,
                AuditType.RESPONSE
        );
    }

    private String getEndpointUrl(String version) {
        // In real app, get from config: rxcomConfig.getVersions().get(version).getEndpointUrl()
        return "https://backend.example.com/rxcom/" + version;
    }
}
