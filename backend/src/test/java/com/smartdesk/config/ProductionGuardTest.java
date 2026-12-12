package com.smartdesk.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class ProductionGuardTest {

    @Test
    void rejectsDefaultJwtSecret() {
        AppProperties properties = new AppProperties();
        properties.getJwt().setRefreshCookieSecure(true);
        properties.getSeed().setEnabled(false);

        ProductionGuard guard = new ProductionGuard(properties);
        assertThrows(IllegalStateException.class,
                () -> guard.run(new DefaultApplicationArguments(new String[0])));
    }

    @Test
    void rejectsInsecureCookie() {
        AppProperties properties = secureProperties();
        properties.getJwt().setRefreshCookieSecure(false);

        ProductionGuard guard = new ProductionGuard(properties);
        assertThrows(IllegalStateException.class,
                () -> guard.run(new DefaultApplicationArguments(new String[0])));
    }

    @Test
    void rejectsSeedInProduction() {
        AppProperties properties = secureProperties();
        properties.getSeed().setEnabled(true);

        ProductionGuard guard = new ProductionGuard(properties);
        assertThrows(IllegalStateException.class,
                () -> guard.run(new DefaultApplicationArguments(new String[0])));
    }

    @Test
    void acceptsSecureConfiguration() {
        AppProperties properties = secureProperties();

        ProductionGuard guard = new ProductionGuard(properties);
        assertDoesNotThrow(() -> guard.run(new DefaultApplicationArguments(new String[0])));
    }

    private static AppProperties secureProperties() {
        AppProperties properties = new AppProperties();
        properties.getJwt().setSecret("uma-chave-real-aleatoria-com-mais-de-32-caracteres");
        properties.getJwt().setRefreshCookieSecure(true);
        properties.getSeed().setEnabled(false);
        return properties;
    }
}
