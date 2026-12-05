package kz.aitu.orders;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "orderflow.outbox.publish-delay=PT1H")
class PostgresCompatibilityIT {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void appliesEveryMigrationToARealPostgresDatabase() {
        String database = jdbc.queryForObject("select current_database()", String.class);
        Integer migrations = jdbc.queryForObject(
                "select count(*) from flyway_schema_history where success = true",
                Integer.class);
        String schemaVersion = jdbc.queryForObject(
                "select schema_version from platform_metadata where id = 1",
                String.class);
        Integer products = jdbc.queryForObject("select count(*) from products", Integer.class);

        assertThat(database).isEqualTo(POSTGRES.getDatabaseName());
        assertThat(migrations).isEqualTo(4);
        assertThat(schemaVersion).isEqualTo("2.3.0");
        assertThat(products).isEqualTo(6);
    }
}
