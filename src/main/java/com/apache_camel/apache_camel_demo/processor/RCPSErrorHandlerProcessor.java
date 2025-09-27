package com.apache_camel.apache_camel_demo.processor;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;

@Component
public class RCPSErrorHandlerProcessor implements Processor {
    @Override
    public void process(Exchange exchange) {
        // Set error info as HEADERS (XSLT reads headers as params)
        exchange.getIn().setHeader("errorCode", exchange.getProperty("ERROR_CODE", "500", String.class));
        exchange.getIn().setHeader("errorMessage", exchange.getProperty("ERROR_MESSAGE", "Unknown error",String.class));
        exchange.getIn().setHeader("errorDetail", exchange.getProperty("ERROR_DETAIL", "",String.class));
        exchange.getIn().setHeader("statusCode", exchange.getProperty("STATUS_CODE", "500",String.class));

        // Optional: set STATUS_CODE as exchange property for HTTP code
        exchange.setProperty("STATUS_CODE", exchange.getProperty("STATUS_CODE", "500", String.class));
    }
}
