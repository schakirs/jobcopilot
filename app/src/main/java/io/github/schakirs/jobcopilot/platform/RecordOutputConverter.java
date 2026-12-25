package io.github.schakirs.jobcopilot.platform;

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
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.converter.StructuredOutputConverter;

/**
 * Turns the model answer into a record, with the JSON schema of the module 2 labs instead of the one
 * Spring AI would generate. Shared by the modules that extract data from a text (offers, profile).
 *
 * <p>Why: Spring AI 2.0.4 generates a schema with the properties in alphabetical order and every field required
 * <em>and</em> non-nullable. A model that honestly answers {@code null} for an absent salary then fails schema
 * validation, and the validation advisor asks again, up to 3 more calls. This schema keeps the record order
 * (nested records included) and makes scalars nullable unless they are {@link NotBlank} (see the labs, JC-2.3).
 * Spring AI reads it through {@link #getJsonSchema()}, both for Ollama's {@code format} and for validation.
 * Parsing stays Spring AI's ({@link BeanOutputConverter}).
 */
public class RecordOutputConverter<T extends Record> implements StructuredOutputConverter<T> {

    private final BeanOutputConverter<T> parser;
    private final String jsonSchema;

    public RecordOutputConverter(Class<T> type) {
        this.parser = new BeanOutputConverter<>(type);
        this.jsonSchema = generateSchema(type);
    }

    @Override
    public T convert(String text) {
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

    private static String generateSchema(Class<? extends Record> type) {
        SchemaGeneratorConfigBuilder config = new SchemaGeneratorConfigBuilder(SchemaVersion.DRAFT_2020_12, OptionPreset.PLAIN_JSON)
                .with(Option.FORBIDDEN_ADDITIONAL_PROPERTIES_BY_DEFAULT)
                .without(Option.SCHEMA_VERSION_INDICATOR);
        config.forTypesInGeneral()
                .withPropertySorter(Comparator.comparingInt(RecordOutputConverter::recordIndex));
        config.forFields()
                .withRequiredCheck(field -> true)
                .withNullableCheck(field -> !field.getType().isInstanceOf(Collection.class)
                        && field.getAnnotationConsideringFieldAndGetter(NotBlank.class) == null);
        return new SchemaGenerator(config.build()).generateSchema(type).toPrettyString();
    }

    private static int recordIndex(MemberScope<?, ?> member) {
        RecordComponent[] components = member.getDeclaringType().getErasedType().getRecordComponents();
        return components == null ? -1
                : Arrays.stream(components).map(RecordComponent::getName).toList().indexOf(member.getDeclaredName());
    }
}
