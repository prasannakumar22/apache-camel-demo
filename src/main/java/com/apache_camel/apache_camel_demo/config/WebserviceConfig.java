package com.apache_camel.apache_camel_demo.config;

public class WebserviceConfig {
    private String format;        // "POX" or "SOAP11"
    private long timeoutms;
    private String APIKey;

    // Getters and Setters
    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public long getTimeoutms() {
        return timeoutms;
    }

    public void setTimeoutms(long timeoutms) {
        this.timeoutms = timeoutms;
    }

    public String getAPIKey() {
        return APIKey;
    }

    public void setAPIKey(String APIKey) {
        this.APIKey = APIKey;
    }
}
