package com.smartdesk.auth;

import com.smartdesk.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Regressão: o navegador envia Origin em todo POST same-origin. Sem o padrão
 * do Codespace o login público falhava com 403 "Invalid CORS request".
 */
class CorsConfigTest {

    private CorsConfiguration config(String allowedOrigins) {
        AppProperties properties = new AppProperties();
        properties.getCors().setAllowedOrigins(allowedOrigins);
        CorsConfigurationSource source = new SecurityConfig().corsConfigurationSource(properties);
        return source.getCorsConfiguration(new MockHttpServletRequest("POST", "/api/v1/auth/login"));
    }

    @Test
    void aceitaOrigemPadraoDoCodespace() {
        CorsConfiguration config = config("http://localhost:5173,https://*.app.github.dev");

        assertEquals("https://smartdesk-demo-96x5g9xrrqv53pq45-5173.app.github.dev",
                config.checkOrigin("https://smartdesk-demo-96x5g9xrrqv53pq45-5173.app.github.dev"));
        assertEquals("http://localhost:5173", config.checkOrigin("http://localhost:5173"));
        assertNull(config.checkOrigin("https://evil.example.com"));
    }

    @Test
    void aceitaOrigemReescritaPeloProxyDoCodespace() {
        // O proxy de portas do Codespaces troca o Origin para https://localhost:5173.
        CorsConfiguration config = config("http://localhost:5173,https://localhost:5173,https://*.app.github.dev");

        assertEquals("https://localhost:5173", config.checkOrigin("https://localhost:5173"));
        assertEquals("http://localhost:5173", config.checkOrigin("http://localhost:5173"));
    }

    @Test
    void ignoraEspacosEVirgulasSobrando() {
        CorsConfiguration config = config(" http://localhost:5173 , ,https://*.app.github.dev ");

        assertEquals("http://localhost:5173", config.checkOrigin("http://localhost:5173"));
        assertEquals("https://x-5173.app.github.dev", config.checkOrigin("https://x-5173.app.github.dev"));
    }
}
