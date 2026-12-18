package io.github.schakirs.jobcopilot.labs.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.schakirs.jobcopilot.labs.LabResources;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Prompts are code: the few-shot examples of v2 must follow the schema and the rules, or the model learns a wrong
 * answer. They must also stay out of the reference dataset, otherwise the score of v2 would be inflated.
 */
class PromptExamplesTest {

    private static final Pattern EXAMPLE = Pattern.compile("<offre>\\s*(.*?)\\s*</offre>\\s*<sortie>\\s*(.*?)\\s*</sortie>", Pattern.DOTALL);

    private final JsonMapper mapper = JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
    private final JobOfferValidator validator = new JobOfferValidator();

    @Test
    void v2_examples_are_valid_extractions_that_do_not_come_from_the_reference_dataset() {
        Matcher matcher = EXAMPLE.matcher(LabResources.read("prompts/extract-offer.v2.md"));
        List<String> referenceTexts = IntStream.rangeClosed(1, ReferenceDatasetTest.OFFER_COUNT)
                .mapToObj(i -> LabResources.read("offers/reference/offer-%02d.txt".formatted(i)))
                .toList();
        int examples = 0;
        while (matcher.find()) {
            examples++;
            String offerText = matcher.group(1);
            JobOffer output = mapper.readValue(matcher.group(2), JobOffer.class);

            assertThat(validator.violations(output)).as("example %d", examples).isEmpty();
            String firstLine = offerText.lines().findFirst().orElseThrow();
            assertThat(referenceTexts).as("example %d leaks into the reference dataset", examples)
                    .noneMatch(reference -> reference.contains(firstLine));
        }
        assertThat(examples).isEqualTo(3);
    }
}
