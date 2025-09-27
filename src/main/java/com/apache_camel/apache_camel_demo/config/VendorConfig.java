package com.apache_camel.apache_camel_demo.config;

import java.util.Map;

public class VendorConfig {

    private String destinationService;
    private WebserviceConfig webservice;

    // Use Map<String, VersionConfig> to allow dynamic version keys like "1.0", "2.0"
    private Map<String, VersionConfig> versions;

    // Getters and Setters
    public String getDestinationService() {
        return destinationService;
    }

    public void setDestinationService(String destinationService) {
        this.destinationService = destinationService;
    }

    public WebserviceConfig getWebservice() {
        return webservice;
    }

    public void setWebservice(WebserviceConfig webservice) {
        this.webservice = webservice;
    }

    public Map<String, VersionConfig> getVersions() {
        return versions;
    }

    public void setVersions(Map<String, VersionConfig> versions) {
        this.versions = versions;
    }

    // Helper: Get version config safely
    public VersionConfig getVersionConfig(String version) {
        return versions != null ? versions.get(version) : null;
    }
}
