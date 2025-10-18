package com.rxcom.demo.processor.verification;

import com.rxcom.demo.security.service.CamelSecurityService;
import com.rxcom.demo.security.service.ISecurityService;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UnsupportedEncodingException;
import java.util.Map;

@Component
public class ArsVerificationProcessor implements Processor {

    private static final Logger log = LoggerFactory.getLogger(ArsVerificationProcessor.class);
    public static final String ARS_OBF_KEY_FILE = "ars.obfKeyFile";
    public static final String DEFAULT_ARS_OBF_NAME = "clientVendorKey.obf";

    private String productName;
    private boolean addMultipleVendorTransportHeaders;
    private static String arsObfKeyFile;
    private static String arsObfKey;


    @Override
    public void process(Exchange exchange) throws Exception {
        try {
            if( CamelSecurityService.isNeedArsUrlReset() ) {
                CamelSecurityService.checkARSEndpointOverride((String) exchange.getProperty("ENVIRONMENT") );
            }
            String storeNhinString = validateNhinIdAvailable(exchange);
            if( storeNhinString != null ) {
                ARSResponse arsResponse = getSecurityService().lookupARSStoreLicense( storeNhinString );
                processResponse( exchange, arsResponse );
            }
        } catch( Throwable t ) {
            log.error( "Code fault: " + t.getMessage() , t );
            WSO2BusUtility.signalFault(exchange, "Code fault: " + t.getMessage());
        }
      //  return true;
    }

    private String validateNhinIdAvailable( Exchange exchange ) {
        Object storeNhin = exchange.getProperty(PDXConstants.RXCOM_SECURITY_CLIENT_KEY);
        String storeNhinString = storeNhin == null ? null : storeNhin.toString();

        if( storeNhinString == null ) {
            log.error( "Missing Rx.com client security information.  Please ensure that the RxComSecurityMediator is on the bus in front of this component." , new RuntimeException());
            WSO2BusUtility.signalFault(exchange, "Missing Rx.com client security information.  Please ensure that the RxComSecurityMediator is on the bus in front of this component." );
            return null;
        }

        String arsProductString = getProduct(exchange);

        if( arsProductString == null || arsProductString.length() == 0 ) {
            log.error( "Message context " + PDXConstants.ARS_ENDPOINT_PRODUCT_NAME + " property or bean property 'productName' property has not been set.", new RuntimeException());
            WSO2BusUtility.signalFault(exchange, "Exchange " +
                    PDXConstants.ARS_ENDPOINT_PRODUCT_NAME + " property or bean property 'productName' property has not been set." );
            return null;
        }
        return storeNhinString;
    }

    protected void processResponse( Exchange exchange, ARSResponse arsResponse) {
        if( arsResponse == null
                || arsResponse.isResponseNull()
                || arsResponse.isResponseFailed()
                || arsResponse.isNoProductsListed())
        {
            String message = "Unable to obtain the store's authorization state for product '" + getProduct(exchange) + "'.";
            log.error(message, new RuntimeException());
            WSO2BusUtility.signalFault(exchange, message);
            return;
        }
        String arsChainId = arsResponse.getChainId();
        String headerChainId = (String)exchange.getProperty(PDXConstants.RXCOM_SECURITY_CHAIN_KEY);
        if( arsChainId != null && ! arsChainId.equals(headerChainId) ) {
            String message = String.format("The requested chain %s does not match the store chain %s.", headerChainId, arsChainId);
            log.error(message);
            WSO2BusUtility.signalFault(exchange, message);
            return;
        }
        if( ! arsResponse.isProductAuthorized( getProduct(exchange) ) ) {
            String message = "The requested store is not authorized for the product '" + getProduct(exchange) + "'.";
            log.error(message);
            WSO2BusUtility.signalFault(exchange, message);
            return;
        }
        List<VendorData> vendorsForProduct = arsResponse.getVendorsForProduct(getProduct(exchange));
        if( vendorsForProduct != null && ! vendorsForProduct.isEmpty() ) {
            processVendors( exchange, vendorsForProduct );
        }
        exchange.setProperty(PDXConstants.NCPDP, arsResponse.getNcpdp());
        exchange.setProperty(PDXConstants.NPI, arsResponse.getNpi());
        exchange.setProperty(PDXConstants.STORE_NAME, arsResponse.getPharmacyName());
        exchange.setProperty(PDXConstants.STORE_STATE, arsResponse.getPharmacyState());
        exchange.setProperty(PDXConstants.AUTH_KEY, arsObfKey);
    }

