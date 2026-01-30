package com.goaps.device;

import java.util.regex.Pattern;

public final class ExpoTokenValidator {

    private static final Pattern EXPO_PATTERN = Pattern.compile("^ExpoPushToken\\[[A-Za-z0-9+\\/=.-]+]$");

    private ExpoTokenValidator() {
    }

    public static boolean isExpoPushToken(String token) {
        return token != null && EXPO_PATTERN.matcher(token.trim()).matches();
    }
}
