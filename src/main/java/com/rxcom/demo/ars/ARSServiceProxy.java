package com.rxcom.demo.ars;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Date;

/**
 * ARS client that caches everything.
 */
public class ARSServiceProxy implements IARSServiceProxy {
    private static final Logger log = LoggerFactory.getLogger(ARSServiceProxy.class);

    private final static String licenseRequestMessagePrefix = "<StoreLicenseInfoRequest terminalID=\"0\" messageDate=\"%s\" version=\"%s\" >";
    private final static String licenseRequestMessageSuffix = "</StoreLicenseInfoRequest>";
    private final static String licenseRequestBySha1MessageFormat = licenseRequestMessagePrefix + "<sha1>%s</sha1>" + licenseRequestMessageSuffix;
    private final static String licenseRequestByNhinIdMessageFormat = licenseRequestMessagePrefix + "<nhinID>%s</nhinID>" + licenseRequestMessageSuffix;
    private final static String licenseRequestByNpiMessageFormat = licenseRequestMessagePrefix + "<npi>%s</npi>" + licenseRequestMessageSuffix;
    private final static String commRestrictionRequestMessageFormat = "<CommRestrictionsRequest terminalID=\"0\" messageDate=\"%s\" version=\"%s\" />";

    private static IARSStoreLicenseCache authCache;
    private static IARSIdCache idCache;
    private static CommRestrictionCache crCache;
    private static String arsBindingName = DEFAULT_ARS_BINDING_NAME;
    private static String arsMessageVersion = DEFAULT_ARS_MESSAGE_VERSION;
    private static ArsProxy arsProxy;

    /**
     * Construct a default ARSServiceProxy.
     * Initialize url manager and proxy.
     */
    public ARSServiceProxy() {
        initialize();
    }

    /**
     * Initialize url manager and proxy.
     */
    static void initialize() {
        ARSUrlManager.initializeProperties();
        if( idCache == null ) {
            idCache = ARSCacheFactory.createIdCache();
        }
        if( authCache == null ) {
            authCache = ARSCacheFactory.createLicenseCache();
        }
        if ( crCache == null ) {
            crCache = ARSCacheFactory.createCommRestrictionsCache();
        }
        PDXCSSecurityProperties props = PDXCSSecurityProperties.getInstance();
        arsBindingName = props.getProperty( ARS_BINDING_NAME_KEY, DEFAULT_ARS_BINDING_NAME );
        arsMessageVersion = props.getProperty( ARS_MESSAGE_VERSION_KEY, DEFAULT_ARS_MESSAGE_VERSION );
        arsProxy = ArsProxyUtil.createArsProxy();
        arsProxy.setArsBindingName(arsBindingName);
    }

    static void clearProperties() {
        ARSUrlManager.clearProperties();
        authCache = null;
        idCache = null;
        crCache = null;
        arsBindingName = DEFAULT_ARS_BINDING_NAME;
        arsMessageVersion = DEFAULT_ARS_MESSAGE_VERSION;
        arsProxy = null;
    }

