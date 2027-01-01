package onon1101.lendingsystem.integration.support;

import org.springframework.core.env.Environment;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;

@Component
public class DatabaseCleaner {
    private final DatabaseClient databaseClient;
    private final Environment environment;

    public DatabaseCleaner(DatabaseClient databaseClient, Environment environment) {
        this.databaseClient = databaseClient;
        this.environment = environment;
    }

    public void clean() {
        String url = environment.getRequiredProperty("spring.r2dbc.url");
        if (!url.startsWith("r2dbc:h2:mem:///lending_system_test_")) {
            throw new IllegalStateException("Refusing to clean a non-test database: " + url);
        }

        // Delete children before parents; item ownership uses RESTRICT rather than CASCADE.
        databaseClient.sql("DELETE FROM app_order.loan_media").fetch().rowsUpdated().block();
        databaseClient.sql("DELETE FROM app_order.loan_records").fetch().rowsUpdated().block();
        databaseClient.sql("DELETE FROM app_item.item_media").fetch().rowsUpdated().block();
        databaseClient.sql("DELETE FROM app_item.items").fetch().rowsUpdated().block();
        databaseClient
                .sql("DELETE FROM app_platform.idempotency_records")
                .fetch()
                .rowsUpdated()
                .block();
        databaseClient.sql("DELETE FROM app_borrower.borrowers").fetch().rowsUpdated().block();
        databaseClient.sql("DELETE FROM app_user.users").fetch().rowsUpdated().block();
    }
}
