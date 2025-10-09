package com.rxcom.demo.route;

import com.rxcom.demo.config.RxcomWsConfiguration;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class RxcomPatientWSMainRoute extends RouteBuilder {

    @Autowired
    private RxcomWsConfiguration config;

    @Override
    public void configure() {
        // V1
        from("servlet:/RxcomPatientWSServiceV1")
                .setProperty("RXCOM_VERSION", constant("v1"))
                .to("direct:rxcom-patient-process");

        // V2
        from("servlet:/RxcomPatientWSServiceV2")
                .setProperty("RXCOM_VERSION", constant("v2"))
                .to("direct:rxcom-patient-process");
    }

}
