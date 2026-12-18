package org.example.fraktalbackend.migration;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Migracje na prawdziwym PostgreSQL (wbudowanym, bez Dockera):
 * 1. pusta baza: Flyway tworzy schemat, a Hibernate (ddl-auto=validate) potwierdza, że pasuje do encji;
 * 2. istniejąca baza sprzed Flyway: baseline na V1, potem V2 zamienia ceny na dokładne kwoty bez utraty danych.
 */
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@ActiveProfiles("test")
class FlywayMigrationTest {
    private static final EmbeddedPostgres POSTGRES = startPostgres();

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @AfterAll
    static void stop() throws IOException {
        POSTGRES.close();
    }

    @Test
    void freshDatabaseIsMigratedAndMatchesEntities() {
        // Kontekst Springa wstał z ddl-auto=validate, więc schemat z migracji zgadza się z encjami.
        List<String> versions = jdbcTemplate.queryForList(
                "select version from flyway_schema_history where success order by installed_rank", String.class);
        assertThat(versions).containsExactly("1", "2", "3");
    }

    @Test
    void existingHibernateDatabaseIsBaselinedAndUpgraded() throws Exception {
        DataSource admin = POSTGRES.getPostgresDatabase();
        try (Connection connection = admin.getConnection()) {
            connection.createStatement().execute("drop database if exists legacy");
            connection.createStatement().execute("create database legacy");
        }
        DataSource legacy = POSTGRES.getDatabase("postgres", "legacy");
        JdbcTemplate legacyJdbc = new JdbcTemplate(legacy);

        // Baza w stanie, w jakim zostawił ją Hibernate (ddl-auto=update), z danymi.
        legacyJdbc.execute(readMigration("V1__baseline.sql"));
        legacyJdbc.update("insert into users (id, email, role) values ('00000000-0000-0000-0000-000000000001', 'a@b.pl', 'ROLE_ADMIN')");
        legacyJdbc.update("insert into courses (id, title, price, published, author_id) values "
                + "('00000000-0000-0000-0000-000000000002', 'Kurs', 199.0, true, '00000000-0000-0000-0000-000000000001')");
        legacyJdbc.update("insert into orders (id, amount, status, course_id, user_id) values "
                + "('00000000-0000-0000-0000-000000000003', 199.99, 'PAID', "
                + "'00000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000001')");

        Flyway.configure()
                .dataSource(legacy)
                .baselineOnMigrate(true)
                .baselineVersion("1")
                .load()
                .migrate();

        assertThat(legacyJdbc.queryForObject("select price from courses", BigDecimal.class))
                .isEqualByComparingTo("199.00");
        assertThat(legacyJdbc.queryForObject("select amount from orders", BigDecimal.class))
                .isEqualByComparingTo("199.99");
        assertThat(legacyJdbc.queryForObject(
                "select data_type from information_schema.columns where table_name = 'courses' and column_name = 'price'",
                String.class)).isEqualTo("numeric");
        assertThat(legacyJdbc.queryForObject(
                "select count(*) from information_schema.columns where table_name = 'orders' and column_name = 'provider_session_id'",
                Integer.class)).isEqualTo(1);
    }

    private static String readMigration(String name) {
        try (var stream = FlywayMigrationTest.class.getResourceAsStream("/db/migration/" + name)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static EmbeddedPostgres startPostgres() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
