package com.apache_camel.apache_camel_demo.processor;

import com.apache_camel.apache_camel_demo.config.ApiProperties;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CustomLoggingProcessor implements Processor {

    private ApiProperties apiProperties;
    public CustomLoggingProcessor(ApiProperties apiProperties){
        this.apiProperties = apiProperties;
    }
    private static final Logger log = LoggerFactory.getLogger(CustomLoggingProcessor.class);

    @Override
    public void process(Exchange exchange) throws Exception {
        if (apiProperties.getLogging().isEnabled()) {
            log.info("Processing request for API: {}", exchange.getExchangeId());
        }
    }
}
