package com.rxcom.demo.security.service;

import org.apache.camel.Endpoint;
import org.apache.camel.Exchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class CamelSecurityService {
    private static final Logger log = LoggerFactory.getLogger(CamelSecurityService.class);
    public final static String ARS_ENDPOINT_NAME = "ARSAuthenticationEndpoint";

    private static ISecurityService securityService;
    private static AtomicBoolean needArsUrlReset = new AtomicBoolean(true);

    public static boolean isNeedArsUrlReset() {
        return needArsUrlReset.get();
    }

    static synchronized void init() {
        if( securityService == null ) {
            setSecurityService( SecurityServiceFactory.createSecurityService() );
        }
    }

    public static ISecurityService getSecurityService() {
        if( securityService == null ) {
            init();
        }
        return securityService;
    }

    static void setSecurityService(ISecurityService securityService) {
        CamelSecurityService.securityService = securityService;
    }

    public static void checkARSEndpointOverride(String env) {
        //Need to implement
    }

    static void recursiveObtainEndpointUrl(Endpoint arsEndpoint, List<String> arsUrlList ) {
       //Need to implement
    }
}
