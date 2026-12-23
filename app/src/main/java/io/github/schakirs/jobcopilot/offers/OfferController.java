package io.github.schakirs.jobcopilot.offers;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/offers")
class OfferController {

    /** About 5,000 tokens: a long offer fits, a pasted book does not (cost and latency guard). */
    static final int MAX_TEXT_LENGTH = 20_000;

    private final OfferService service;

    OfferController(OfferService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<OfferResponse> create(@Valid @RequestBody CreateOfferRequest request) {
        StoredOffer stored = service.create(request.text());
        return ResponseEntity.created(URI.create("/api/offers/" + stored.id())).body(OfferResponse.of(stored));
    }

    @GetMapping("/{id}")
    ResponseEntity<OfferResponse> find(@PathVariable long id) {
        return ResponseEntity.of(service.find(id).map(OfferResponse::of));
    }

    @ExceptionHandler
    ProblemDetail invalidExtraction(InvalidExtractionException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT,
                "L'extraction ne respecte pas les règles métier : rien n'a été enregistré.");
        problem.setTitle("Extraction invalide");
        problem.setProperty("violations", e.violations());
        return problem;
    }

    record CreateOfferRequest(@NotBlank @Size(max = MAX_TEXT_LENGTH) String text) {
    }

    record OfferResponse(long id, JobOffer offer, String promptVersion, String model) {

        static OfferResponse of(StoredOffer stored) {
            return new OfferResponse(stored.id(), stored.toJobOffer(), stored.promptVersion(), stored.model());
        }
    }
}
