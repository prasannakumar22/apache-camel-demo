package com.rxcom.demo.security.service;

/**
 * Handle creation and initialization of SecurityService instances.
 */
public class SecurityServiceFactory {
    /**
     * Create a SecurityService instance.
     *
     * @return initialized SecurityService instance
     */
    public static ISecurityService createSecurityService() {
        SecurityService securityService = new SecurityService();
        securityService.createDefaultSecurityStrategy();
        securityService.createDefaultARSServiceProxy();
        return securityService;
    }
}
