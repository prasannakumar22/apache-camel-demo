package com.apache_camel.apache_camel_demo.processor;

import com.apache_camel.apache_camel_demo.config.ApiProperties;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AuthProcessor implements Processor {

    private ApiProperties apiProperties;
    public AuthProcessor(ApiProperties apiProperties){
        this.apiProperties = apiProperties;
    }

    @Override
    public void process(Exchange exchange) throws Exception {
        /*if (!apiProperties.getAuth().isEnabled()) {
            return;
        }*/


        String token = exchange.getIn().getHeader(apiProperties.getAuth().getHeader(), String.class);

        /*if (token == null || !apiProperties.getAuth().getValidKeys().contains(token)) {
            throw new RuntimeException("Unauthorized: Invalid or missing API key");
        }*/
    }
}
