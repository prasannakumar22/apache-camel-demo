package com.rxcom.demo.processor.fault;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;

@Component
public class SoapFaultProcessor implements Processor {
    @Override
    public void process(Exchange exchange) throws Exception {
       // String reason = exchange.getProperty("PDX_SOAP_FAULT_REASON", "Unknown error");
        String fault = """
            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
              <soapenv:Body>
                <soapenv:Fault>
                  <faultcode>soapenv:Client</faultcode>
                  <faultstring>%s</faultstring>
                </soapenv:Fault>
              </soapenv:Body>
            </soapenv:Envelope>
            """.formatted("error");

        exchange.getIn().setBody(fault);
        exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "text/xml");
        exchange.getIn().setHeader(Exchange.HTTP_RESPONSE_CODE, 400);
    }
}
