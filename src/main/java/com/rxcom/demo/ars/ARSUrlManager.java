package com.rxcom.demo.ars;


/**
 * Manage configured ARS urls.
 * 
 * @author bhelm
 */
public class ARSUrlManager {

    private static String[] arsUrls = DEFAULT_ARS_ENDPOINT_URL;
    private static boolean loadBalanceArsUrls = false;
    private static int arsConnectionTimeoutMs = DEFAULT_ARS_CONNECTION_TIMEOUT_MS;
    private static int arsReadTimeoutMs = DEFAULT_ARS_READ_TIMEOUT_MS;

    private static int arsUrlIndex = -1;
    private static boolean usingDefaultUrl = true;

    static void initializeProperties() {
        clearProperties();
        PDXCSSecurityProperties props = PDXCSSecurityProperties.getInstance();
        if( isUsingDefaultUrl() ) { // do not overwrite if explicitly set
            setArsUrls( props.getStringArrayProperty(
                    ARSServiceProxy.buildPropertyName( ARS_ENDPOINT_URL_KEY ), null) );
        }
        setArsConnectionTimeoutMs(props.getPropertyInt(
                ARSServiceProxy.buildPropertyName( ARS_CONNECTION_TIMEOUT_KEY ), DEFAULT_ARS_CONNECTION_TIMEOUT_MS));
        setArsReadTimeoutMs(props.getPropertyInt(
                ARSServiceProxy.buildPropertyName( ARS_READ_TIMEOUT_KEY ), DEFAULT_ARS_READ_TIMEOUT_MS));
        loadBalanceArsUrls = "true".equalsIgnoreCase( props.getProperty(
                ARSServiceProxy.buildPropertyName( ARS_LOAD_BALANCE_URLS_KEY ), "false"));
    }

    static void clearProperties() {
        setArsUrls( null );
        loadBalanceArsUrls = false;
        setArsConnectionTimeoutMs(DEFAULT_ARS_CONNECTION_TIMEOUT_MS);
        setArsReadTimeoutMs(DEFAULT_ARS_READ_TIMEOUT_MS);
    }

    static boolean hasMoreARSUrls(int count) {
        return arsUrls != null && arsUrls.length > count;
    }

    static boolean hasMultipleARSUrls() {
        return hasMoreARSUrls(1);
    }

    static String getNextArsUrl( boolean failover ) {
        String arsUrl;
        synchronized( arsUrls ) {
            if( failover || arsUrlIndex < 0 || (loadBalanceArsUrls && hasMultipleARSUrls()) ) {
                incrementArsUrlIndex();
            }
            arsUrl = arsUrls[ arsUrlIndex ];
        }
        return arsUrl;
    }

    private static void incrementArsUrlIndex() {
        arsUrlIndex++;
        if( ! hasMoreARSUrls(arsUrlIndex) ) {
            arsUrlIndex = 0;
        }
    }

    static int getArsConnectionTimeoutMs() {
        return arsConnectionTimeoutMs;
    }

    static void setArsConnectionTimeoutMs(int arsConnectionTimeoutMs) {
        ARSUrlManager.arsConnectionTimeoutMs = arsConnectionTimeoutMs;
    }

    static int getArsReadTimeoutMs() {
        return arsReadTimeoutMs;
    }

    static void setArsReadTimeoutMs(int arsReadTimeoutMs) {
        ARSUrlManager.arsReadTimeoutMs = arsReadTimeoutMs;
    }

    static String[] getArsUrls() {
        return arsUrls;
    }

    static void setArsUrls(String[] arsUrlsProp) {
        if( arsUrlsProp == null || arsUrlsProp.length == 0 ) {
            ARSUrlManager.arsUrls = DEFAULT_ARS_ENDPOINT_URL;
            usingDefaultUrl = true;
        } else {
            ARSUrlManager.arsUrls = arsUrlsProp;
            usingDefaultUrl = false;
        }
        arsUrlIndex = -1;
    }

    static boolean isUsingDefaultUrl() {
        return usingDefaultUrl;
    }
}
