package com.rxcom.demo.security.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

/**
 * Default security strategy. Validates headers for format and ARS license match.
 * Requires either a header with client certificate subject giving a chain and
 * store id that match values in ARS, or a header with an sha1 certificate
 * thumbprint matching a value in the ARS database.
 *
 * @author bhelm
 */
public class DefaultPDXCSSecurityStrategy implements PDXCSSecurityStrategy {

    private static Log log = LogFactory.getLog(DefaultPDXCSSecurityStrategy.class);

    private ISecurityService securityService;

    public DefaultPDXCSSecurityStrategy() {
        this( SecurityServiceFactory.createSecurityService() );
    }

    public DefaultPDXCSSecurityStrategy( ISecurityService securityService ) {
        setSecurityService( securityService );
    }

    /**
     * Validate that the header list contains headers with the security values
     * we require to be added by the F5 when HTTP requests enter out network.
     * Return object contains an isValid() method and a getError() method
     * and will indicate if validation fails. If validation is successful,
     * the returned security settings instance will be initialized with
     * the store and chain id for the incoming request.
     *
     * @param headers Headers from an HTTP request
     * @param isEprSecurityFormat true for header in store-chain format, false for chain-store.
     * @param headerFilter IHeaderFilter instance, or null for no filtering.
     * @return PDXCSSecuritySettings instance with Nhin Ids or error indication
     */
    @Override
    public PDXCSSecuritySettings validateSecurityHeaders( Map<String, Object> headers,
            boolean isEprSecurityFormat, IHeaderFilter headerFilter )
    {
        PDXCSSecuritySettings settings;
        if( headerFilter != null ) {
            headers = applyRequestHeaderFilter( headers, headerFilter );
        }
        if( headers != null && ! headers.isEmpty() ) {
            String clientCertSubject = findProperty( headers, PDXCSSecurityConstants.SECURITY_HEADER_KEY_F5 );
            if( clientCertSubject == null ) {
                clientCertSubject = findProperty( headers, PDXCSSecurityConstants.SECURITY_HEADER_KEY_CISCO );
            }
            String sha1Key = findProperty( headers, PDXCSSecurityConstants.SHA1_THUMBPRINT_HEADER_KEY );
            settings = parseSecurityInformation( clientCertSubject, sha1Key, isEprSecurityFormat );
            if( settings.isValid() && clientCertSubject == null ) {
                addSecurityHeader( settings, headers, isEprSecurityFormat );
            }
        } else {
            settings = new PDXCSSecuritySettings();
            settings.setError("Headers must not be null or empty.");
        }
        return settings;
    }

    public Map<String,Object> filterResponseHeaders( Map<String,Object> headers, IHeaderFilter headerFilter ) {
        if( headerFilter != null ) {
            headers = applyResponseHeaderFilter( headers, headerFilter );
        }
        return headers;
    }

    /**
     * Validate that the given subject is a PDX chain-store formatted name.
     * We format self-signed certificate with chain and store nhin ids.
     *
     * @param subject Subject to validate for format
     * @return true if subject has chain and store ids in the proper format, false otherwise
     */
    public boolean validateCertSubjectFormat( String subject ) {
        PDXCSSecuritySettings settings = new PDXCSSecuritySettings();
        boolean hasCertSubject = subject != null && ! subject.isEmpty();
        if( ! hasCertSubject ) {
            return false;
        }
        String certSubjectValue = findCommonNameValueAndCheckForTestCert( subject, settings );
        if( certSubjectValue == null ) {
            return false;
        }
        if( certSubjectValue.startsWith( "V:" ) ) {
            return isValidVendorCert(certSubjectValue, settings);
        }
        // EPR format does not matter, we are just validating two longs
        return parseCertSubject( certSubjectValue, false, settings );
    }

    private Map<String, Object> applyRequestHeaderFilter( Map<String, Object> headers, IHeaderFilter headerFilter ) {
        if (headers == null) {
            headers = new HashMap<String,Object>();
        }
        headerFilter.setRequestHeaders( headers );
        return headers;
    }