    private void processVendors( Exchange exchange, List<VendorData> vendorsForProduct ) {
        String vendorIdForProduct = vendorsForProduct.get(0).getVendorId();
        if( vendorIdForProduct != null ) {
            exchange.setProperty( PDXConstants.ARS_PRODUCT_VENDOR, vendorIdForProduct );
        }
        String vendorNameForProduct = vendorsForProduct.get(0).getVendorName();
        if( vendorNameForProduct != null ) {
            exchange.setProperty( PDXConstants.ARS_PRODUCT_VENDOR_NAME, vendorNameForProduct );
        }

        String vendorNhinId = vendorsForProduct.get(0).getVendorNhinId();
        if(vendorNhinId != null){
            exchange.setProperty( PDXConstants.ARS_PRODUCT_VENDOR_NHIN_ID, vendorNhinId );
        }

        String userId = vendorsForProduct.get(0).getVendorUser();
        if(userId != null) {
            exchange.setProperty(PDXConstants.USER_ID, userId);
        }
        String passPhrase = vendorsForProduct.get(0).getVendorPassphrase();
        if(passPhrase != null) {
            exchange.setProperty(PDXConstants.PASS_PHRASE, passPhrase);
        }

        if( isAddMultipleVendorTransportHeaders() ) {
            Map<String,Object> transportHeaders = WSO2BusUtility.getTransportHeaders( exchange );
            if( transportHeaders != null ) {
                StringBuilder vendorNameList = new StringBuilder();
                for( VendorData vendor : vendorsForProduct ) {
                    String vName = vendor.getVendorName();
                    if( vendorNameList.length() > 0 ) vendorNameList.append(",");
                    vendorNameList.append( vName );
                    transportHeaders.put( PDXConstants.ARS_VENDOR_BASE + vName + ".id", vendor.getVendorId() );
                    String vUrl = vendor.getVendorUrl();
                    if( vUrl != null && vUrl.length() > 0 ){
                        transportHeaders.put( PDXConstants.ARS_VENDOR_BASE + vName + ".url", vUrl );
                    }
                    SingleSignOnType vSsoType = vendor.getSsoType();
                    if (vSsoType != null) {
                        transportHeaders.put(PDXConstants.ARS_VENDOR_BASE + vName + ".ssoType", vSsoType.name());
                    }
                }
                transportHeaders.put( PDXConstants.ARS_VENDOR_NAME_LIST, vendorNameList.toString() );
            }
        }
        else {
            SingleSignOnType vendorSingleSignOnType = vendorsForProduct.get(0).getSsoType();
            if ( vendorSingleSignOnType != null ) {
                exchange.setProperty(PDXConstants.ARS_PRODUCT_VENDOR_SSO_TYPE, vendorSingleSignOnType.name());
            }
        }
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    /* package - unit testing */ void resetCache() {
        getSecurityService().clearLicenseCache();
        getSecurityService().clearIdCache();
    }

    public ISecurityService getSecurityService() {
        return CamelSecurityService.getSecurityService();
    }

    public boolean isAddMultipleVendorTransportHeaders() {
        return addMultipleVendorTransportHeaders;
    }

    public void setAddMultipleVendorTransportHeaders(boolean addMultipleVendorTransportHeaders) {
        this.addMultipleVendorTransportHeaders = addMultipleVendorTransportHeaders;
    }

    /**
     * There are 2 ways to provide product name to this mediator:
     * 1) Via productName property
     * 2) Via message context with context key = 'ARS_SECURITY_PRODUCT'
     * This routine is used to figure out the product name from 2 sources.
     * The productName provided via property setting will take a president.
     */
    protected String getProduct(Exchange exchange){
        Object arsProduct = productName != null ? productName : exchange.getProperty(PDXConstants.ARS_ENDPOINT_PRODUCT_NAME);
        return arsProduct == null ? null : arsProduct.toString();
    }

    /**
     * Read the ObfuscationInputFile and return the Key
     *
     * @param arsObfKeyFile
     * @return
     */
    private static String  readObfuscationInputFile(String arsObfKeyFile) {
        String key = null;
        try {
            ObfuscationInputFile in = new ObfuscationInputFile(new RandomAccessFile(arsObfKeyFile, "r"));
            byte[] inBuffer = in.readBlock();
            in.close();

            key = new String(inBuffer, "UTF-8");
        } catch (FileNotFoundException e) {
            log.error("FileNotFoundException in readObfuscationInputFile", e);
        } catch (UnsupportedEncodingException e) {
            log.error("UnsupportedEncodingException in readObfuscationInputFile", e);
        } catch (IOException e) {
            log.error("IOException in readObfuscationInputFile", e);
        } catch (Exception e) {
            log.error("Exception on readObfuscationInputFile", e);
        }

        return key;
    }
}
