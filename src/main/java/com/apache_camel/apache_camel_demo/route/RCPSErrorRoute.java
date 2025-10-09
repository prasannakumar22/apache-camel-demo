package com.apache_camel.apache_camel_demo.route;

import com.apache_camel.apache_camel_demo.processor.RCPSErrorHandlerProcessor;
import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class RCPSErrorRoute extends RouteBuilder {
    @Override
    public void configure() {
        from("direct:rcps-error")
                .process(new RCPSErrorHandlerProcessor()) // sets properties like ERROR_CODE, etc.
                //commenting for app start up
               /*.to("xslt:classpath:xslt/rcps-error-handler.xsl?" +
                        "contentCache=true&" +
                        "transformerFactory=net.sf.saxon.TransformerFactoryImpl&" +
                        "parameters=errorCode,errorMessage,errorDetail,statusCode")*/
                .setHeader(Exchange.HTTP_RESPONSE_CODE, exchangeProperty("STATUS_CODE"))
                .setHeader(Exchange.CONTENT_TYPE, constant("application/xml"));
    }
}
