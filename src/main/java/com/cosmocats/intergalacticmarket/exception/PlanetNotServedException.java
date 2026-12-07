package com.cosmocats.intergalacticmarket.exception;

public class PlanetNotServedException extends RuntimeException {
    public PlanetNotServedException(String planet) {
        super("Delivery to planet " + planet + " is not available");
    }
}
