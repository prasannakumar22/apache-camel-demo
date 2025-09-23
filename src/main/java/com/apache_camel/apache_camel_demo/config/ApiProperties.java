package com.apache_camel.apache_camel_demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConfigurationProperties(prefix = "api")
public class ApiProperties {
    private String name;
    private Auth auth = new Auth();
    private Backend backend = new Backend();
    private Transform transform = new Transform();
    private Logging logging = new Logging();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Auth getAuth() {
        return auth;
    }

    public void setAuth(Auth auth) {
        this.auth = auth;
    }

    public Backend getBackend() {
        return backend;
    }

    public void setBackend(Backend backend) {
        this.backend = backend;
    }

    public Transform getTransform() {
        return transform;
    }

    public void setTransform(Transform transform) {
        this.transform = transform;
    }

    public Logging getLogging() {
        return logging;
    }

    public void setLogging(Logging logging) {
        this.logging = logging;
    }

    public static class Auth {
        private boolean enabled;
        private String header;
        private List<String> validKeys;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getHeader() {
            return header;
        }

        public void setHeader(String header) {
            this.header = header;
        }

        public List<String> getValidKeys() {
            return validKeys;
        }

        public void setValidKeys(List<String> validKeys) {
            this.validKeys = validKeys;
        }
    }

    public static class Backend {
        private String soapUrl;

        public String getSoapUrl() {
            return soapUrl;
        }

        public void setSoapUrl(String soapUrl) {
            this.soapUrl = soapUrl;
        }

        // Getters and Setters
    }

    public static class Transform {
        private String requestXslt;
        private String responseXslt;

        public String getRequestXslt() {
            return requestXslt;
        }

        public void setRequestXslt(String requestXslt) {
            this.requestXslt = requestXslt;
        }

        public String getResponseXslt() {
            return responseXslt;
        }

        public void setResponseXslt(String responseXslt) {
            this.responseXslt = responseXslt;
        }

    }

    public static class Logging {
        private boolean enabled;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    // ... standard getters/setters
}
