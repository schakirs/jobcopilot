package io.github.schakirs.jobcopilot.offers;

import io.github.schakirs.jobcopilot.offers.OfferScorer.Score;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Renders the runs side by side as a Markdown table, ready for docs/adr/001-choix-modeles.md. */
final class ComparisonReport {

    /** US dollars per million tokens (Anthropic standard tier, checked 2026-12-10). The local model costs 0 in tokens. */
    static final Map<String, BigDecimal[]> PRICES = Map.of(
            "claude-haiku-5-5", new BigDecimal[] {new BigDecimal("0.10"), new BigDecimal("0.50")},
            "claude-sonnet-5-5", new BigDecimal[] {new BigDecimal("2.00"), new BigDecimal("10.00")});

    private ComparisonReport() {
    }

    record Column(ComparisonRun run, Score score) {
    }

    static String markdown(List<Column> columns) {
        StringBuilder out = new StringBuilder();
        out.append("| Champ | ").append(join(columns, c -> c.run().model())).append(" |\n");
        out.append("|---|").append("---|".repeat(columns.size())).append('\n');
        for (String field : OfferScorer.FIELDS) {
            String label = OfferScorer.AMOUNT_FIELDS.contains(field) ? field + " (montant)" : field;
            out.append(row(label, columns, c -> c.score().correctByField().get(field) + "/" + c.score().offers()));
        }
        out.append(row("**Score principal (hors montants)**", columns,
                c -> String.format(Locale.FRANCE, "**%.0f %%**", c.score().mainAccuracy())));
        out.append(row("Offres parfaites, hors montants", columns, c -> c.score().perfectOnMainFields() + "/" + c.score().offers()));
        out.append(row("Offres parfaites, tous champs", columns, c -> c.score().perfectOnAllFields() + "/" + c.score().offers()));
        out.append(row("Échecs d'appel", columns, c -> String.valueOf(c.run().failures())));
        out.append(row("Règles métier violées", columns, c -> String.valueOf(c.run().ruleViolations())));
        out.append(row("Latence moyenne", columns, c -> String.format(Locale.FRANCE, "%.1f s", c.run().averageSeconds())));
        out.append(row("Latence max", columns, c -> String.format(Locale.FRANCE, "%.1f s", c.run().maxSeconds())));
        out.append(row("Tokens entrée / sortie", columns,
                c -> String.format(Locale.FRANCE, "%,d / %,d", c.run().inputTokens(), c.run().outputTokens())));
        out.append(row("Coût des 20 offres", columns, c -> cost(c.run())));
        return out.toString();
    }

    static String cost(ComparisonRun run) {
        BigDecimal[] price = PRICES.get(run.model());
        if (price == null) {
            return "0 $ (local)";
        }
        BigDecimal dollars = price[0].multiply(BigDecimal.valueOf(run.inputTokens()))
                .add(price[1].multiply(BigDecimal.valueOf(run.outputTokens())))
                .divide(BigDecimal.valueOf(1_000_000), 4, RoundingMode.HALF_UP);
        return dollars.toPlainString() + " $";
    }

    private static String row(String label, List<Column> columns, Function<Column, String> cell) {
        return "| " + label + " | " + join(columns, cell) + " |\n";
    }

    private static String join(List<Column> columns, Function<Column, String> cell) {
        return columns.stream().map(cell).collect(Collectors.joining(" | "));
    }
}
