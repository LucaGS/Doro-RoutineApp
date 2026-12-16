package com.goaps.firebase;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class FirebaseConfigTests {

    @Test
    void decodeAcceptsPlainJson() {
        assertThat(FirebaseConfig.decode("  {\"type\":\"service_account\"}\n"))
                .isEqualTo("{\"type\":\"service_account\"}");
    }

    @Test
    void decodeAcceptsBase64() {
        String b64 = Base64.getEncoder().encodeToString("{\"a\":1}".getBytes(StandardCharsets.UTF_8));
        assertThat(FirebaseConfig.decode(b64)).isEqualTo("{\"a\":1}");
    }

    @Test
    void decodeTreatsBlankAsUnset() {
        assertThat(FirebaseConfig.decode(null)).isEmpty();
        assertThat(FirebaseConfig.decode("   ")).isEmpty();
    }

    @Test
    void missingOrInvalidConfigDisablesFirebaseWithoutFailing() {
        FirebaseConfig missing = new FirebaseConfig("");
        missing.initialize();
        assertThat(missing.isEnabled()).isFalse();
        assertThat(missing.messaging()).isEmpty();

        FirebaseConfig invalid = new FirebaseConfig("{\"type\":\"service_account\"}");
        invalid.initialize();
        assertThat(invalid.isEnabled()).isFalse();

        FirebaseConfig garbage = new FirebaseConfig("%%% kein base64 %%%");
        garbage.initialize();
        assertThat(garbage.isEnabled()).isFalse();
    }
}
