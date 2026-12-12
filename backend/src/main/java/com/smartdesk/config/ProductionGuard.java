package com.smartdesk.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
public class ProductionGuard implements ApplicationRunner {

    private static final String DEFAULT_SECRET = "dev-only-secret-change-me-please-32-chars-min";

    private final AppProperties properties;

    public ProductionGuard(AppProperties properties) {
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        String secret = properties.getJwt().getSecret();
        if (secret == null || secret.isBlank() || DEFAULT_SECRET.equals(secret) || secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET inválido ou inseguro para o profile prod");
        }
        if (!properties.getJwt().isRefreshCookieSecure()) {
            throw new IllegalStateException("COOKIE_SECURE deve ser true no profile prod");
        }
        if (properties.getSeed().isEnabled()) {
            throw new IllegalStateException("SEED_ENABLED deve ser false no profile prod");
        }
    }
}
