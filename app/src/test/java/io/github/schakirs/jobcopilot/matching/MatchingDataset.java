package io.github.schakirs.jobcopilot.matching;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** JC-4.4: one fictional profile, 26 fictional offers, and a human judgement for each offer. */
record MatchingDataset(String profile, List<Offer> offers) {

    static final Path MATCHING = Path.of("src/test/resources/matching");
    static final Path REFERENCE_OFFERS = Path.of("../labs/src/test/resources/offers/reference");

    enum Label { RELEVANT, WRONG_LEVEL, OTHER_JOB }

    record Judgement(String offer, Label label, String reason) {
    }

    record Offer(String id, Label label, String text) {
    }

    static MatchingDataset load() {
        List<Judgement> judgements = JsonMapper.shared().readValue(
                MATCHING.resolve("relevance.json").toFile(), new TypeReference<List<Judgement>>() { });
        return new MatchingDataset(
                read(MATCHING.resolve("profile-java-senior.fr.txt")),
                judgements.stream().map(j -> new Offer(j.offer(), j.label(), read(offerFile(j.offer())))).toList());
    }

    private static Path offerFile(String id) {
        Path reference = REFERENCE_OFFERS.resolve(id + ".txt");
        return Files.exists(reference) ? reference : MATCHING.resolve("offers").resolve(id + ".txt");
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
