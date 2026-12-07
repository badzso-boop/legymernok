package com.legymernok.backend.repository.h5p;

import com.legymernok.backend.model.h5p.H5PSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface H5PSessionRepository extends JpaRepository<H5PSession, UUID> {

    Optional<H5PSession> findByCadetIdAndMissionId(UUID cadetId, UUID missionId);

    /** Tartalom-módosításkor a félbehagyott munkamenetek érvénytelenek (más kérdések/válaszok). */
    @Modifying
    @Query("delete from H5PSession s where s.mission.id = :missionId")
    void deleteAllByMissionId(@Param("missionId") UUID missionId);

    /** Lépés/beküldés közben zárolva, hogy két párhuzamos kérés ne írja felül egymás válaszát. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from H5PSession s where s.cadet.id = :cadetId and s.mission.id = :missionId")
    Optional<H5PSession> findForUpdate(@Param("cadetId") UUID cadetId, @Param("missionId") UUID missionId);

    /**
     * Munkamenet létrehozása, ha még nincs — egyetlen atomikus utasítással, hogy két párhuzamos megnyitás
     * (pl. React StrictMode dupla effect, két fül) ne bukjon unique-sértéssel.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO h5p_sessions (id, cadet_id, mission_id, state, created_at, updated_at)
            VALUES (gen_random_uuid(), :cadetId, :missionId, CAST(:state AS jsonb), now(), now())
            ON CONFLICT (cadet_id, mission_id) DO NOTHING
            """)
    int insertIfAbsent(@Param("cadetId") UUID cadetId, @Param("missionId") UUID missionId, @Param("state") String state);
}
