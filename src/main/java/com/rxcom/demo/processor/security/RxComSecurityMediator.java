package com.rxcom.demo.processor.security;

import org.apache.camel.Exchange;
import org.springframework.stereotype.Service;

@Service
public class RxComSecurityMediator {
    public void process(Exchange exchange) {
        // Your security logic (certs, tokens, etc.)
        // On failure:
        // exchange.setProperty("PDX_SOAP_FAULT_SIGNAL", true);
        // exchange.setProperty("PDX_SOAP_FAULT_REASON", "Security failed");
    }
}
