package io.github.schakirs.jobcopilot.labs.extraction;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.lang.reflect.RecordComponent;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

class JobOfferSchemaTest {

    private final ObjectNode schema = JobOfferSchema.generate();
    private final JsonNode properties = schema.get("properties");

    @Test
    void lists_every_record_component_in_record_order_and_requires_all_of_them() {
        String[] components = Arrays.stream(JobOffer.class.getRecordComponents()).map(RecordComponent::getName).toArray(String[]::new);

        assertThat(properties.propertyNames()).containsExactly(components);
        assertThat(schema.get("required").valueStream().map(JsonNode::asString)).containsExactlyInAnyOrder(components);
        assertThat(schema.get("additionalProperties").asBoolean(true)).isFalse();
    }

    @Test
    void scalars_are_nullable_except_the_mandatory_title_and_lists_are_not() {
        assertThat(properties.get("title").toString()).isEqualTo("{\"type\":\"string\"}");
        assertThat(properties.get("company").toString()).contains("\"null\"");
        assertThat(properties.get("salaryMin").toString()).contains("\"integer\"", "\"null\"");
        assertThat(properties.get("requiredSkills").get("type").asString()).isEqualTo("array");
    }

    @Test
    void enums_are_closed_lists_that_still_accept_null() {
        assertThat(properties.get("seniority").toString())
                .contains("\"null\"", "\"JUNIOR\"", "\"CONFIRMED\"", "\"SENIOR\"", "\"LEAD\"");
        assertThat(properties.get("contractTypes").get("items").get("enum").toString())
                .isEqualTo("[\"PERMANENT\",\"FIXED_TERM\",\"FREELANCE\"]");
    }
}
