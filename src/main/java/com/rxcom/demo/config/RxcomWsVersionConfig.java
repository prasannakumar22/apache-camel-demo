package com.rxcom.demo.config;

public class RxcomWsVersionConfig {
    private boolean validationEnabled;
    private boolean identityVerificationEnabled;
    private String endpointUrl;

    private boolean usageAnalyticsEnabled;

    private String xsdMainResourcePath; // e.g., classpath:xsd/v1/RxcomPatientWS.xsd
    private String xsdStateResourcePath; // e.g., classpath:xsd/v1/State.xsd


    public String getXsdMainResourcePath() {
        return xsdMainResourcePath;
    }

    public void setXsdMainResourcePath(String xsdMainResourcePath) {
        this.xsdMainResourcePath = xsdMainResourcePath;
    }

    public String getXsdStateResourcePath() {
        return xsdStateResourcePath;
    }

    public void setXsdStateResourcePath(String xsdStateResourcePath) {
        this.xsdStateResourcePath = xsdStateResourcePath;
    }

    public boolean isUsageAnalyticsEnabled() {
        return usageAnalyticsEnabled;
    }

    public void setUsageAnalyticsEnabled(boolean usageAnalyticsEnabled) {
        this.usageAnalyticsEnabled = usageAnalyticsEnabled;
    }

    public boolean isValidationEnabled() {
        return validationEnabled;
    }

    public void setValidationEnabled(boolean validationEnabled) {
        this.validationEnabled = validationEnabled;
    }

    public boolean isIdentityVerificationEnabled() {
        return identityVerificationEnabled;
    }

    public void setIdentityVerificationEnabled(boolean identityVerificationEnabled) {
        this.identityVerificationEnabled = identityVerificationEnabled;
    }

    public String getEndpointUrl() {
        return endpointUrl;
    }

    public void setEndpointUrl(String endpointUrl) {
        this.endpointUrl = endpointUrl;
    }
}
