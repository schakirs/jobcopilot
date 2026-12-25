package io.github.schakirs.jobcopilot.profile;

import jakarta.validation.Validator;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Read, extract, check, store. JobCopilot has one user, hence one profile: a new import replaces the previous one. */
@Service
class ProfileService {

    private final CvReader reader;
    private final ProfileExtractor extractor;
    private final Validator validator;
    private final StoredProfileRepository repository;
    private final TransactionTemplate transaction;
    private final String model;

    ProfileService(CvReader reader, ProfileExtractor extractor, Validator validator, StoredProfileRepository repository,
            TransactionTemplate transaction, @Value("${spring.ai.ollama.chat.model}") String model) {
        this.reader = reader;
        this.extractor = extractor;
        this.validator = validator;
        this.repository = repository;
        this.transaction = transaction;
        this.model = model;
    }

    StoredProfile importCv(byte[] pdf) {
        // The model takes a minute on CPU: no database transaction is open while it works
        CandidateProfile profile = extractor.extract(reader.read(pdf));
        List<String> violations = validator.validate(profile).stream()
                .map(v -> v.getPropertyPath() + " : " + v.getMessage())
                .sorted()
                .toList();
        if (!violations.isEmpty()) {
            throw new InvalidCvException("L'extraction ne respecte pas les règles : rien n'a été enregistré.", violations);
        }
        StoredProfile stored = StoredProfile.of(profile, ProfileExtractor.PROMPT_VERSION, model, Instant.now());
        return transaction.execute(status -> {
            repository.deleteAll();
            return repository.save(stored);
        });
    }

    Optional<StoredProfile> current() {
        return repository.findAll().stream().findFirst();
    }
}
