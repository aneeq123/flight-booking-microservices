package com.tus.bookingservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import com.tus.bookingservice.dto.FlightResponse;
import com.tus.bookingservice.exception.FlightNotFoundException;
import com.tus.bookingservice.exception.FlightServiceUnavailableException;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.servlet.http.HttpServletRequest;

@Component
public class FlightClient {

    private static final Logger logger = LoggerFactory.getLogger(FlightClient.class);
    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    private final RestTemplate restTemplate;
    private final HttpServletRequest httpServletRequest;

    public FlightClient(RestTemplate restTemplate, HttpServletRequest httpServletRequest) {
        this.restTemplate = restTemplate;
        this.httpServletRequest = httpServletRequest;
    }

    @Retry(name = "flightService", fallbackMethod = "getFlightByIdFallback")
    @CircuitBreaker(name = "flightService", fallbackMethod = "getFlightByIdFallback")
    public FlightResponse getFlightById(Long flightId) {
        String url = "http://FLIGHT-SERVICE/api/flights/{id}";

        try {
            String correlationId = httpServletRequest.getHeader(CORRELATION_ID_HEADER);

            HttpHeaders headers = new HttpHeaders();
            if (correlationId != null && !correlationId.isBlank()) {
                headers.set(CORRELATION_ID_HEADER, correlationId);
            }

            logger.info("Booking-service calling Flight-service: flightId={}, correlationId={}",
                    flightId, correlationId);

            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<FlightResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    FlightResponse.class,
                    flightId
            );

            return response.getBody();

        } catch (HttpClientErrorException.NotFound ex) {
            throw new FlightNotFoundException("Flight not found with id: " + flightId);
        } catch (ResourceAccessException ex) {
            throw new FlightServiceUnavailableException("Flight service is currently unavailable");
        }
    }

    public FlightResponse getFlightByIdFallback(Long flightId, Throwable throwable) {
        if (throwable instanceof FlightNotFoundException) {
            throw (FlightNotFoundException) throwable;
        }

        throw new FlightServiceUnavailableException(
                "Flight service is temporarily unavailable. Please try again later."
        );
    }
}