package com.apache_camel.apache_camel_demo.route;

import com.apache_camel.apache_camel_demo.config.AuditType;
import com.apache_camel.apache_camel_demo.processor.AuditProcessor;
import com.apache_camel.apache_camel_demo.processor.ProductAuthProcessor;
import com.apache_camel.apache_camel_demo.processor.SecurityProcessor;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.RouteDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.apache_camel.apache_camel_demo.config.RCPSConfiguration;
import com.apache_camel.apache_camel_demo.config.VendorConfig;
import com.apache_camel.apache_camel_demo.config.VersionConfig;
import com.apache_camel.apache_camel_demo.processor.*;
import org.apache.camel.Exchange;

@Component
public class RCPSQueryRoute extends RouteBuilder {

    @Autowired
    private SecurityProcessor securityProcessor;

    @Autowired
    private AuditProcessor auditProcessor;

    @Autowired
    private ProductAuthProcessor productAuthProcessor;

    @Autowired
    private CommRestrictionProcessor commRestrictionProcessor;

    @Autowired
    private RCPSConfiguration rcpsConfig;

    /*Header Propagation
    Make sure your HTTP client passes:

    ClientCert-Subject
    SSLClientCertSubject
    ARS_PRODUCT_VENDOR_NAME - check where this property is getting for ars product
    */


