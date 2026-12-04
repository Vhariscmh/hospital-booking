package com.vharis.hospital.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Plain unit test: needs no database and no Spring context. */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";
    private static final String OTHER_SECRET = "another-secret-another-secret-9876543";

    @Test
    void aTokenCarriesTheEmailAndTheRole() {
        JwtService service = new JwtService(SECRET, 60);

        String token = service.generateToken("patient@example.com", "PATIENT");
        Claims claims = service.parse(token);

        assertThat(claims.getSubject()).isEqualTo("patient@example.com");
        assertThat(claims.get("role", String.class)).isEqualTo("PATIENT");
    }

    @Test
    void aTokenSignedWithAnotherSecretIsRejected() {
        String forged = new JwtService(OTHER_SECRET, 60).generateToken("patient@example.com", "ADMIN");

        assertThatThrownBy(() -> new JwtService(SECRET, 60).parse(forged))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void anExpiredTokenIsRejected() {
        JwtService service = new JwtService(SECRET, -1);   // expiry already in the past

        String token = service.generateToken("patient@example.com", "PATIENT");

        assertThatThrownBy(() -> service.parse(token)).isInstanceOf(JwtException.class);
    }
}
