package io.github.schakirs.jobcopilot.labs.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.LabResources;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Guards the hand-annotated reference dataset (no LLM, runs in CI): every offer has an expected
 * extraction that maps exactly onto {@link JobOffer}, so the measurements of JC-2.4 compare like with like.
 */
class ReferenceDatasetTest {

    static final int OFFER_COUNT = 15;

    // Jackson 3 ignores unknown properties by default: turn it back on to catch a misspelled field name.
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    static Stream<String> offerIds() {
        return IntStream.rangeClosed(1, OFFER_COUNT).mapToObj(i -> "offer-%02d".formatted(i));
    }

    @ParameterizedTest
    @MethodSource("offerIds")
    void each_offer_has_a_complete_expected_extraction(String id) {
        assertThat(LabResources.read("offers/reference/" + id + ".txt")).isNotBlank();

        JobOffer expected = mapper.readValue(LabResources.read("offers/reference/" + id + ".expected.json"), JobOffer.class);

        assertThat(expected.title()).as("%s: title not annotated yet", id).isNotBlank();
        assertThat(expected.requiredSkills()).as("%s: requiredSkills", id).isNotNull();
        assertThat(expected.niceToHaveSkills()).as("%s: niceToHaveSkills", id).isNotNull();
        if (expected.salaryMin() != null || expected.salaryMax() != null) {
            assertThat(expected.currency()).as("%s: a salary needs its currency", id).isNotBlank();
        }
        if (expected.salaryMin() != null && expected.salaryMax() != null) {
            assertThat(expected.salaryMin()).as("%s: salaryMin <= salaryMax", id).isLessThanOrEqualTo(expected.salaryMax());
        }
    }
}
