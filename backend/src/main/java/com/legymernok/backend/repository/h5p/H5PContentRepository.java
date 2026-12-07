package com.legymernok.backend.repository.h5p;

import com.legymernok.backend.model.h5p.H5PContent;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface H5PContentRepository extends JpaRepository<H5PContent, UUID> {

    Optional<H5PContent> findByMissionId(UUID missionId);

    /** Import/mentés közben zárolja a sort, hogy két párhuzamos módosítás ne írja felül egymást. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from H5PContent c where c.mission.id = :missionId")
    Optional<H5PContent> findByMissionIdForUpdate(@Param("missionId") UUID missionId);
}
