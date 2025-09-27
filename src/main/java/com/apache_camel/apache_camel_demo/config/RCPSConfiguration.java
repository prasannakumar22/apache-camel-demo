package com.apache_camel.apache_camel_demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "rcps")
public class RCPSConfiguration {

    private List<String> versionlist;
    private List<String> vendorlist;
    private Map<String, VendorConfig> vendors;

    // Getters and Setters
    public List<String> getVersionlist() {
        return versionlist;
    }

    public void setVersionlist(List<String> versionlist) {
        this.versionlist = versionlist;
    }

    public List<String> getVendorlist() {
        return vendorlist;
    }

    public void setVendorlist(List<String> vendorlist) {
        this.vendorlist = vendorlist;
    }

    public Map<String, VendorConfig> getVendors() {
        return vendors;
    }

    public void setVendors(Map<String, VendorConfig> vendors) {
        this.vendors = vendors;
    }
}
