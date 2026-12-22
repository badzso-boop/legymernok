package com.legymernok.backend.model.h5p;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

/**
 * Egy telepített hivatalos H5P-library (V15). A kódja a {@code <h5p.storage.path>/libraries/<folderName()>/}
 * mappában van; a hivatalos lejátszó onnan tölti be (nginx {@code /h5p-files/libraries/}).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "h5p_libraries")
public class H5PLibrary {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "machine_name", nullable = false, length = 127)
    private String machineName;

    @Column(name = "major_version", nullable = false)
    private int majorVersion;

    @Column(name = "minor_version", nullable = false)
    private int minorVersion;

    @Column(name = "patch_version", nullable = false)
    private int patchVersion;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private boolean runnable;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "installed_by")
    private UUID installedBy;

    @CreationTimestamp
    @Column(name = "installed_at", updatable = false)
    private Instant installedAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    /** A library mappája, ahogy a H5P (és a h5p-standalone) keresi: {@code H5P.MemoryGame-1.3}. */
    public String folderName() {
        return machineName + "-" + majorVersion + "." + minorVersion;
    }
}
