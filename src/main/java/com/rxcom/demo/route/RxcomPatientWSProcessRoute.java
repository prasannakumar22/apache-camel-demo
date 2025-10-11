package com.rxcom.demo.route;

import com.rxcom.demo.config.RxcomWsConfiguration;
import com.rxcom.demo.processor.audit.AuditMediatorFactory;
import com.rxcom.demo.processor.externalApi.BackendCallProcessor;
import com.rxcom.demo.processor.security.EprOrderSecurityHeaderProcessor;
import com.rxcom.demo.processor.verification.ArsVerificationProcessor;
import com.rxcom.demo.processor.verification.ClientIdentityVerificationProcessor;
import com.rxcom.demo.processor.validation.XsdValidatorProcessor;
import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class RxcomPatientWSProcessRoute extends RouteBuilder {

    @Autowired
    private AuditMediatorFactory auditMediatorFactory;

    @Autowired
    private EprOrderSecurityHeaderProcessor eprOrderSecurityHeaderProcessor;

    @Autowired
    private ArsVerificationProcessor arsVerificationProcessor;

    @Autowired
    private ClientIdentityVerificationProcessor clientIdentityVerificationProcessor;

    @Autowired
    private XsdValidatorProcessor xsdValidatorProcessor;

    @Autowired
    private RxcomWsConfiguration rxcomWsConfig;

    @Autowired
    private BackendCallProcessor backendCallProcessor;


    @Override
    public void configure() {

        // --- 1. Define Global Exception Handler for SOAP Faults ---
        onException(Exception.class) // Catch-all for any unexpected errors that should become SOAP faults
                .handled(true) // Mark as handled so processing stops
                .process(exchange -> {
                    // Build a generic SOAP 1.1 fault for unexpected errors
                    String errorMessage = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class).getMessage();
                    if (errorMessage == null) errorMessage = "An unexpected error occurred.";
                    String faultString = "Unexpected Error: " + errorMessage;

                    String soapFault = """
                    <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                      <soapenv:Body>
                        <soapenv:Fault>
                          <faultcode>soapenv:Server</faultcode>
                          <faultstring>%s</faultstring>
                        </soapenv:Fault>
                      </soapenv:Body>
                    </soapenv:Envelope>
                """.formatted(faultString);

                    exchange.getIn().setBody(soapFault);
                    exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "text/xml");
                    exchange.getIn().setHeader(Exchange.HTTP_RESPONSE_CODE, 500); // Or 400 depending on fault type
                });

        // --- 2. Main Processing Route ---
        from("direct:rxcom-patient-process")
                .routeId("RxcomPatientWS-Process")
                .log("Starting RxcomPatientWS processing for version: ${exchangeProperty.RXCOM_VERSION}")
                // --- IN SEQUENCE (from RxcomSequenceV1.txt) ---

                // 1. Set Properties (from rxcomwsSetPropertySequence.txt)
                .process(exchange -> {
                    String version = exchange.getProperty("RXCOM_VERSION", String.class);
                    // Lookup the config for this specific version from your configuration
                    var versionConfig = rxcomWsConfig.getVersions().get(version);
                    if (versionConfig == null) {
                        throw new IllegalArgumentException("Configuration not found for version: " + version);
                    }

                    // Set the flags as properties, mirroring WSO2's behavior
                    exchange.setProperty("activateValidation", versionConfig.isValidationEnabled());
                    exchange.setProperty("verifyClientIdentity", versionConfig.isIdentityVerificationEnabled());
                    // Store the destination URL for audit
                    exchange.setProperty("destinationURL", versionConfig.getEndpointUrl());

                    // This assumes your config model has fields for the XSD paths per version
                    exchange.setProperty("xsdMainResourcePath", versionConfig.getXsdMainResourcePath()); // e.g., "classpath:xsd/v1/RxcomPatientWS.xsd"
                    exchange.setProperty("xsdStateResourcePath", versionConfig.getXsdStateResourcePath()); // e.g., "classpath:xsd/v1/State.xsd"

                })

                // 2. Security Header Check (from EprOrderSecurityHeader.txt)
                .process(eprOrderSecurityHeaderProcessor) // This sets PDX_SOAP_FAULT_SIGNAL if it fails
                .filter(exchangeProperty("PDX_SOAP_FAULT_SIGNAL").isEqualTo(true))
                .log("Security check failed, generating SOAP fault.")
                .process(exchange -> {
                    // Generate SOAP 1.1 fault based on PDX_SOAP_FAULT_REASON
                    String faultReason = exchange.getProperty("PDX_SOAP_FAULT_REASON", String.class);
                    if (faultReason == null) faultReason = "Security check failed.";

                    String soapFault = """
                        <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                          <soapenv:Body>
                            <soapenv:Fault>
                              <faultcode>soapenv:Server</faultcode>
                              <faultstring>%s</faultstring>
                            </soapenv:Fault>
                          </soapenv:Body>
                        </soapenv:Envelope>
                    """.formatted(faultReason);

                    exchange.getIn().setBody(soapFault);
                    exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "text/xml");
                    exchange.getIn().setHeader(Exchange.HTTP_RESPONSE_CODE, 500); // Server error for security
                })
                .stop() // Stop processing if security fails
                .end() // End of security filter block

                // 3. Audit ID (from PDXAuditIdMediator.txt)
                .process(auditMediatorFactory.createAuditIdMediator())

                // 4. Audit: REQUEST (from PDXAuditMediator.txt config)
                .process(exchange -> {
                    String version = exchange.getProperty("RXCOM_VERSION", String.class);
                    String destinationUrl = exchange.getProperty("destinationURL", String.class);
                    // Use the factory to create a REQUEST-type auditor with the correct version-specific config
                    auditMediatorFactory.createRequestMediator(destinationUrl).process(exchange);
                })

                // 5. ARS Verification (from RxcomSequenceV1.txt)
                .process(arsVerificationProcessor) // This sets PDX_SOAP_FAULT_SIGNAL if it fails
                .filter(exchangeProperty("PDX_SOAP_FAULT_SIGNAL").isEqualTo(true))
                .log("ARS verification failed, generating SOAP fault.")
                .process(exchange -> {
                    String faultReason = exchange.getProperty("PDX_SOAP_FAULT_REASON", String.class);
                    if (faultReason == null) faultReason = "ARS verification failed.";

                    String soapFault = """
                        <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                          <soapenv:Body>
                            <soapenv:Fault>
                              <faultcode>soapenv:Server</faultcode>
                              <faultstring>%s</faultstring>
                            </soapenv:Fault>
                          </soapenv:Body>
                        </soapenv:Envelope>
                    """.formatted(faultReason);

                    exchange.getIn().setBody(soapFault);
                    exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "text/xml");
                    exchange.getIn().setHeader(Exchange.HTTP_RESPONSE_CODE, 400); // Client error for authz
                })
                .stop() // Stop processing if ARS fails
                .end() // End of ARS filter block

                // 6. Client Identity Verification (Conditional) (from RxcomSequenceV1.txt)
                .filter(exchangeProperty("verifyClientIdentity").isEqualTo(true))
                .log("Performing client identity verification.")
                .process(clientIdentityVerificationProcessor) // This sets PDX_SOAP_FAULT_SIGNAL if it fails
                .filter(exchangeProperty("PDX_SOAP_FAULT_SIGNAL").isEqualTo(true))
                .log("Client identity verification failed, generating SOAP fault.")
                .process(exchange -> {
                    String faultReason = exchange.getProperty("PDX_SOAP_FAULT_REASON", String.class);
                    if (faultReason == null) faultReason = "Client identity verification failed.";

                    String soapFault = """
                            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                              <soapenv:Body>
                                <soapenv:Fault>
                                  <faultcode>soapenv:Client</faultcode>
                                  <faultstring>%s</faultstring>
                                </soapenv:Fault>
                              </soapenv:Body>
                            </soapenv:Envelope>
                        """.formatted(faultReason);

                    exchange.getIn().setBody(soapFault);
                    exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "text/xml");
                    exchange.getIn().setHeader(Exchange.HTTP_RESPONSE_CODE, 400); // Client error
                })
                .stop() // Stop processing if identity check fails
                .end() // End of identity check filter block
                .end() // End of conditional identity block

                // 7. XSD Validation (Conditional) (from RxcomSequenceV1.txt)
                .filter(exchangeProperty("activateValidation").isEqualTo(true))
                .log("Performing XSD validation.")
                .doTry()
                .process(xsdValidatorProcessor) // This should throw an exception on failure
                .doCatch(Exception.class) // Catch validation failure (e.g., SAXException, ValidationException)
                .log("XSD validation failed: ${exception.message}")
                .process(exchange -> {
                    // Generate SOAP 1.1 fault for validation errors
                    String errorMessage = exchange.getProperty("ERROR_MESSAGE", String.class);
                    if (errorMessage == null) errorMessage = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class).getMessage();
                    if (errorMessage == null) errorMessage = "Validation failed.";

                    String faultString = "Invalid message received: " + errorMessage;

                    String soapFault = """
                            <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                              <soapenv:Body>
                                <soapenv:Fault>
                                  <faultcode>soapenv:Client</faultcode>
                                  <faultstring>%s</faultstring>
                                </soapenv:Fault>
                              </soapenv:Body>
                            </soapenv:Envelope>
                        """.formatted(faultString);

                    exchange.getIn().setBody(soapFault);
                    exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "text/xml");
                    exchange.getIn().setHeader(Exchange.HTTP_RESPONSE_CODE, 400); // Client error for bad input
                })
                .stop() // Stop processing if validation fails
                .end() // End of doTry/doCatch block
                .end() // End of conditional validation block

                // --- Backend Service Call (Using the new processor) ---
                .log("Initiating backend service call for version: ${exchangeProperty.RXCOM_VERSION}")
                .process(backendCallProcessor) // Call the new processor
                .log("Backend service call completed for version: ${exchangeProperty.RXCOM_VERSION}")

                // --- OUT SEQUENCE LOGIC BEGINS HERE ---
                // Note: In Camel, the OUT sequence logic typically happens *after* the main processing
                // and potentially after a call to a backend service. Since WSO2's OUT sequence here
                // seems to be just auditing and sending, we place the OUT logic at the end of this route.

                // 8. (Conditional) Usage Analytics (from RxcomSequenceV1.txt - #{ifdef...})
                // This step is conditional based on a config flag. If not needed, just remove this block.
                // For simulation, assume a flag `usageAnalyticsEnabled` exists in config.
                .process(exchange -> {
                    String version = exchange.getProperty("RXCOM_VERSION", String.class);
                    // Example: Check config flag - this logic should be in your config object
                    boolean analyticsEnabled = rxcomWsConfig.getVersions().get(version).isUsageAnalyticsEnabled(); // Add this flag to your config model
                    if (analyticsEnabled) {
                        // Call your analytics processor bean
                        // exchange.process(usageAnalyticsMediator);
                        log.info("Usage Analytics would be called here for version: " + version);
                    }
                })

                // 9. Audit: RESPONSE (from PDXAuditMediator.txt config - OUT sequence)
                .process(exchange -> {
                    String version = exchange.getProperty("RXCOM_VERSION", String.class);
                    String destinationUrl = exchange.getProperty("destinationURL", String.class);
                    // Use the factory to create a RESPONSE-type auditor with the correct version-specific config
                    auditMediatorFactory.createResponseMediator(destinationUrl).process(exchange);
                })
                // 10. Send Response (Implicit in Camel's InOut pattern when using servlet)
                // The final body in the exchange is automatically sent back to the HTTP client
                // by the servlet component if the exchange is in InOut mode (which it is by default).
                .log("Finished RxcomPatientWS processing, response body prepared.");
    }
}