package com.legymernok.backend.repository.mission;

import com.legymernok.backend.model.mission.MissionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MissionResultRepository extends JpaRepository<MissionResult, UUID> {

    List<MissionResult> findAllByCadetId(UUID cadetId);

    boolean existsByMissionIdAndCadetId(UUID missionId, UUID cadetId);

    Optional<MissionResult> findByMissionIdAndCadetIdAndSubmissionHash(UUID missionId, UUID cadetId, String submissionHash);

    // A CODING-missziók CI-eredményei (#65) nem kvíz-események: minden push egy sort ír, a feedet elárasztanák.
    List<MissionResult> findTop20ByCadet_IdInAndMission_MissionTypeNotOrderByCompletedAtDesc(
            List<UUID> cadetIds, com.legymernok.backend.model.mission.MissionType excludedType);

    void deleteAllByMissionId(UUID missionId);

    void deleteAllByCadetId(UUID cadetId);
}
