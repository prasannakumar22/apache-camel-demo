package com.rxcom.demo.processor.verification;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

    }
}