    @Override
    public void configure() {

        // Reusable error handler snippet
        RouteDefinition errorRoute = from("direct:rcps-query-error")
                .to("direct:rcps-error")
                .stop();

        from("direct:rcps-query")
                .routeId("RCPSQueryMediatorSequence")

                // === 1. Set response root element ===
                .setProperty("ROOT_RESPONSE_ELEMENT", constant("RxcomPrescriberQueryResponse"))

                // === 2. Log transport headers (Client Certs) ===
                .log("TRANSPORT_HEADER: ${header.ClientCert-Subject}")
                .log("SSL_TRANSPORT_HEADER: ${header.SSLClientCertSubject}")

                // === 3. Security Check ===
                .process(securityProcessor)
                .filter(exchangeProperty("PDX_SOAP_FAULT_SIGNAL").isEqualTo(true))
                .log("Security check failed")
                .to("direct:rcps-query-error")
                .end()

                // === 4. Audit: PDXAuditIdMediator + PDXAuditMediator (REQUEST) ===
                .process(exchange -> {
                    // Main audit
                    auditProcessor.process(exchange, AuditType.REQUEST);
                })

                // === 5. Product Authorization ===
                .process(productAuthProcessor)
                .filter(exchangeProperty("PDX_SOAP_FAULT_SIGNAL").isEqualTo(true))
                .log("Product auth failed")
                .to("direct:rcps-query-error")
                .end()

                // === 6. Communication Restriction ===
                .process(commRestrictionProcessor)
                .filter(exchangeProperty("PDX_SOAP_FAULT_SIGNAL").isEqualTo(true))
                .log("Communication restriction failed")
                .to("direct:rcps-query-error")
                .end()

                // === 7. Extract message version ===
                .choice()
                .when(xpath("/*[1]/@version"))
                .setProperty("messageVersion", xpath("/*[1]/@version", String.class))
                .otherwise()
                .setProperty("messageVersion", constant("1.0"))
                .end()

                .log("AfterARSValidation")

                // === 8. Extract query fields ===
                .setProperty("QueryState", xpath("/RxcomPrescriberQueryRequest/Query/state/text()", String.class))
                .setProperty("QueryZip", xpath("/RxcomPrescriberQueryRequest/Query/zipCode/text()", String.class))
                .setProperty("QueryCity", xpath("/RxcomPrescriberQueryRequest/Query/city/text()", String.class))
                .setProperty("QueryDeaNum", xpath("/RxcomPrescriberQueryRequest/Query/deaNum/text()", String.class))

                // === 9. Dynamic routing by version + vendor ===
                .process(exchange -> {
                    String version = exchange.getProperty("messageVersion", String.class);
                    String vendor = exchange.getProperty("ARS_PRODUCT_VENDOR_NAME", String.class);

                    if (vendor == null || vendor.trim().isEmpty()) {
                        exchange.setProperty("ERROR_MESSAGE", "Vendor not identified");
                        exchange.setProperty("STATUS_CODE", 400);
                        throw new IllegalStateException("ARS_PRODUCT_VENDOR_NAME not set");
                    }

                    VendorConfig vendorCfg = rcpsConfig.getVendors().get(vendor);
                    if (vendorCfg == null) {
                        exchange.setProperty("ERROR_MESSAGE", "Unrecognized Vendor ID: " + vendor);
                        exchange.setProperty("STATUS_CODE", 500);
                        exchange.setProperty("ERROR_CODE", "Server Error");
                        throw new IllegalArgumentException("Unknown vendor: " + vendor);
                    }

                    VersionConfig verCfg = vendorCfg.getVersionConfig(version);
                    if (verCfg == null) {
                        exchange.setProperty("ERROR_MESSAGE", "Version " + version + " not supported for vendor " + vendor);
                        exchange.setProperty("STATUS_CODE", 500);
                        exchange.setProperty("ERROR_CODE", "Server Error");
                        throw new IllegalArgumentException("Unsupported version: " + version);
                    }

                    // Store config for later use
                    exchange.setProperty("VENDOR_CONFIG", vendorCfg);
                    exchange.setProperty("VERSION_CONFIG", verCfg);
                })

                // === 10. Apply Request XSLT ===
                .process(exchange -> {
                    VersionConfig verCfg = exchange.getProperty("VERSION_CONFIG", VersionConfig.class);
                    String xsltPath = verCfg.getQueryReqTransformer();
                    if (xsltPath == null || xsltPath.isEmpty()) {
                        throw new IllegalStateException("Missing queryReqTransformer for vendor/version");
                    }

                    // Pass XSLT parameter: ncpdp = ARS_STORE_NCPDP
                    String ncpdp = exchange.getProperty("ARS_STORE_NCPDP", String.class);
                    exchange.getIn().setHeader("ncpdp", ncpdp);

                    // Use XSLT
                    //commenting for app startup
                    //exchange.getContext().createProducerTemplate()
                         //   .send("xslt:" + xsltPath + "?contentCache=true", exchange);
                })

                // === 11. Set Transport Headers ===
                .process(exchange -> {
                    VendorConfig vendorCfg = exchange.getProperty("VENDOR_CONFIG", VendorConfig.class);
                    VersionConfig verCfg = exchange.getProperty("VERSION_CONFIG", VersionConfig.class);
                    String version = exchange.getProperty("messageVersion", String.class);
                    String vendor = exchange.getProperty("ARS_PRODUCT_VENDOR_NAME", String.class);

                    // Authorization
                    String apiKey = vendorCfg.getWebservice().getAPIKey();
                    exchange.getIn().setHeader("Authorization", "Basic " + apiKey);
                    exchange.getIn().setHeader("APIKey", apiKey);

                    // Message metadata
                    exchange.getIn().setHeader("X-MESSAGE_VERSION", version);
                    exchange.getIn().setHeader("X-MESSAGE_TYPE", "PrescriberQueryRequest");
                    exchange.getIn().setHeader("X-MESSAGE_VENDOR", vendor);

                    // SOAP Action
                    if (verCfg.getQuery() != null && verCfg.getQuery().getSoapAction() != null) {
                        exchange.getIn().setHeader("SOAPAction", verCfg.getQuery().getSoapAction());
                    }
                })

                // === 12. Pre-Send Audit (REQUEST to vendor) ===
                .process(exchange -> {
                    VendorConfig vendorCfg = exchange.getProperty("VENDOR_CONFIG", VendorConfig.class);
                    VersionConfig verCfg = exchange.getProperty("VERSION_CONFIG", VersionConfig.class);

                    // Set audit properties
                    exchange.setProperty("audit.destinationURL",
                            verCfg.getQuery().getWebservice().getUrl());
                    exchange.setProperty("audit.destinationService",
                            vendorCfg.getDestinationService());

                    auditProcessor.process(exchange, AuditType.REQUEST_TO_VENDOR);
                })

                // === 13. Send to Vendor Endpoint ===
                .process(exchange -> {
                    VersionConfig verCfg = exchange.getProperty("VERSION_CONFIG", VersionConfig.class);
                    VendorConfig vendorCfg = exchange.getProperty("VENDOR_CONFIG", VendorConfig.class);

                    String url = verCfg.getQuery().getWebservice().getUrl();
                    long timeout = vendorCfg.getWebservice().getTimeoutms();
                    String format = vendorCfg.getWebservice().getFormat(); // "POX" or "SOAP11"

                    String endpointUri = "http4:" + url +
                            "?throwExceptionOnFailure=false" +
                            "&timeout=" + timeout +
                            "&httpClient.soReuseAddress=true";

                    // Optional: set content type based on format
                    if ("SOAP11".equalsIgnoreCase(format)) {
                        exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "text/xml; charset=utf-8");
                    } else {
                        exchange.getIn().setHeader(Exchange.CONTENT_TYPE, "application/xml");
                    }

                    exchange.setProperty("VENDOR_ENDPOINT_URI", endpointUri);
                })
                .recipientList(simple("${exchangeProperty.VENDOR_ENDPOINT_URI}"))

                // === 14. OUT Sequence: Response Handling ===
                .process(exchange -> {
                    // First audit: raw response
                    auditProcessor.process(exchange, AuditType.RESPONSE_FROM_VENDOR);

                    // Apply Response XSLT
                    VersionConfig verCfg = exchange.getProperty("VERSION_CONFIG", VersionConfig.class);
                    String xsltPath = verCfg.getQueryRespTransformer();
                    if (xsltPath != null && !xsltPath.isEmpty()) {
                        // Pass query params as headers for XSLT
                        exchange.getIn().setHeader("QueryState", exchange.getProperty("QueryState"));
                        exchange.getIn().setHeader("QueryZip", exchange.getProperty("QueryZip"));
                        exchange.getIn().setHeader("QueryCity", exchange.getProperty("QueryCity"));
                        exchange.getIn().setHeader("QueryDeaNum", exchange.getProperty("QueryDeaNum"));

                        //Commenting for app startup
                       // exchange.getContext().createProducerTemplate()
                         //       .send("xslt:" + xsltPath + "?contentCache=true", exchange);
                    }
                })

                // === 15. Final Audit (RESPONSE to client) ===
                .process(exchange -> auditProcessor.process(exchange, AuditType.RESPONSE));

    }
}