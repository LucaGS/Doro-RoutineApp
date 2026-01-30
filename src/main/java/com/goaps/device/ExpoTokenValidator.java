package com.goaps.device;

public final class ExpoTokenValidator {
    private static final String PREFIX = "ExpoPushToken[";

    private ExpoTokenValidator() {
    }

    public static boolean isExpoPushToken(String token) {
        return token != null && token.startsWith(PREFIX);
    }
}
