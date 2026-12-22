package com.legymernok.backend.service.h5p;

import com.legymernok.backend.exception.UnauthorizedAccessException;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.mission.Mission;
import org.springframework.security.core.GrantedAuthority;

/**
 * A {@code h5p:*} jogosultságok ellenőrzése (plans/h5p_fejlesztesi_terv.md 1.1).
 *
 * <p>Saját tartalomhoz a sima jog kell (pl. {@code h5p:edit}), máséhoz az {@code _any}
 * változat — ugyanaz a minta, mint a {@code MissionService.requireMissionEditAccess}-ben.
 * A {@code MissionService} is ezt hívja, ha a misszió típusa H5P, hogy a sima
 * {@code mission:*} végpontokon keresztül se lehessen H5P-missziót kezelni a jog nélkül.
 */
public final class H5PPermissions {

    public static final String CREATE = "h5p:create";
    public static final String EDIT = "h5p:edit";
    public static final String EDIT_ANY = "h5p:edit_any";
    public static final String DELETE = "h5p:delete";
    public static final String DELETE_ANY = "h5p:delete_any";
    public static final String IMPORT = "h5p:import";
    public static final String EXPORT = "h5p:export";
    public static final String VIEW_RESULTS = "h5p:view_results";
    public static final String MANAGE_LIBRARIES = "h5p:manage_libraries";

    private H5PPermissions() {
    }

    public static void requireCreate(Cadet cadet) {
        if (!has(cadet, CREATE)) {
            throw new UnauthorizedAccessException("You do not have permission to create H5P missions.");
        }
    }

    public static void requireEdit(Cadet cadet, Mission mission) {
        if (!(has(cadet, EDIT_ANY) || (isOwner(cadet, mission) && has(cadet, EDIT)))) {
            throw new UnauthorizedAccessException("You do not have permission to edit this H5P mission.");
        }
    }

    public static void requireDelete(Cadet cadet, Mission mission) {
        if (!(has(cadet, DELETE_ANY) || (isOwner(cadet, mission) && has(cadet, DELETE)))) {
            throw new UnauthorizedAccessException("You do not have permission to delete this H5P mission.");
        }
    }

    public static void requireImport(Cadet cadet, Mission mission) {
        requireEdit(cadet, mission);
        if (!has(cadet, IMPORT)) {
            throw new UnauthorizedAccessException("You do not have permission to import H5P packages.");
        }
    }

    public static void requireExport(Cadet cadet, Mission mission) {
        if (!(has(cadet, EXPORT) && (isOwner(cadet, mission) || has(cadet, EDIT_ANY)))) {
            throw new UnauthorizedAccessException("You do not have permission to export this H5P mission.");
        }
    }

    private static boolean isOwner(Cadet cadet, Mission mission) {
        return mission.getOwner() != null && mission.getOwner().getId().equals(cadet.getId());
    }

    private static boolean has(Cadet cadet, String authority) {
        return cadet.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority::equals);
    }
}
