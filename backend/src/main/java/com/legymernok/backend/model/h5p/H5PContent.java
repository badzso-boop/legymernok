package com.legymernok.backend.model.h5p;

import com.legymernok.backend.model.mission.Mission;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Egy H5P-misszió tartalma, a hivatalos H5P formátumban: {@code contentJson} a csomag
 * {@code content/content.json}-ja, {@code h5pJson} a {@code h5p.json} (cím, fő library, függőségek).
 * A médiafájlok a {@code H5PStorageService} által kezelt mappában vannak ({@code storageKey} szerint).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "h5p_contents")
public class H5PContent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mission_id", nullable = false, unique = true)
    @ToString.Exclude
    private Mission mission;

    /** Pl. {@code H5P.MultiChoice}. */
    @Column(nullable = false)
    private String mainLibrary;

    @Column(nullable = false)
    private Integer majorVersion;

    @Column(nullable = false)
    private Integer minorVersion;

    @Column(nullable = false)
    private String title;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    @ToString.Exclude
    private String contentJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    @ToString.Exclude
    private String h5pJson;

    /** A médiafájlok mappája a {@code H5PStorageService}-ben; minden import új kulcsot kap. */
    @Column(nullable = false)
    private UUID storageKey;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;
}
