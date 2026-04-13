package com.tus.apigateway.filter;

import java.util.Collections;
import java.util.Enumeration;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

public class CorrelationIdRequestWrapper extends HttpServletRequestWrapper {

    private final String correlationId;
    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    public CorrelationIdRequestWrapper(HttpServletRequest request, String correlationId) {
        super(request);
        this.correlationId = correlationId;
    }

    @Override
    public String getHeader(String name) {
        if (CORRELATION_ID_HEADER.equalsIgnoreCase(name)) {
            return correlationId;
        }
        return super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
        if (CORRELATION_ID_HEADER.equalsIgnoreCase(name)) {
            return Collections.enumeration(Collections.singletonList(correlationId));
        }
        return super.getHeaders(name);
    }
}