package com.legymernok.backend.repository.h5p;

import com.legymernok.backend.model.h5p.H5PAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface H5PAttemptRepository extends JpaRepository<H5PAttempt, UUID> {

    boolean existsByCadetIdAndMissionIdAndPassedTrue(UUID cadetId, UUID missionId);

    boolean existsByCadetIdAndMissionId(UUID cadetId, UUID missionId);

    Optional<H5PAttempt> findFirstByCadetIdAndMissionIdOrderBySubmittedAtDesc(UUID cadetId, UUID missionId);
}
