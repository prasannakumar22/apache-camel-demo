package com.rxcom.demo.processor.externalApi;
import com.rxcom.demo.config.BackendHttpConfig; // Import the new config
import com.rxcom.demo.config.RxcomWsConfiguration;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;

@Component
public class BackendCallProcessor implements Processor {

    private final RxcomWsConfiguration rxcomWsConfig;
    private final BackendHttpConfig backendHttpConfig; // Inject the generic HTTP config

    public BackendCallProcessor(RxcomWsConfiguration rxcomWsConfig, BackendHttpConfig backendHttpConfig) {
        this.rxcomWsConfig = rxcomWsConfig;
        this.backendHttpConfig = backendHttpConfig;
    }

    @Override
    public void process(Exchange exchange) throws Exception {
        String version = exchange.getProperty("RXCOM_VERSION", String.class);
        String requestBody = exchange.getIn().getBody(String.class);

        // Lookup the config for this specific version
        var versionConfig = rxcomWsConfig.getVersions().get(version);
        if (versionConfig == null) {
            throw new IllegalArgumentException("Configuration not found for version: " + version);
        }

        String backendUrl = versionConfig.getEndpointUrl();

        // --- Use Generic HTTP Config ---
        int connectTimeout = backendHttpConfig.getConnectTimeoutMs();
        int connectionRequestTimeout = backendHttpConfig.getConnectionRequestTimeoutMs();
        int socketTimeout = backendHttpConfig.getSocketTimeoutMs(); // Use generic timeout
        boolean throwEx = backendHttpConfig.isThrowExceptionOnFailure();
        boolean transferEx = backendHttpConfig.isTransferExceptionOnFailure();
        String httpMethod = backendHttpConfig.getHttpMethod();

        // Log for debugging (optional)
        System.out.println("Calling backend for version " + version + " at: " + backendUrl +
                " with connectTimeout: " + connectTimeout + "ms, " +
                "connectionRequestTimeout: " + connectionRequestTimeout + "ms, " +
                "socketTimeout: " + socketTimeout + "ms");

        // Prepare the dynamic URI for the http4 producer using generic config
        String dynamicUri = "http4:" + backendUrl + "?" +
                "throwExceptionOnFailure=" + throwEx + "&" +
                "connectTimeout=" + connectTimeout + "&" +
                "connectionRequestTimeout=" + connectionRequestTimeout + "&" +
                "socketTimeout=" + socketTimeout + "&" +
                "httpMethod=" + httpMethod + "&" +
                "transferExceptionOnFailure=" + transferEx;

        // Use ProducerTemplate to dynamically call the backend
        Object backendResponse = exchange.getContext()
                .createProducerTemplate()
                .requestBody(dynamicUri, requestBody, String.class);

        // Set the response from the backend as the new body for the exchange
        exchange.getIn().setBody(backendResponse);

        // Optionally, log the response status if available as a header from http4
        System.out.println("Backend call completed. Status: " + exchange.getIn().getHeader("CamelHttpResponseCode"));
    }
}