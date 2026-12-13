package ru.otus.teremapp.service;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.otus.teremapp.config.SecurityConfigProperties;

import javax.crypto.SecretKey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

class JwtServiceTest {

    private static final String KEY = "12345678123456781234567812345678";
    private static final long TTL = 3_600_000L;

    private JwtService service(String key, long ttl) {
        SecurityConfigProperties p = new SecurityConfigProperties();
        p.setSecretKey(key);
        p.setTtl(ttl);
        return new JwtService(p);
    }

    @Test
    void createsAndParsesToken() {
        JwtService jwt = service(KEY, TTL);
        String token = jwt.createToken(42L);
        assertThat(jwt.getId(token)).isEqualTo(42L);
    }

    @Test
    void rejectsTokenSignedWithOtherKey() {
        String token = service("abcdefghabcdefghabcdefghabcdefgh", TTL).createToken(42L);
        assertThatThrownBy(() -> service(KEY, TTL).getId(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        JwtService jwt = service(KEY, 1L);
        String token = jwt.createToken(42L);
        Thread.sleep(50);
        assertThatThrownBy(() -> jwt.getId(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rejectsGarbage() {
        assertThatThrownBy(() -> service(KEY, TTL).getId("garbage"))
                .isInstanceOf(JwtException.class);
    }
}
