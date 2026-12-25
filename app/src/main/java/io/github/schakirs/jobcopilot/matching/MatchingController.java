package io.github.schakirs.jobcopilot.matching;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matching")
class MatchingController {

    private final OfferIndexer indexer;

    MatchingController(OfferIndexer indexer) {
        this.indexer = indexer;
    }

    /** To call after a change of embedding model. */
    @PostMapping("/reindex")
    ReindexResponse reindex() {
        return new ReindexResponse(indexer.reindex(), indexer.model());
    }

    record ReindexResponse(int indexed, String model) {
    }
}
