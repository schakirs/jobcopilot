package io.github.schakirs.jobcopilot.labs.extraction;

import com.github.victools.jsonschema.generator.MemberScope;
import com.github.victools.jsonschema.generator.Option;
import com.github.victools.jsonschema.generator.OptionPreset;
import com.github.victools.jsonschema.generator.SchemaGenerator;
import com.github.victools.jsonschema.generator.SchemaGeneratorConfigBuilder;
import com.github.victools.jsonschema.generator.SchemaVersion;
import jakarta.validation.constraints.NotBlank;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import tools.jackson.databind.node.ObjectNode;

/**
 * Generates the JSON schema of {@link JobOffer} from the record itself: the record stays the single source of truth,
 * and the same schema goes into the prompt and into Ollama's {@code format} field.
 *
 * <p>Choices that matter for an LLM:
 * <ul>
 *   <li>every property is required, so the model writes every key and says {@code null} explicitly instead of
 *       silently dropping a field;</li>
 *   <li>scalars are nullable ({@code ["string", "null"]}, or {@code anyOf} null / enum): a legitimate "absent" answer,
 *       which reduces inventions. Lists are not (an empty list plays that role), nor is a {@code @NotBlank} field;</li>
 *   <li>{@code additionalProperties: false}: no invented key (Anthropic requires it for its structured outputs);</li>
 *   <li>properties keep the record order instead of the alphabetical default: the model generates them in that order,
 *       so the title comes first and the amounts come after the text they depend on.</li>
 * </ul>
 */
public final class JobOfferSchema {

    private static final List<String> RECORD_ORDER =
            Arrays.stream(JobOffer.class.getRecordComponents()).map(RecordComponent::getName).toList();

    private JobOfferSchema() {
    }

    public static ObjectNode generate() {
        SchemaGeneratorConfigBuilder config = new SchemaGeneratorConfigBuilder(SchemaVersion.DRAFT_2020_12, OptionPreset.PLAIN_JSON)
                .with(Option.FORBIDDEN_ADDITIONAL_PROPERTIES_BY_DEFAULT)
                .without(Option.SCHEMA_VERSION_INDICATOR);
        config.forTypesInGeneral()
                .withPropertySorter(Comparator.comparingInt(JobOfferSchema::recordIndex));
        config.forFields()
                .withRequiredCheck(field -> true)
                .withNullableCheck(field -> !field.getType().isInstanceOf(Collection.class)
                        && field.getAnnotationConsideringFieldAndGetter(NotBlank.class) == null);
        return new SchemaGenerator(config.build()).generateSchema(JobOffer.class);
    }

    private static int recordIndex(MemberScope<?, ?> member) {
        return RECORD_ORDER.indexOf(member.getDeclaredName());
    }
}
