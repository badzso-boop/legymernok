package com.legymernok.backend.repository.h5p;

import com.legymernok.backend.model.h5p.H5PContent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface H5PContentRepository extends JpaRepository<H5PContent, UUID> {

    Optional<H5PContent> findByMissionId(UUID missionId);
}