    static String buildPropertyName(String propertyName) {
        return ARSServiceProxy.class.getName() + "." + propertyName;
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
    public ARSResponse lookupARSStoreLicense( String storeNhinString ) {
        // See if this store and product are already in the cache
        ARSResponse arsResponse = authCache.get(storeNhinString);
        if (arsResponse != null) {
            if(log.isInfoEnabled()) {
                log.info("ARS cache hit!: " + storeNhinString);
            }
        } else {
            //not in cache!  fetch!
            StoreLicenseInfoResponse licenseResponse = callArsLicenseService(storeNhinString, null);
            if( licenseResponse != null ) {
                if( "success".equals(licenseResponse.getStatus()) ) {
                    arsResponse = cacheResponse( licenseResponse );
                } else {
                    if( log.isInfoEnabled() ) {
                        log.info("Failed to look up license info for store "
                                + storeNhinString + " at url " + findCurrentArsUrl()
                                + ": " + licenseResponse.getErrorMessage());
                    }
                }
            }
        }
        return arsResponse;
    }

    private String findCurrentArsUrl() {
        return (arsProxy == null || ! (arsProxy instanceof ArsProxyUtil)) ? ""
                : ((ArsProxyUtil)arsProxy).getArsUrl();
    }

    /**
     * Get the ARS security information for the given sha1 certificate thumbprint.
     * First check if it is cached from a previous call. If not, call ARS to
     * retrieve a StoreLicenseInfoRequest with the correct security settings.
     *
     * @param sha1 certificate thumbprint from header.
     * @return String array with chain and store Nhin ids or null if not found
     */
    @Override
    public String[] lookupARSStoreId( String sha1 ) {
        String[] arsIds = idCache.get( sha1 );
        if( arsIds == null ) {
            if( log.isDebugEnabled() ) {
                log.debug("Calling ARS for id lookup for thumbprint " + sha1);
            }
            StoreLicenseInfoResponse licenseResponse = callArsLicenseService(null, sha1);
            if( licenseResponse != null ) {
                if( "success".equals(licenseResponse.getStatus()) ) {
                    arsIds = cacheIds( licenseResponse.getStore(), sha1 );
                    cacheResponse( licenseResponse );
                } else {
                    if( log.isInfoEnabled() ) {
                        log.info("Failed to look up ids for thumbprint "
                                + sha1 + " at url " + findCurrentArsUrl()
                                + ": " + licenseResponse.getErrorMessage());
                    }
                }
            }
        } else {
            log.debug("Found ids in cache");
        }
        return arsIds;
    }

    /**
     * Make an HTTP call to ARS to retrieve security information.
     * One or the other of the two parameters must be specified for the call to work.
     *
     * @param storeNhinId Store Nhin id or null if not available
     * @param sha1 Store certificate thumbprint or null if not available
     * @return StoreLicenseInfoResponse for specified store
     */
    protected StoreLicenseInfoResponse callArsLicenseService( String storeNhinId, String sha1 ) {
        String requestXml = buildArsLicenseRequestXml(storeNhinId,null, sha1);
        StoreLicenseInfoResponse response = (StoreLicenseInfoResponse) callArsService(requestXml);
        return response;
    }

    /**
     * Make an HTTP call to ARS to retrieve the communication restrictions. 
     * @return CommRestrictionsResponse
     */
    protected CommRestrictionsResponse callArsRestrictionService() {
        String requestXml = String.format(commRestrictionRequestMessageFormat, DateConversion.dateSerialize(new Date()), arsMessageVersion);
        CommRestrictionsResponse response = (CommRestrictionsResponse) callArsService(requestXml);
        return response;
    }
    
    /**
     * Make an HTTP call to ARS using the given request xml. 
     * @param requestXml
     * @return response
     */
    protected AbstractResponse callArsService(String requestXml) {
        int tryCount = 0;
        int arsUrlCount = ARSUrlManager.getArsUrls().length;
        while( tryCount < arsUrlCount ) {
            try {
                obtainUrl( tryCount > 0 );
                AbstractResponse response = (AbstractResponse) callArsProxy(requestXml);
                if( response != null ) {
                    return response;
                }
            } catch (Exception e) {
                log.error("Exception calling ARS at url "
                        + findCurrentArsUrl() + ": ", e );
            }
            tryCount++;
        }
        return null;
    }

    /**
     * Call the ARS proxy to make an HTTP call to ARS to retrieve security information.
     *
     * @param requestXml StoreLicenseInfoRequest marshalled to XML to send to ARS
     * @return StoreLicenseInfoResponse for specified request
     */
    protected AbstractResponse callArsProxy( String requestXml ) {
        return arsProxy.callArsProxy( requestXml, arsBindingName );
    }

    private String buildArsLicenseRequestXml(String storeNhinId,String storeNpi, String sha1) {
        if( storeNhinId != null ) {
            if( log.isDebugEnabled() ) {
                log.debug("Requesting license info for store nhin id " + storeNhinId);
            }
            return String.format(licenseRequestByNhinIdMessageFormat, DateConversion.dateSerialize(new Date()), arsMessageVersion, storeNhinId);
        }
        //Check if Npi is present and build request to query store by Npi.Used by InventoryUpateRequest at Wso2.
        if( storeNpi != null ) {
            if( log.isDebugEnabled() ) {
                log.debug("Requesting license info for store Npi " + storeNpi);
            }
            return String.format(licenseRequestByNpiMessageFormat, DateConversion.dateSerialize(new Date()), arsMessageVersion, storeNpi);
        }
        
        if( log.isDebugEnabled() ) {
            log.debug("Requesting license info for sha1 " + sha1);
        }
        return String.format(licenseRequestBySha1MessageFormat, DateConversion.dateSerialize(new Date()), arsMessageVersion, sha1);
    }

    private void obtainUrl( boolean isRetry ) throws IOException {
        arsProxy.setArsUrl( ARSUrlManager.getNextArsUrl( isRetry ) );
    }

    protected ARSResponse cacheResponse( StoreLicenseInfoResponse licenseResponse ) {
        StoreData store = licenseResponse.getStore();
        if( store != null ) {
            ARSResponse arsResponse = new ARSResponse(licenseResponse);
            authCache.set(store.getNhinid(), arsResponse);
            return arsResponse;
        }
        return null; // not cached
    }

    protected String[] cacheIds( StoreData store, String sha1 ) {
        if( store != null && sha1 != null ) {
            String[] arsIds = new String[2];
            arsIds[IARSIdCache.STORE_NHIN_ID_INDEX] = store.getNhinid();
            arsIds[IARSIdCache.CHAIN_NHIN_ID_INDEX] = store.getChainNhinid();
            idCache.set( sha1, arsIds );
            return arsIds;
        }
        return null; // not cached
    }

    /**
     * Clear all entries in the ID cache
     */
    @Override
    public void clearIdCache() {
        idCache.clear();
    }

    /**
     * Clear all entries in the License cache
     */
    @Override
    public void clearLicenseCache() {
        authCache.clear();
    }

    /**
     * Refresh the current ARS restrictions in their entirety.
     * Calls out to ARS to get the current set of restrictions
     * and updates the cache.  No changes are made if the request
     * to ARS fails.
     */
    @Override
    public void refreshARSCommRestrictions() {
        CommRestrictionsResponse response = callArsRestrictionService();
        if( response != null ) {
            if( "success".equals(response.getStatus()) ) {
                crCache.update(response);

            } else {
                if( log.isInfoEnabled() ) {
                    log.info("Failed to look up comm restrictions at url " 
                            + findCurrentArsUrl()
                            + ": " + response.getErrorMessage());
                }
            }
        }
    }

    /**
     * Determine whether communication is enabled for a given product/vendor.
     * Returns true if communications are enabled for given product/vendor combination.
     * Returns false if communications are disabled for given product/vendor combination.
     * Product and vendor are both required in order to determine status.  If either
     * is missing default to enabled
     * @param product
     * @param vendor
     * @return true if enabled, false if disabled
     */
    @Override
    public boolean isCommunicationEnabled(String product, String vendor) {
        if (product == null || product.trim().isEmpty()) {
            log.error("Product not present, cannot determine communication restrictions, defaulting to enabled");
            return true;
        }
        if (vendor == null || vendor.trim().isEmpty()) {
            log.error("Vendor not present, cannot determine communication restrictions, defaulting to enabled");
            return true;
        }
        String commResKey = product + "." + vendor;
        if (crCache.contains(commResKey)) {
            return false;
        }
        else {
            return true;
        }
    }

	@Override
	public ARSResponse lookupARSStoreLicenseByNpi(String storeNpi) {
		// See if this store and product are already in the cache
        ARSResponse arsResponse = authCache.get(storeNpi);
        if (arsResponse != null) {
            if(log.isInfoEnabled()) {
                log.info("ARS cache hit!: " + storeNpi);
            }
        } else {
            //not in cache!  fetch!
        	String requestXml = buildArsLicenseRequestXml(null, storeNpi, null);
        	StoreLicenseInfoResponse response = (StoreLicenseInfoResponse) callArsService(requestXml);
            if( response != null ) {
                if( "success".equals(response.getStatus()) ) {
                    arsResponse = cacheNpiResponse( response );
                } else {
                    if( log.isInfoEnabled() ) {
                        log.info("Failed to look up license info for store "
                                + storeNpi + " at url " + findCurrentArsUrl()
                                + ": " + response.getErrorMessage());
                    }
                }
            }
        }
        return arsResponse;
	}

	/**
	 * Cache store license response queried by NPI .
	 * Assuming that two stores can never have same NPI as NHINID of other store and vice versa.
	 * Adding NPI as key in auth cache. 
	 * @param licenseResponse
	 * @return ARSResponse
	 */
	protected ARSResponse cacheNpiResponse( StoreLicenseInfoResponse licenseResponse ) {
        StoreData store = licenseResponse.getStore();
        if( store != null ) {
            ARSResponse arsResponse = new ARSResponse(licenseResponse);
            authCache.set(store.getNpi(), arsResponse);
            return arsResponse;
        }
        return null; // not cached
    }
}
