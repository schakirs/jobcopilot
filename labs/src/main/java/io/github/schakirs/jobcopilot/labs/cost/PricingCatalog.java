package io.github.schakirs.jobcopilot.labs.cost;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Properties;
import java.util.TreeMap;

/**
 * Price grid read from a properties file, so prices can change without touching the code.
 * Expected keys: {@code <model>.input} and {@code <model>.output}, in US dollars per million tokens.
 */
public final class PricingCatalog {

    static final String DEFAULT_RESOURCE = "/pricing.properties";

    private final Map<String, ModelPricing> pricings;

    private PricingCatalog(Map<String, ModelPricing> pricings) {
        this.pricings = Map.copyOf(pricings);
    }

    /** Loads the grid shipped with the labs ({@code src/main/resources/pricing.properties}). */
    public static PricingCatalog loadDefault() {
        try (InputStream in = PricingCatalog.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Missing classpath resource " + DEFAULT_RESOURCE);
            }
            return load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static PricingCatalog load(InputStream in) throws IOException {
        Properties properties = new Properties();
        properties.load(in);
        Map<String, ModelPricing> pricings = new TreeMap<>();
        for (String key : properties.stringPropertyNames()) {
            if (!key.endsWith(".input")) {
                continue;
            }
            String model = key.substring(0, key.length() - ".input".length());
            String output = properties.getProperty(model + ".output");
            if (output == null) {
                throw new IllegalArgumentException("Missing price " + model + ".output");
            }
            pricings.put(model, new ModelPricing(model,
                    new BigDecimal(properties.getProperty(key).trim()),
                    new BigDecimal(output.trim())));
        }
        return new PricingCatalog(pricings);
    }

    public ModelPricing pricingOf(String model) {
        ModelPricing pricing = pricings.get(model);
        if (pricing == null) {
            throw new NoSuchElementException("No price for model " + model + ", known models: " + pricings.keySet());
        }
        return pricing;
    }

    public Map<String, ModelPricing> all() {
        return pricings;
    }
}
