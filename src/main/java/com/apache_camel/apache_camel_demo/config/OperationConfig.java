package com.apache_camel.apache_camel_demo.config;

public class OperationConfig {
    private WebserviceEndpointConfig webservice;
    private String soapAction;

    // Getters and Setters
    public WebserviceEndpointConfig getWebservice() {
        return webservice;
    }

    public void setWebservice(WebserviceEndpointConfig webservice) {
        this.webservice = webservice;
    }

    public String getSoapAction() {
        return soapAction;
    }

    public void setSoapAction(String soapAction) {
        this.soapAction = soapAction;
    }
}
