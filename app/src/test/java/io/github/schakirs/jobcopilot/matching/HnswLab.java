package io.github.schakirs.jobcopilot.matching;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.postgresql.PGConnection;
import org.postgresql.copy.PGCopyOutputStream;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * JC-4.5: what does an HNSW index bring on 50,000 vectors, and what does it cost? No model and no Spring: only pgvector,
 * in a throwaway container. Times depend on the machine, so it stays out of the build.
 * <pre>
 * ./mvnw -pl app test -Pbench -Dtest=HnswLab
 * </pre>
 */
@Tag("bench")
class HnswLab {

    private static final int VECTORS = 50_000;
    private static final int QUERIES = 100;
    private static final int DIMENSIONS = 1024;
    private static final int THEMES = 200;

    /**
     * How hard the search is. Real embeddings have many dimensions but vary along far fewer {@code directions}: the more
     * directions and {@code variation} around a theme, the more neighbours look alike, and the more an approximate index misses.
     */
    private enum Difficulty {

        EASY("Offres bien séparées par thème", 32, 0.5f),
        HARD("Offres qui se ressemblent toutes", 128, 1.5f);

        final String title;
        final int directions;
        final float variation;

        Difficulty(String title, int directions, float variation) {
            this.title = title;
            this.directions = directions;
            this.variation = variation;
        }
    }

    private Difficulty difficulty;
    private Random random;
    private float[][] directions;
    private float[][] themes;

    private record Measure(String name, double medianMillis, double p95Millis, double recall, double averageResults) {
    }

    @Test
    void compares_the_exact_search_with_hnsw() throws Exception {
        try (PostgreSQLContainer postgres = new PostgreSQLContainer(
                DockerImageName.parse("pgvector/pgvector:0.8.7-pg18").asCompatibleSubstituteFor("postgres"))) {
            // The data and the index fit in memory, as they should in production
            postgres.withSharedMemorySize(2L << 30);
            postgres.withCommand("postgres", "-c", "shared_buffers=1GB", "-c", "maintenance_work_mem=1GB");
            postgres.start();
            try (Connection db = DriverManager.getConnection(
                    postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
                StringBuilder report = new StringBuilder("# HNSW sur 50 000 vecteurs (JC-4.5)\n");
                execute(db, "CREATE EXTENSION vector");
                for (Difficulty level : Difficulty.values()) {
                    difficulty = level;
                    random = new Random(42);
                    directions = gaussian(level.directions, DIMENSIONS);
                    themes = gaussian(THEMES, level.directions);
                    report.append(run(db));
                }
                Files.writeString(Path.of("results/hnsw.md"), report, StandardCharsets.UTF_8);
                System.out.println(report);
            }
        }
    }

    private String run(Connection db) throws SQLException, IOException {
        execute(db, "RESET ALL");
        execute(db, "DROP TABLE IF EXISTS offer");
        execute(db, "CREATE TABLE offer (id INT PRIMARY KEY, freelance BOOLEAN NOT NULL, embedding vector(%d) NOT NULL)"
                .formatted(DIMENSIONS));
        insertOffers(db);
        execute(db, "VACUUM ANALYZE offer");
        List<String> queries = new ArrayList<>();
        for (int i = 0; i < QUERIES; i++) {
            queries.add(Arrays.toString(vector()));
        }

        String all = "SELECT id FROM offer ORDER BY embedding <=> CAST(? AS vector) LIMIT 10";
        String freelance = "SELECT id FROM offer WHERE freelance ORDER BY embedding <=> CAST(? AS vector) LIMIT 10";
        List<List<Integer>> exactAll = new ArrayList<>();
        List<List<Integer>> exactFreelance = new ArrayList<>();
        List<Measure> plain = new ArrayList<>();
        List<Measure> filtered = new ArrayList<>();
        plain.add(measure(db, "Exacte, sans index", all, queries, exactAll, null));
        filtered.add(measure(db, "Exacte, sans index", freelance, queries, exactFreelance, null));

        long start = System.nanoTime();
        execute(db, "CREATE INDEX offer_hnsw ON offer USING hnsw (embedding vector_cosine_ops)");
        double buildSeconds = (System.nanoTime() - start) / 1e9;

        for (int efSearch : new int[] {40, 100, 200}) {
            execute(db, "SET hnsw.ef_search = " + efSearch);
            plain.add(measure(db, "HNSW, ef_search = " + efSearch, all, queries, new ArrayList<>(), exactAll));
        }
        String planAll = plan(db, all, queries.getFirst());

        execute(db, "SET hnsw.ef_search = 40");
        String planFreelance = plan(db, freelance, queries.getFirst());
        // Makes sure the index is used: we want to see what it does with a filter
        execute(db, "SET enable_seqscan = off");
        filtered.add(measure(db, "HNSW, ef_search = 40", freelance, queries, new ArrayList<>(), exactFreelance));
        execute(db, "SET hnsw.iterative_scan = strict_order");
        filtered.add(measure(db, "HNSW + iterative_scan", freelance, queries, new ArrayList<>(), exactFreelance));

        return """

                ## %s

                ### Recherche des 10 offres les plus proches

                %s
                ### La même recherche, limitée aux offres freelance (10 %% des lignes)

                %s
                ### Coût de l'index

                - Construction : %s
                - Taille de l'index : %s (table et vecteurs : %s)

                ### Plans choisis par Postgres sans le forcer

                - Sans filtre : `%s`
                - Avec filtre : `%s`
                """.formatted(difficulty.title, table(plain), table(filtered), number("%.0f s", buildSeconds),
                text(db, "SELECT pg_size_pretty(pg_relation_size('offer_hnsw'))"),
                text(db, "SELECT pg_size_pretty(pg_table_size('offer'))"), planAll, planFreelance);
    }

    /** Runs each query and compares its results with the exact ones ({@code null}: these results are the reference). */
    private static Measure measure(Connection db, String name, String sql, List<String> queries,
            List<List<Integer>> results, List<List<Integer>> exact) throws SQLException {
        double[] millis = new double[queries.size()];
        try (PreparedStatement statement = db.prepareStatement(sql)) {
            for (int warmUp = 0; warmUp < 5; warmUp++) {
                search(statement, queries.get(warmUp));
            }
            for (int i = 0; i < queries.size(); i++) {
                long start = System.nanoTime();
                results.add(search(statement, queries.get(i)));
                millis[i] = (System.nanoTime() - start) / 1e6;
            }
        }
        Arrays.sort(millis);
        double found = 0;
        double expected = 0;
        for (int i = 0; i < results.size(); i++) {
            List<Integer> reference = exact == null ? results.get(i) : exact.get(i);
            found += results.get(i).stream().filter(reference::contains).count();
            expected += reference.size();
        }
        return new Measure(name, millis[millis.length / 2], millis[millis.length * 95 / 100], found / expected,
                results.stream().mapToInt(List::size).average().orElseThrow());
    }

    private static List<Integer> search(PreparedStatement statement, String query) throws SQLException {
        statement.setString(1, query);
        List<Integer> ids = new ArrayList<>();
        try (ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                ids.add(rows.getInt(1));
            }
        }
        return ids;
    }

