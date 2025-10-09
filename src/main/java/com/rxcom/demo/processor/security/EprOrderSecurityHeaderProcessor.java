package com.rxcom.demo.processor.security;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class EprOrderSecurityHeaderProcessor implements Processor {
    @Autowired
    private RxComSecurityMediator securityMediator;

    @Override
    public void process(Exchange exchange) {
        // Mimic WSO2 sequence
        securityMediator.process(exchange); // sets PDX_SOAP_FAULT_SIGNAL if failed
    }
}
