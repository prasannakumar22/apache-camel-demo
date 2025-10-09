package com.rxcom.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "rxcomws")
@Component
public class RxcomWsConfiguration {
    private Map<String, RxcomWsVersionConfig> versions = new HashMap<>();

    public Map<String, RxcomWsVersionConfig> getVersions() {
        return versions;
    }

    public void setVersions(Map<String, RxcomWsVersionConfig> versions) {
        this.versions = versions;
    }
}
