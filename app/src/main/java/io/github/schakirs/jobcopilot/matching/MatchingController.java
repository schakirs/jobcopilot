package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.matching.MatchingService.NoProfileException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MatchingController {

    private final MatchingService matching;
    private final OfferIndexer indexer;

    MatchingController(MatchingService matching, OfferIndexer indexer) {
        this.matching = matching;
        this.indexer = indexer;
    }

    /** The offers closest to the profile, for example {@code ?contract=FREELANCE&minDailyRate=500}. */
    @GetMapping("/api/offers/matches")
    List<OfferMatch> matches(@Valid MatchCriteria criteria) {
        return matching.closestOffers(criteria);
    }

    /** To call after a change of embedding model. */
    @PostMapping("/api/matching/reindex")
    ReindexResponse reindex() {
        return new ReindexResponse(indexer.reindex(), indexer.model());
    }

    @ExceptionHandler
    ProblemDetail noProfile(NoProfileException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Importez d'abord un CV avec POST /api/profile/cv.");
        problem.setTitle("Aucun profil");
        return problem;
    }

    record ReindexResponse(int indexed, String model) {
    }
}
