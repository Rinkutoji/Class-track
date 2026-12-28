package com.classtrack.exception;

import org.springframework.http.HttpStatus;

/** A request that is well formed but breaks a school rule. */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String message) {
        super(HttpStatus.BAD_REQUEST, "BUSINESS_RULE", message);
    }
}
