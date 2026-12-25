package io.github.schakirs.jobcopilot.offers;

/** A new offer has been stored. Listeners read what they need through {@link OfferCatalog}. */
public record OfferCreated(long offerId) {
}
