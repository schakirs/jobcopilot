package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.offers.ContractType;
import io.github.schakirs.jobcopilot.offers.RemotePolicy;
import io.github.schakirs.jobcopilot.offers.Seniority;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The search itself: SQL filters say which offers are possible, the cosine distance says in which order.
 *
 * <p>In SQL a comparison with NULL is never true, so a plain {@code daily_rate_max >= 500} would silently drop every offer
 * that does not show its rate. Each filter therefore also accepts "unknown", and the result says so.
 *
 * <p>This query reads {@code job_offer}, a table of the offers module: an accepted coupling, because filtering and sorting
 * must happen in the same query. Filtering in Java after a LIMIT would return fewer than 10 offers.
 */
@Repository
class OfferSearch {

    private final JdbcClient jdbc;

    OfferSearch(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<OfferMatch> closest(float[] profile, String model, MatchCriteria criteria, int limit) {
        // An empty array means "no filter": the query text stays the same whatever the criteria
        return jdbc.sql("""
                        SELECT o.id, o.title, o.company, o.contract_types, o.remote, o.seniority,
                               o.daily_rate_min, o.daily_rate_max, o.currency,
                               1 - (e.embedding <=> CAST(:profile AS vector)) AS similarity
                        FROM offer_embedding e
                        JOIN job_offer o ON o.id = e.offer_id
                        WHERE e.model = :model
                          AND (cardinality(CAST(:contract AS text[])) = 0
                               OR o.contract_types && CAST(:contract AS text[]) OR o.contract_types = '{}')
                          AND (cardinality(CAST(:remote AS text[])) = 0
                               OR o.remote = ANY(CAST(:remote AS text[])) OR o.remote IS NULL)
                          AND (cardinality(CAST(:seniority AS text[])) = 0
                               OR o.seniority = ANY(CAST(:seniority AS text[])) OR o.seniority IS NULL)
                          AND (CAST(:minDailyRate AS integer) IS NULL
                               OR COALESCE(o.daily_rate_max, o.daily_rate_min) >= :minDailyRate
                               OR COALESCE(o.daily_rate_max, o.daily_rate_min) IS NULL)
                        ORDER BY e.embedding <=> CAST(:profile AS vector), o.id
                        LIMIT :limit
                        """)
                .param("profile", Arrays.toString(profile))
                .param("model", model)
                .param("contract", textArray(criteria.contract()))
                .param("remote", textArray(criteria.remote()))
                .param("seniority", textArray(criteria.seniority()))
                .param("minDailyRate", criteria.minDailyRate())
                .param("limit", limit)
                .query((row, n) -> match(row, criteria))
                .list();
    }

    private static OfferMatch match(ResultSet row, MatchCriteria criteria) throws SQLException {
        List<ContractType> contractTypes = Arrays.stream((String[]) row.getArray("contract_types").getArray())
                .map(ContractType::valueOf).toList();
        String remote = row.getString("remote");
        String seniority = row.getString("seniority");
        Integer rateMin = row.getObject("daily_rate_min", Integer.class);
        Integer rateMax = row.getObject("daily_rate_max", Integer.class);

        List<String> unknown = new ArrayList<>();
        if (!criteria.contract().isEmpty() && contractTypes.isEmpty()) {
            unknown.add("contract");
        }
        if (!criteria.remote().isEmpty() && remote == null) {
            unknown.add("remote");
        }
        if (!criteria.seniority().isEmpty() && seniority == null) {
            unknown.add("seniority");
        }
        if (criteria.minDailyRate() != null && rateMin == null && rateMax == null) {
            unknown.add("minDailyRate");
        }
        return new OfferMatch(row.getLong("id"), row.getString("title"), row.getString("company"),
                Math.round(row.getDouble("similarity") * 1000) / 1000.0, contractTypes,
                remote == null ? null : RemotePolicy.valueOf(remote),
                seniority == null ? null : Seniority.valueOf(seniority),
                rateMin, rateMax, row.getString("currency"), List.copyOf(unknown));
    }

    /** Postgres array literal. Only enum constants go through here, so there is nothing to escape. */
    private static String textArray(Collection<? extends Enum<?>> values) {
        return "{" + String.join(",", values.stream().map(Enum::name).toList()) + "}";
    }
}
