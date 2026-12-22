package com.legymernok.backend.service.h5p.scoring;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Gépnév → pontozó. Ha egy natív típusnak még nincs pontozója, nem játszható le. */
@Component
public class H5PScorerRegistry {

    private final Map<String, H5PScorer> scorers;

    public H5PScorerRegistry(List<H5PScorer> scorers) {
        this.scorers = scorers.stream().collect(Collectors.toMap(H5PScorer::machineName, Function.identity()));
    }

    public Optional<H5PScorer> find(String machineName) {
        return Optional.ofNullable(scorers.get(machineName));
    }
}
