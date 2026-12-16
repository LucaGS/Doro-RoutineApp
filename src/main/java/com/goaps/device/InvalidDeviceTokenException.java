package com.goaps.device;

public class InvalidDeviceTokenException extends RuntimeException {
    public InvalidDeviceTokenException() {
        super("Ungültiger Push-Token");
    }
}
