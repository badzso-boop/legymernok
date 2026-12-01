package com.legymernok.backend.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Az összes Flyway-migráció lefuttatása egy VALÓDI, üres Postgres ellen.
 *
 * <p>A többi backend-teszt Mockito-alapú, egyetlen sor SQL sem fut bennük — ez a teszt
 * bizonyítja, hogy a migrációk sorban, hibátlanul lefutnak. A hibaosztály (elcsúszott
 * oszlopnév, NOT NULL, CHECK constraint) ebben a repóban már többször előfordult.
 *
 * <p>Szándékosan nem rögzít konkrét verziószámot: minden új {@code V__} fájlt automatikusan
 * lefed. Az új táblák/constraintek viselkedését ellenőrző tesztek ebbe a csomagba kerüljenek.
 */
class MigrationSchemaIT {

    private static DockerPostgres postgres;
    private static Flyway flyway;

    @BeforeAll
    static void startDatabaseAndMigrate() {
        postgres = DockerPostgres.start();
        flyway = Flyway.configure()
                .dataSource(postgres.jdbcUrl(), postgres.username(), postgres.password())
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion("1")
                .load();
        flyway.migrate();
    }

    @AfterAll
    static void stopDatabase() {
        if (postgres != null) postgres.stop();
    }

    @Test
    @DisplayName("minden migráció hibátlanul lefut egy tiszta adatbázison")
    void allMigrationsApplyOnCleanDatabase() {
        MigrationInfo[] all = flyway.info().all();
        assertThat(all).as("legalább egy migráció").isNotEmpty();
        assertThat(flyway.info().pending()).as("függőben maradt migráció").isEmpty();
        assertThat(Arrays.stream(all).filter(m -> m.getState().isFailed()))
                .as("bukott migráció").isEmpty();
    }

    @Test
    @DisplayName("a vector extension elérhető, és a gen_random_uuid() működik")
    void vectorExtensionAndUuidGenerationAvailable() throws SQLException {
        try (Connection conn = postgres.connect(); Statement st = conn.createStatement()) {
            try (ResultSet rs = st.executeQuery(
                    "SELECT count(*) FROM pg_extension WHERE extname = 'vector'")) {
                rs.next();
                assertThat(rs.getInt(1))
                        .as("a vector extension csak a pgvector image-ben van benne")
                        .isEqualTo(1);
            }
            try (ResultSet rs = st.executeQuery("SELECT gen_random_uuid()")) {
                rs.next();
                assertThat(rs.getString(1)).isNotBlank();
            }
        }
    }
}
