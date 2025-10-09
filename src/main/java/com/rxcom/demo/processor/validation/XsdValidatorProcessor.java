package com.rxcom.demo.processor.validation;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;

import javax.xml.XMLConstants;
import javax.xml.transform.Source;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
@Component // Marks this class as a Spring-managed bean
public class XsdValidatorProcessor implements Processor {

    private final ResourceLoader resourceLoader;

    // Constructor injection for ResourceLoader
    public XsdValidatorProcessor(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    @Override
    public void process(Exchange exchange) throws Exception {
        // Get the XML body from the incoming message
        String body = exchange.getIn().getBody(String.class);
        if (body == null) {
            throw new IllegalArgumentException("Message body is null and cannot be validated.");
        }

        // Get the resource paths from exchange properties (set by the main route)
        // These should now be full Spring resource paths (e.g., "classpath:xsd/v1/RxcomPatientWS.xsd")
        String xsdMainResourcePath = exchange.getProperty("xsdMainResourcePath", String.class);
        String xsdStateResourcePath = exchange.getProperty("xsdStateResourcePath", String.class);

        if (xsdMainResourcePath == null || xsdStateResourcePath == null) {
            throw new IllegalStateException("XSD resource paths (xsdMainResourcePath, xsdStateResourcePath) not found in exchange properties.");
        }

        // Use Spring's ResourceLoader to get the Resource objects
        Resource mainXsdResource = resourceLoader.getResource(xsdMainResourcePath);
        Resource stateXsdResource = resourceLoader.getResource(xsdStateResourcePath);

        if (!mainXsdResource.exists() || !stateXsdResource.exists()) {
            throw new IOException("Could not load XSD resource for validation. Path(s): " + xsdMainResourcePath + ", " + xsdStateResourcePath);
        }

        // Get input streams for the XSD files
        InputStream mainXsdStream = mainXsdResource.getInputStream();
        InputStream stateXsdStream = stateXsdResource.getInputStream();

        // Create the SchemaFactory for W3C XML Schema
        SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);

        // Prepare the Source objects for the main XSD and the imported State XSD
        Source[] schemaSources = {
                new StreamSource(mainXsdStream),
                new StreamSource(stateXsdStream)
        };

        // Compile the schema from the provided sources
        Schema schema = factory.newSchema(schemaSources);

        // Create a validator instance for the compiled schema
        Validator validator = schema.newValidator();

        // Validate the incoming XML body
        // This call will throw a SAXException (wrapped in ValidationException) if validation fails
        validator.validate(new StreamSource(new StringReader(body)));

        // If validation passes, the method completes successfully.
        // If it fails, the exception will be caught by the Camel route's doCatch block.
        // Close streams explicitly or rely on the StreamSource implementation to close them during validation.
        // It's generally safer to close them explicitly if you control their lifecycle here.
        mainXsdStream.close();
        stateXsdStream.close();
    }
}