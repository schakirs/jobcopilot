package io.github.schakirs.jobcopilot.matching;

import io.github.schakirs.jobcopilot.offers.ContractType;
import io.github.schakirs.jobcopilot.offers.RemotePolicy;
import io.github.schakirs.jobcopilot.offers.Seniority;
import jakarta.validation.constraints.Positive;
import java.util.List;

/** The hard criteria of a search. An empty list, or {@code null}, means "no filter". */
record MatchCriteria(
        List<ContractType> contract,
        List<RemotePolicy> remote,
        List<Seniority> seniority,
        @Positive Integer minDailyRate) {

    static final MatchCriteria NONE = new MatchCriteria(null, null, null, null);

    MatchCriteria {
        contract = contract == null ? List.of() : List.copyOf(contract);
        remote = remote == null ? List.of() : List.copyOf(remote);
        seniority = seniority == null ? List.of() : List.copyOf(seniority);
    }
}
