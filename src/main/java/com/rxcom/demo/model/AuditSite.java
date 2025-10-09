package com.rxcom.demo.model;

public class AuditSite {
    private final String applicationId;
    private final String sourceService, sourceAction;
    private final String destinationService, destinationAction;
    private final String destinationURL;
    private final String operation;

    public AuditSite(String applicationId,
                     String sourceService, String sourceAction,
                     String destinationService, String destinationAction,
                     String destinationURL, String operation) {
        this.applicationId = applicationId;
        this.sourceService = sourceService;
        this.sourceAction = sourceAction;
        this.destinationService = destinationService;
        this.destinationAction = destinationAction;
        this.destinationURL = destinationURL;
        this.operation = operation;
    }

    // Getters
    public String getApplicationId() { return applicationId; }
    public String getSourceService() { return sourceService; }
    public String getSourceAction() { return sourceAction; }
    public String getDestinationService() { return destinationService; }
    public String getDestinationAction() { return destinationAction; }
    public String getDestinationURL() { return destinationURL; }
    public String getOperation() { return operation; }
}
