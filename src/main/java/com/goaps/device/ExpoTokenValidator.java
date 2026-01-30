package com.goaps.device;

public final class ExpoTokenValidator {
    private static final String EXPO_PREFIX = "ExpoPushToken[";
    private static final String EXPONENT_PREFIX = "ExponentPushToken[";

    private ExpoTokenValidator() {
    }

    public static boolean isExpoPushToken(String token) {
        if (token == null) return false;
        return token.startsWith(EXPO_PREFIX) || token.startsWith(EXPONENT_PREFIX);
    }
}
