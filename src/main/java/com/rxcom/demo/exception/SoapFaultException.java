package com.rxcom.demo.exception;

public class SoapFaultException extends RuntimeException {
    public SoapFaultException(String message) { super(message); }
}
