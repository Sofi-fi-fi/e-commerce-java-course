package com.cosmocats.intergalacticmarket.exception;

/**
 * The delivery service is down, overloaded or unreachable - the same request may succeed later.
 */
public class DeliveryServiceUnavailableException extends RuntimeException {
    public DeliveryServiceUnavailableException(String message) {
        super(message);
    }

    public DeliveryServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
