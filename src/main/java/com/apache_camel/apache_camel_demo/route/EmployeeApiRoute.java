package com.apache_camel.apache_camel_demo.route;

import com.apache_camel.apache_camel_demo.config.ApiProperties;
import com.apache_camel.apache_camel_demo.processor.AuthProcessor;
import com.apache_camel.apache_camel_demo.processor.CustomLoggingProcessor;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class EmployeeApiRoute extends RouteBuilder {

    private final ApiProperties apiProperties;
    private final AuthProcessor authProcessor;
    private final CustomLoggingProcessor loggingProcessor;

    public EmployeeApiRoute(ApiProperties apiProperties,
                            AuthProcessor authProcessor,
                            CustomLoggingProcessor loggingProcessor) {
        this.apiProperties = apiProperties;
        this.authProcessor = authProcessor;
        this.loggingProcessor = loggingProcessor;
    }

    @Override
    public void configure() throws Exception {

        from("rest:post:/api/employee?consumes=application/xml&produces=application/xml")
                .routeId(apiProperties.getName() + "-route")

                // Step 0: Log incoming
                .process(loggingProcessor)

                // Step 1: Authenticate
                .process(authProcessor)

                // Step 2: Transform XML → SOAP (still do this to validate XSLT)
                .to("xslt:" + apiProperties.getTransform().getRequestXslt())

                // >>> MOCK STEP: Instead of calling backend, return mock SOAP response <<<
                .setBody(constant(
                        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                                "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\">" +
                                "  <soapenv:Body>" +
                                "    <Employee>" +
                                "      <id>123</id>" +
                                "      <name>John Doe</name>" +
                                "      <dept>Engineering</dept>" +
                                "    </Employee>" +
                                "  </soapenv:Body>" +
                                "</soapenv:Envelope>"
                ))

                // Step 6: Transform SOAP → XML (your original response XSLT)
                .to("xslt:" + apiProperties.getTransform().getResponseXslt())

                // Step 7: Final logging
                .process(exchange -> {
                    if (apiProperties.getLogging().isEnabled()) {
                        System.out.println("Mock Response sent for: " + apiProperties.getName());
                    }
                });

        /*from("rest:post:/api/employee?consumes=application/xml&produces=application/xml")
                .routeId(apiProperties.getName() + "-route")

                // Step 0: Log incoming (extensible hook)
                .process(loggingProcessor)

                // Step 1: Authenticate
                .process(authProcessor)

                // Step 2: Transform XML → SOAP
                .to("xslt:" + apiProperties.getTransform().getRequestXslt())

                // Step 3: (FUTURE HOOK) Add custom pre-SOAP processor here
                // .process(someCustomPreSoapProcessor)

                // Step 4: Call SOAP backend
                .setHeader("Content-Type", constant("text/xml"))
                .to("http:" + apiProperties.getBackend().getSoapUrl() + "?bridgeEndpoint=true")

                // Step 5: (FUTURE HOOK) Add custom post-SOAP processor here
                // .process(someCustomPostSoapProcessor)

                // Step 6: Transform SOAP → XML
                .to("xslt:" + apiProperties.getTransform().getResponseXslt())

                // Step 7: Final logging or metrics
                .process(exchange -> {
                    if (apiProperties.getLogging().isEnabled()) {
                        System.out.println("Response sent for: " + apiProperties.getName());
                    }
                })

        // End: response is sent automatically
        ;*/
    }
}