    private Map<String, Object> applyResponseHeaderFilter( Map<String, Object> headers, IHeaderFilter headerFilter ) {
        if (headers == null) {
            headers = new HashMap<String,Object>();
        }
        headerFilter.setResponseHeaders( headers );
        return headers;
    }

    private void addSecurityHeader( PDXCSSecuritySettings settings, Map<String, Object> headers, boolean isEprSecurityFormat ) {
        StringBuilder sb = new StringBuilder(30);
        String firstVal = settings.getChainId();
        String secondVal = settings.getNhinId();
        if( isEprSecurityFormat  ) {
            String tmp = firstVal;
            firstVal = secondVal;
            secondVal = tmp;
        }
        sb.append("CN=").append( firstVal ).append('-').append( secondVal );
        // assume not test if coming in as thumbprint
        String headerVal = sb.toString();
        headers.put( PDXCSSecurityConstants.SECURITY_HEADER_KEY_F5, headerVal );
        headers.put( PDXCSSecurityConstants.SECURITY_HEADER_KEY_CISCO, headerVal );
    }

    private String findProperty( Map<String, Object> headers, String key ) {
        String val = (String) headers.get(key);
        if( val == null ) {
            val = (String) headers.get(key.toLowerCase());
        }
        return val;
    }

    protected PDXCSSecuritySettings parseSecurityInformation( String clientCertSubject, String sha1Key, boolean isEprSecurityFormat ) {

        PDXCSSecuritySettings settings = new PDXCSSecuritySettings();
        boolean valid = false;
        try  {
            boolean hasSha1Key = sha1Key != null && ! sha1Key.trim().isEmpty();
            boolean hasCertSubject = clientCertSubject != null && ! clientCertSubject.trim().isEmpty();
            String certSubjectValue = null;
            if( hasCertSubject ) {
                certSubjectValue = findCommonNameValueAndCheckForTestCert( clientCertSubject, settings );
            } else if( ! hasSha1Key ) {
                settings.setError("Missing or invalid security information.");
            }
            if( certSubjectValue != null ) {
                if( certSubjectValue.startsWith( "V:" ) ) {
                    isValidVendorCert(certSubjectValue, settings);
                    return settings; // done processing vendor cert whether valid or not
                }
            } else {
                hasCertSubject = false;
            }
            if ( hasSha1Key ) {
                if (log.isDebugEnabled()) {
                    log.debug("Attempting to get security information from sha1 header: " + sha1Key);
                }
                valid = parseSha1SecurityInformation( sha1Key, settings );
            }
            if ( ! valid && hasCertSubject ) {
                if (log.isDebugEnabled()) {
                    log.debug("Unable to get nhin id from sha1. Error message was \"" + settings.getError() + "\"");
                    log.debug("Getting security information from cert subject header.");
                }
                valid = parseCertSubject( certSubjectValue, isEprSecurityFormat, settings );
            }
        } catch (Throwable t) {
            log.error( "Unable to parse security information", t );
            settings.setError("Unable to parse security information: " + t.getMessage());
        }
        if( valid ) {
            if( log.isInfoEnabled() ) {
                log.info( "Security information was properly parsed: client:"
                        + settings.getNhinId() + "/ chain: " + settings.getChainId() );
            }
        } else {
            log.error( "Missing or invalid security information", new RuntimeException( settings.getError() ) );
        }
        return settings;
    }

    protected String findCommonNameValueAndCheckForTestCert( String clientCertSubject, PDXCSSecuritySettings settings ) {
        // Verify the structure of the incoming security information.
        clientCertSubject = clientCertSubject.trim();
        String upperedClientCertSubject = clientCertSubject.toUpperCase();
        int cnIndex = upperedClientCertSubject.indexOf("CN=");
        if (cnIndex == -1) {
            log.debug( "Security information not found, common name missing, trying sha1...");
            settings.setError("Missing or invalid security information.");
            return null;
        }
        // Grab everything after the equals sign
        String securityValue = clientCertSubject.substring(cnIndex+3);   // just after the "CN="
        // See if there is a "T" flag on the end
        if( upperedClientCertSubject.endsWith(":T") ) {
            settings.setTest( true );

            // Remove the :T from the end of the working securityValue
            securityValue = securityValue.substring(0, securityValue.length()-2);
        } else {
            // No ":T" ... then this is a production certificate.
            settings.setTest( false );
        }
        return securityValue;
    }

