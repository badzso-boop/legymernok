package com.legymernok.backend.repository.ConnectTables;

import com.legymernok.backend.model.ConnectTable.CadetMission;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.mission.MissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CadetMissionRepository extends JpaRepository<CadetMission, UUID> {
    void deleteAllByCadetId(UUID cadetId);
    void deleteAllByMissionId(UUID missionId);
    Optional<CadetMission> findByCadetIdAndMissionId(UUID cadetId, UUID missionId);
    List<CadetMission> findAllByCadetId(UUID cadetId);
    long countByCadetIdAndStatus(UUID cadetId, MissionStatus status);

    /** Star System-enként hány egyedi kadét indított el legalább egy standalone missziót — admin dashboard. */
    @Query("SELECT cm.mission.starSystem.id, COUNT(DISTINCT cm.cadet.id) FROM CadetMission cm GROUP BY cm.mission.starSystem.id")
    List<Object[]> countDistinctCadetsByStarSystem();

    /**
     * Teljesítettre állítja a kadét misszióját (létrehozza, ha még nincs) — egyetlen atomikus
     * utasítással, hogy két párhuzamos sikeres beküldés se ütközzön a (cadet_id, mission_id) egyediségen.
     */
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(nativeQuery = true, value = """
            INSERT INTO cadet_missions (id, cadet_id, mission_id, status, started_at, completed_at, last_updated_at)
            VALUES (gen_random_uuid(), :cadetId, :missionId, 'COMPLETED', now(), now(), now())
            ON CONFLICT (cadet_id, mission_id)
            DO UPDATE SET status = 'COMPLETED', completed_at = COALESCE(cadet_missions.completed_at, now())
            """)
    void upsertCompleted(@org.springframework.data.repository.query.Param("cadetId") UUID cadetId,
                         @org.springframework.data.repository.query.Param("missionId") UUID missionId);

    /**
     * Minden kadét-munkarepó URL-je — #65 újrakulcsolás. Típusra szándékosan nem szűr: egy misszió típusa utólag
     * változhat, a CODING-ként létrehozott repó titka pedig megmarad.
     */
    @Query("SELECT cm.repositoryUrl FROM CadetMission cm WHERE cm.repositoryUrl IS NOT NULL")
    List<String> findAllRepositoryUrls();
}
