package com.apache_camel.apache_camel_demo.route;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class RCPSServiceMainRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("servlet:/rcps?matchOnUriPrefix=true")
                .routeId("RCPSServiceMediator")
                .setProperty("RootElement", simple("${body}"))
                .choice()
                    .when(xpath("//RxcomPrescriberQueryRequest"))
                        .setProperty("RCPS_MESSAGE_TYPE", constant("queryPrescriber"))
                        .to("direct:rcps-query") // ← returns response body
                    .when(xpath("//RxcomPrescriberSelectRequest"))
                        .setProperty("RCPS_MESSAGE_TYPE", constant("selectPrescriber"))
                        .to("direct:rcps-select") // ← returns response body
                    .otherwise()
                        .log("Unknown RCPS message type")
                        .to("direct:rcps-error") // ← must also return error body
                .end();

    }
}
