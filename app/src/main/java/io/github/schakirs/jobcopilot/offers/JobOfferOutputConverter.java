package io.github.schakirs.jobcopilot.offers;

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
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.converter.StructuredOutputConverter;

/**
 * Turns the model answer into a {@link JobOffer}, with the JSON schema of the module 2 labs instead of the one
 * Spring AI would generate.
 *
 * <p>Why: Spring AI 2.0.4 generates, for this record, a schema with the properties in alphabetical order
 * (the title comes last) and every field required <em>and</em> non-nullable. A model that honestly answers
 * {@code null} for an absent salary then fails schema validation, and the validation advisor asks again,
 * up to 3 more calls. This schema keeps the record order and makes scalars nullable (see the labs, JC-2.3).
 * Spring AI reads it through {@link #getJsonSchema()}, both for Ollama's {@code format} and for validation.
 * Parsing stays Spring AI's ({@link BeanOutputConverter}).
 */
class JobOfferOutputConverter implements StructuredOutputConverter<JobOffer> {

    private static final List<String> RECORD_ORDER =
            Arrays.stream(JobOffer.class.getRecordComponents()).map(RecordComponent::getName).toList();

    private final BeanOutputConverter<JobOffer> parser = new BeanOutputConverter<>(JobOffer.class);
    private final String jsonSchema = generateSchema();

    @Override
    public JobOffer convert(String text) {
        return parser.convert(text);
    }

    @Override
    public String getJsonSchema() {
        return jsonSchema;
    }

    /** Used when the provider has no native structured output: the schema then goes in the prompt. */
    @Override
    public String getFormat() {
        return """

                Réponds uniquement avec un objet JSON conforme à ce schéma, sans texte autour ni bloc Markdown :
                %s
                """.formatted(jsonSchema);
    }

    static String generateSchema() {
        SchemaGeneratorConfigBuilder config = new SchemaGeneratorConfigBuilder(SchemaVersion.DRAFT_2020_12, OptionPreset.PLAIN_JSON)
                .with(Option.FORBIDDEN_ADDITIONAL_PROPERTIES_BY_DEFAULT)
                .without(Option.SCHEMA_VERSION_INDICATOR);
        config.forTypesInGeneral()
                .withPropertySorter(Comparator.comparingInt(JobOfferOutputConverter::recordIndex));
        config.forFields()
                .withRequiredCheck(field -> true)
                .withNullableCheck(field -> !field.getType().isInstanceOf(Collection.class)
                        && field.getAnnotationConsideringFieldAndGetter(NotBlank.class) == null);
        return new SchemaGenerator(config.build()).generateSchema(JobOffer.class).toPrettyString();
    }

    private static int recordIndex(MemberScope<?, ?> member) {
        return RECORD_ORDER.indexOf(member.getDeclaredName());
    }
}
