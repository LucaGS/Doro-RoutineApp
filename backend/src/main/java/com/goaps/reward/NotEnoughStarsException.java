package com.goaps.reward;

public class NotEnoughStarsException extends RuntimeException {
    public NotEnoughStarsException() {
        super("Nicht genug Sterne");
    }
}
