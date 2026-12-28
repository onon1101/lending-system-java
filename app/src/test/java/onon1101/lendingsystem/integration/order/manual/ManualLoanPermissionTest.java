package onon1101.lendingsystem.integration.order.manual;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.r2dbc.connection.SingleConnectionFactory;
import org.springframework.r2dbc.connection.init.ResourceDatabasePopulator;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.test.StepVerifier;

class ManualLoanPermissionTest {
    @Test
    void grantsManualLoanOnlyToMember() {
        var factory = new SingleConnectionFactory("r2dbc:h2:mem:///permission_"
                + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE", true);
        try {
            var db = DatabaseClient.create(factory);
            var schema = new ResourceDatabasePopulator(new ClassPathResource("schema.sql"));
            var migration = new ResourceDatabasePopulator(
                    new ClassPathResource("db/migration/V8__manual_loan_permission.sql"));
            StepVerifier.create(schema.populate(factory)
                    .then(db.sql("""
                            INSERT INTO app_auth.roles (code, name)
                            VALUES ('MEMBER', '會員'), ('ADMIN', '管理員')
                            """).then())
                    .then(migration.populate(factory))
                    .thenMany(db.sql("""
                            SELECT r.code FROM app_auth.roles r
                            JOIN app_auth.role_permissions rp ON rp.role_id = r.id
                            JOIN app_auth.permissions p ON p.id = rp.permission_id
                            WHERE p.code = 'order:manual:owned-item'
                            """).map((row, meta) -> row.get(0, String.class)).all()))
                    .expectNext("MEMBER").verifyComplete();
        } finally {
            factory.destroy();
        }
    }
}
