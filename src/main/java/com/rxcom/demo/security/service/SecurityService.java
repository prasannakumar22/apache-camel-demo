package com.rxcom.demo.security.service;

import com.rxcom.demo.ars.ARSServiceProxy;
import com.rxcom.demo.ars.ARSUrlManager;

import java.util.Map;

/**
 * Entry point for PDX CS Security Services
 * - validation of incoming headers
 * - ARS license and id information lookup and caching
 */
public class SecurityService implements ISecurityService {
    private PDXCSSecurityStrategy securityStrategy;
    private IARSServiceProxy arsProxy;

    /**
     * Validate that the header list contains headers with the security values
     * we require to be added by the F5 when HTTP requests enter our network.
     * Return object contains an isValid() method and an getError() method
     * and will indicate if validation fails. If validation is successful,
     * the returned security settings instance will be initialized with
     * the store and chain id for the incoming request.
     *
     * @param headers Headers from an HTTP request
     * @param isEprSecurityFormat true for header in store-chain format, false for chain-store.
     * @param headerFilter Name of class implementing IHeaderFilter, or null for no filtering.
     * @return PDXCSSecuritySettings instance with Nhin Ids or error indication
     */
    @Override
    public PDXCSSecuritySettings validateSecurityHeaders(Map<String, Object> headers,
            boolean isEprSecurityFormat, IHeaderFilter headerFilter )
    {
        return getSecurityStrategy().validateSecurityHeaders( headers, isEprSecurityFormat, headerFilter );
    }

    /**
     * Validate that the given subject is a PDX chain-store formatted name.
     * We format self-signed certificate with chain and store nhin ids.
     *
     * @param subject Subject to validate for format
     * @return true if subject has chain and store ids in the proper format, false otherwise
     */
    @Override
    public boolean validateCertSubjectFormat( String subject ) {
        return getSecurityStrategy().validateCertSubjectFormat( subject );
    }

    /**
     * Apply the given header filter to the response headers before adding them
     * to the response. This allows headers to be added, removed, or updated.
     *
     * @param headers Response headers
     * @param headerFilter Filter to apply
     * @return Response headers, possibly altered
     */
    @Override
    public Map<String, Object> filterResponseHeaders( Map<String, Object> headers, IHeaderFilter headerFilter ) {
        return getSecurityStrategy().filterResponseHeaders( headers, headerFilter );
    }

    /**
     * Get the ARS security information for the given store Nhin id.
     * First check if it is cached from a previous call. If not,
     * call ARS to retrieve a StoreLicenseInfoRequest with the
     * correct security settings.
     *
     * @param storeNhinString Store Nhin Identifier from header
     */
    @Override
    public ARSResponse lookupARSStoreLicense(String storeNhinString) {
        return getArsProxy().lookupARSStoreLicense( storeNhinString );
    }

    /**
     * Get the ARS security information for the given sha1 certificate thumbprint.
     * First check if it is cached from a previous call. If not, call ARS to
     * retrieve a StoreLicenseInfoRequest with the correct security settings.
     *
     * @param sha1 certificate thumbprint from header.
     * @return String array with chain and store Nhin ids
     */
    @Override
    public String[] lookupARSStoreId(String sha1) {
        return getArsProxy().lookupARSStoreId( sha1 );
    }

    /**
     * Clear all entries in the License cache
     */
    @Override
    public void clearLicenseCache() {
        getArsProxy().clearLicenseCache();
    }

    /**
     * Clear all entries in the ID cache
     */
    @Override
    public void clearIdCache() {
        getArsProxy().clearIdCache();
    }

    /**
     * Get the security strategy configured for this service.
     * If not set explicitly, a default will be created.
     *
     * @return PDXCSSecurityStrategy instance configured for this service
     */
    @Override
    public PDXCSSecurityStrategy getSecurityStrategy() {
        if( securityStrategy == null ) {
            createDefaultSecurityStrategy();
        }
        return securityStrategy;
    }

    /**
     * Set the security strategy for this service.
     * If not set explicitly, a default will be created.
     *
     * @param securityStrategy PDXCSSecurityStrategy instance to set for this service
     */
    @Override
    public void setSecurityStrategy( PDXCSSecurityStrategy securityStrategy ) {
        this.securityStrategy = securityStrategy;
    }

    protected void createDefaultSecurityStrategy() {
        setSecurityStrategy( new DefaultPDXCSSecurityStrategy(this) );
    }

    /**
     * Get the ARSServiceProxy for this service.
     * The proxy is used to call the ARS application to retrieve
     * store and chain security information associated with
     * Nhin id values from HTTP headers.
     * If not set explicitly, a default will be created.
     *
     * @return IARSServiceProxy instance configured for this service
     */
    @Override
    public IARSServiceProxy getArsProxy() {
        if( arsProxy == null ) {
            createDefaultARSServiceProxy();
        }
        return arsProxy;
    }

    /**
     * Set the ARSServiceProxy for this service.
     * The proxy is used to call the ARS application to retrieve
     * store and chain security information associated with
     * Nhin id values from HTTP headers.
     * If not set explicitly, a default will be created.
     *
     * @param arsProxy IARSServiceProxy instance to set for this service
     */
    @Override
    public void setArsProxy(IARSServiceProxy arsProxy) {
        this.arsProxy = arsProxy;
    }

    protected void createDefaultARSServiceProxy() {
        setArsProxy( new ARSServiceProxy() );
    }

    @Override
    public String[] getArsUrls() {
        return ARSUrlManager.getArsUrls();
    }

    @Override
    public void setArsUrls(String[] arsUrls) {
        ARSUrlManager.setArsUrls( arsUrls );
    }

    @Override
    public boolean isUsingDefaultArsUrl() {
        return ARSUrlManager.isUsingDefaultUrl();
    }

    @Override
    public void refreshARSCommRestrictions() {
        getArsProxy().refreshARSCommRestrictions();
    }

    @Override
    public boolean isCommunicationEnabled(String product, String vendor) {
        return getArsProxy().isCommunicationEnabled(product, vendor);
    }

	@Override
	public ARSResponse lookupARSStoreLicenseByNpi(String storeNpiString) {
		return getArsProxy().lookupARSStoreLicenseByNpi( storeNpiString );
	}
}
