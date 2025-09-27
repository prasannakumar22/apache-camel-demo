package com.apache_camel.apache_camel_demo.processor;

import com.apache_camel.apache_camel_demo.config.AuditType;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;

@Component
public class AuditProcessor{
    public void process(Exchange exchange, AuditType type) throws Exception {

    }
}
