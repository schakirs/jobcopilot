package io.github.schakirs.jobcopilot.labs.extraction;

import io.github.schakirs.jobcopilot.labs.extraction.ExtractionScorer.Score;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Renders the scores of several runs side by side, as a Markdown table ready for the README. */
public final class ScoreReport {

    private ScoreReport() {
    }

    public record Column(ExtractionRun run, Score score) {
    }

    public static String markdown(List<Column> columns) {
        StringBuilder out = new StringBuilder();
        out.append("| Champ | ").append(join(columns, c -> c.run().promptVersion())).append(" |\n");
        out.append("|---|").append("---|".repeat(columns.size())).append('\n');
        for (String field : ExtractionScorer.FIELDS) {
            String label = ExtractionScorer.AMOUNT_FIELDS.contains(field) ? field + " (montant)" : field;
            out.append("| ").append(label).append(" | ")
                    .append(join(columns, c -> c.score().correctByField().get(field) + "/" + c.score().offers()))
                    .append(" |\n");
        }
        out.append("| **Score principal (hors montants)** | ")
                .append(join(columns, c -> String.format(Locale.FRANCE, "**%.0f %%**", c.score().mainAccuracy())))
                .append(" |\n");
        out.append("| Offres parfaites, hors montants | ")
                .append(join(columns, c -> c.score().perfectOnMainFields() + "/" + c.score().offers())).append(" |\n");
        out.append("| Offres parfaites, tous champs | ")
                .append(join(columns, c -> c.score().perfectOnAllFields() + "/" + c.score().offers())).append(" |\n");
        out.append("| Appels au modèle | ")
                .append(join(columns, c -> String.valueOf(c.run().extractions().stream().mapToInt(ExtractionRun.Entry::attempts).sum())))
                .append(" |\n");
        out.append("| Tokens en entrée | ")
                .append(join(columns, c -> String.format(Locale.FRANCE, "%,d",
                        c.run().extractions().stream().mapToLong(ExtractionRun.Entry::inputTokens).sum())))
                .append(" |\n");
        return out.toString();
    }

    public static String differences(Column column) {
        return column.score().differences().stream()
                .map(d -> "- %s %s : attendu %s, obtenu %s".formatted(d.offerId(), d.field(), d.expected(), d.actual()))
                .collect(Collectors.joining("\n"));
    }

    private static String join(List<Column> columns, java.util.function.Function<Column, String> cell) {
        return columns.stream().map(cell).collect(Collectors.joining(" | "));
    }
}