    protected boolean parseSha1SecurityInformation( String sha1, PDXCSSecuritySettings settings ) {
        log.info("Retrieving nhin id for SHA1 key: " + sha1);

        String[] arsIds = securityService.lookupARSStoreId( sha1 );
        if (arsIds == null) {
            settings.setError("Unable to reach ARS to determine nhin id from sha1 hash.");
            return false;
        }
        settings.setNhinId( arsIds[IARSIdCache.STORE_NHIN_ID_INDEX] );
        settings.setChainId( arsIds[IARSIdCache.CHAIN_NHIN_ID_INDEX] );
        settings.setValid(true);
        settings.setError(null);
        return true;
    }

    private boolean isValidVendorCert(String certSubjectValue, PDXCSSecuritySettings settings) {
        if( parseVendorCertSubject( certSubjectValue.substring(2), settings ) ) {
            if( log.isInfoEnabled() ) {
                log.info( "Vendor Security information was properly parsed: client:"
                        + settings.getNhinId() );
            }
            return true;
        }
        return false;
    }

    private boolean parseVendorCertSubject( String securityValue, PDXCSSecuritySettings settings ) {
        if( securityValue.length() == 0 ) {
            String msg = "Security information associated with this message is improperly formatted.  No vendor security value fields found.";
            log.error( msg, new RuntimeException());
            settings.setError( msg );
            return false;
        }
        String error = validateInteger( securityValue, "nhin" );
        if( error != null ) {
            settings.setError(error);
            return false;
        }
        settings.setNhinId( securityValue );
        settings.setValid( true );
        return true;
    }

    private boolean parseCertSubject( String securityValue, boolean isEprSecurityFormat, PDXCSSecuritySettings settings ) {

        List<String> securityValues = parseSubjectSecurityValues( securityValue );

        // If there are not 2 fields, then cert is not chain-store or store-chain format
        if (securityValues.size() != 2) {
            String msg = "Security information associated with this message is not store-chain or chain-store format.";
            if (log.isDebugEnabled()) {
                log.debug( msg );
            }
            settings.setError( msg );
            return false;
        }

        int chainIndex = 0, storeIndex = 1; // non-EPR format (ARS)
        if( isEprSecurityFormat ) {
            chainIndex = 1;
            storeIndex = 0;
        }

        String storeVal = securityValues.get( storeIndex );
        String error = validateInteger( storeVal, "nhin" );
        if( error != null ) {
            settings.setError(error);
            return false;
        }
        settings.setNhinId( storeVal );

        String chainVal = securityValues.get( chainIndex );
        error = validateInteger( chainVal, "chain" );
        if( error != null ) {
            settings.setError(error);
            return false;
        }
        settings.setChainId( chainVal );
        settings.setValid( true );
        return true;
    }

    private List<String> parseSubjectSecurityValues( String securityValue ) {

        List<String> securityValues = new ArrayList<String>(2);

        // Split based on "-"
        String[] values = securityValue.split("-");

        // Remove nulls (accidental leading dashes)
        for( String val : values ) {
            if( val != null && ! val.isEmpty() ) {
                securityValues.add( val );
            }
        }
        return securityValues;
    }

    private String validateInteger( String id, String name ) {
        if( id.indexOf('.') != -1) {
            return String.format("Invalid %s id with '.' character: %s", name, id);
        }
        try {
            Integer.parseInt( id );
        } catch (NumberFormatException ex) {
            return String.format("Invalid %s id: %s", name, id);
        }
        return null; // no error
    }

    public ISecurityService getSecurityService() {
        return securityService;
    }

    public void setSecurityService(ISecurityService securityService) {
        this.securityService = securityService;
    }
}
