package com.rxcom.demo.security.service;

import java.util.Map;

public interface ISecurityService {
    PDXCSSecuritySettings validateSecurityHeaders(Map<String, Object> headers,
                                                  boolean isEprSecurityFormat, IHeaderFilter headerFilter );
    boolean validateCertSubjectFormat( String subject );
    Map<String, Object> filterResponseHeaders( Map<String, Object> headers, IHeaderFilter headerFilter );
    ARSResponse lookupARSStoreLicense(String storeNhinString);
    String[] lookupARSStoreId(String sha1);
    void clearLicenseCache();
    void clearIdCache();
    PDXCSSecurityStrategy getSecurityStrategy();
    void setSecurityStrategy( PDXCSSecurityStrategy securityStrategy );
    IARSServiceProxy getArsProxy();
    void setArsProxy(IARSServiceProxy arsProxy);
    String[] getArsUrls();
    void setArsUrls(String[] arsUrls);
    boolean isUsingDefaultArsUrl();
    void refreshARSCommRestrictions();
    boolean isCommunicationEnabled(String product, String vendor);
    ARSResponse lookupARSStoreLicenseByNpi(String storeNpiString);
}
