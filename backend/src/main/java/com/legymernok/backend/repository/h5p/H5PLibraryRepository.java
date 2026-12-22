package com.legymernok.backend.repository.h5p;

import com.legymernok.backend.model.h5p.H5PLibrary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface H5PLibraryRepository extends JpaRepository<H5PLibrary, UUID> {

    Optional<H5PLibrary> findByMachineNameAndMajorVersionAndMinorVersion(String machineName, int majorVersion, int minorVersion);

    List<H5PLibrary> findByMachineNameAndMajorVersion(String machineName, int majorVersion);

    List<H5PLibrary> findAllByOrderByMachineNameAscMajorVersionAscMinorVersionAsc();
}