    /** Binary COPY: 200 MB of vectors in a few seconds instead of 50,000 INSERT statements. */
    private void insertOffers(Connection db) throws SQLException, IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new PGCopyOutputStream(
                db.unwrap(PGConnection.class), "COPY offer FROM STDIN (FORMAT binary)"), 1 << 20))) {
            out.write("PGCOPY\n\377\r\n\0".getBytes(StandardCharsets.ISO_8859_1));
            out.writeInt(0);
            out.writeInt(0);
            for (int id = 1; id <= VECTORS; id++) {
                out.writeShort(3);
                out.writeInt(4);
                out.writeInt(id);
                out.writeInt(1);
                out.writeByte(random.nextInt(10) == 0 ? 1 : 0);
                // pgvector's binary format: number of dimensions, an unused field, then the floats
                out.writeInt(4 + 4 * DIMENSIONS);
                out.writeShort(DIMENSIONS);
                out.writeShort(0);
                for (float value : vector()) {
                    out.writeFloat(value);
                }
            }
            out.writeShort(-1);
        }
    }

    /**
     * A fake offer: a theme ("Java backend", "accounting"...) plus a personal variation. Fully random vectors would all be
     * at about the same distance from each other, and "the 10 closest" would mean nothing.
     */
    private float[] vector() {
        float[] theme = themes[random.nextInt(THEMES)];
        float[] vector = new float[DIMENSIONS];
        for (int d = 0; d < difficulty.directions; d++) {
            float weight = theme[d] + difficulty.variation * (float) random.nextGaussian();
            for (int i = 0; i < DIMENSIONS; i++) {
                vector[i] += weight * directions[d][i];
            }
        }
        return vector;
    }

    private float[][] gaussian(int rows, int columns) {
        float[][] matrix = new float[rows][columns];
        for (float[] row : matrix) {
            for (int i = 0; i < columns; i++) {
                row[i] = (float) random.nextGaussian();
            }
        }
        return matrix;
    }

    private static String plan(Connection db, String sql, String query) throws SQLException {
        try (PreparedStatement statement = db.prepareStatement("EXPLAIN (COSTS OFF) " + sql)) {
            statement.setString(1, query);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    if (rows.getString(1).contains("Scan")) {
                        return rows.getString(1).replace("->", "").strip();
                    }
                }
            }
        }
        return "?";
    }

    private static void execute(Connection db, String sql) throws SQLException {
        try (Statement statement = db.createStatement()) {
            statement.execute(sql);
        }
    }

    private static String text(Connection db, String sql) throws SQLException {
        try (Statement statement = db.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getString(1);
        }
    }

    private static String table(List<Measure> measures) {
        StringBuilder out = new StringBuilder("""
                | Recherche | Temps médian | 95 % des requêtes sous | Rappel@10 | Résultats reçus sur 10 |
                |---|---|---|---|---|
                """);
        for (Measure m : measures) {
            out.append("| %s | %s | %s | %s | %s |\n".formatted(m.name(), number("%.1f ms", m.medianMillis()),
                    number("%.1f ms", m.p95Millis()), number("%.1f %%", 100 * m.recall()), number("%.1f", m.averageResults())));
        }
        return out.toString();
    }

    private static String number(String format, double value) {
        return String.format(Locale.FRANCE, format, value);
    }
}
