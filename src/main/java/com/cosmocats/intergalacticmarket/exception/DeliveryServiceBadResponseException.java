package com.cosmocats.intergalacticmarket.exception;

/**
 * The delivery service answered, but the answer cannot be used - repeating the request will not help.
 */
public class DeliveryServiceBadResponseException extends RuntimeException {
    public DeliveryServiceBadResponseException(String message) {
        super(message);
    }

    public DeliveryServiceBadResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
