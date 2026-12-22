package com.legymernok.backend.config;

import com.legymernok.backend.model.auth.Permission;
import com.legymernok.backend.model.auth.Role;
import com.legymernok.backend.repository.auth.PermissionRepository;
import com.legymernok.backend.repository.auth.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Mission jogok
        Permission missionRead = createPermissionIfNotFound("mission:read", "Küldetések megtekintése");
        Permission missionStart = createPermissionIfNotFound("mission:start", "Küldetés indítása");
        Permission missionCreate = createPermissionIfNotFound("mission:create", "Küldetés létrehozása");
        Permission missionEdit = createPermissionIfNotFound("mission:edit", "Küldetés szerkesztése");
        Permission missionDelete = createPermissionIfNotFound("mission:delete", "Küldetés törlése");
        Permission missionEditAny = createPermissionIfNotFound("mission:edit_any", "Bármely küldetés szerkesztése");
        Permission missionDeleteAny = createPermissionIfNotFound("mission:delete_any", "Bármely küldetés törlése");
        Permission missionCreateAnySystem = createPermissionIfNotFound("mission:create_any_system", "Küldetés létrehozása bármely rendszerbe");
        // Quiz jogok
        Permission quizViewResults = createPermissionIfNotFound("quiz:view_results", "Saját kvízeredmények megtekintése");
        Permission quizManage = createPermissionIfNotFound("quiz:manage", "Kvízek javítása és pontozása");

        // StarSystem jogok
        Permission starSystemRead = createPermissionIfNotFound("starsystem:read", "Csillagrendszer megtekintése");
        Permission starSystemCreate = createPermissionIfNotFound("starsystem:create", "Csillagrendszer létrehozása");
        Permission starSystemEdit = createPermissionIfNotFound("starsystem:edit", "Csillagrendszer szerkesztése");
        Permission starSystemDelete = createPermissionIfNotFound("starsystem:delete", "Csillagrendszer törlése");
        Permission starSystemEditAny = createPermissionIfNotFound("starsystem:edit_any", "Bármely csillagrendszer szerkesztése");
        Permission starSystemDeleteAny = createPermissionIfNotFound("starsystem:delete_any", "Bármely csillagrendszer törlése");

        // User jogok
        Permission userRead = createPermissionIfNotFound("user:read", "Felhasználók listázása");
        Permission userCreate = createPermissionIfNotFound("user:create", "Felhasználó létrehozása");
        Permission userEdit = createPermissionIfNotFound("user:edit", "Felhasználó szerkesztése");
        Permission userDelete = createPermissionIfNotFound("user:delete", "Felhasználó törlése");
        Permission inheritanceAdmin = createPermissionIfNotFound("system:inheritance", "Törölt felhasználók tartalmainak öröklése");

        // Role jogok (RBAC menedzsment)
        Permission roleRead = createPermissionIfNotFound("role:read", "Szerepkörök megtekintése");
        Permission roleWrite = createPermissionIfNotFound("role:write", "Szerepkörök kezelése (létrehozás, szerkesztés, törlés)");

        // Log jogok
        Permission logsRead = createPermissionIfNotFound("logs:read", "Rendszernaplók megtekintése");

        // Feature flag jogok
        Permission featureFlagRead = createPermissionIfNotFound("feature_flag:read", "Feature flag-ek megtekintése (admin lista)");
        Permission featureFlagWrite = createPermissionIfNotFound("feature_flag:write", "Feature flag-ek kezelése (engedélyezés/tiltás)");

        // Group jogok
        Permission groupCreate = createPermissionIfNotFound("group:create", "Mission csoport létrehozása");
        Permission groupEdit   = createPermissionIfNotFound("group:edit",   "Mission csoport szerkesztése");
        Permission groupDelete = createPermissionIfNotFound("group:delete", "Mission csoport törlése");
        Permission groupRead   = createPermissionIfNotFound("group:read",   "Mission csoport megtekintése");

        // Sector jogok (Sector Map, issue #38)
        Permission sectorRead  = createPermissionIfNotFound("sector:read",  "Szektorok megtekintése");
        Permission sectorWrite = createPermissionIfNotFound("sector:write", "Szektorok kezelése (létrehozás, szerkesztés, törlés, sorrend)");

        // H5P-missziók (plans/h5p_fejlesztesi_terv.md 1.1) — kezdetben csak ADMIN; moderátor
        // szerepkör a szerepkör-kezelőben, külön (nem beépített) szerepkörként kaphatja meg
        Permission h5pCreate = createPermissionIfNotFound("h5p:create", "H5P-misszió létrehozása");
        Permission h5pEdit = createPermissionIfNotFound("h5p:edit", "Saját H5P-tartalom szerkesztése");
        Permission h5pEditAny = createPermissionIfNotFound("h5p:edit_any", "Bármely H5P-tartalom szerkesztése");
        Permission h5pDelete = createPermissionIfNotFound("h5p:delete", "Saját H5P-misszió törlése");
        Permission h5pDeleteAny = createPermissionIfNotFound("h5p:delete_any", "Bármely H5P-misszió törlése");
        Permission h5pImport = createPermissionIfNotFound("h5p:import", ".h5p fájl importálása");
        Permission h5pExport = createPermissionIfNotFound("h5p:export", ".h5p fájl exportálása");
        Permission h5pViewResults = createPermissionIfNotFound("h5p:view_results", "H5P-missziók eredményeinek megtekintése");
        Permission h5pManageLibraries = createPermissionIfNotFound("h5p:manage_libraries", "H5P-típusok (library-k) telepítése és engedélyezése");

        // --- 2. SZEREPKÖRÖK (ROLES) LÉTREHOZÁSA ---

        // ROLE_CADET: Alap jogok (Olvasás, Indítás)
        Set<Permission> cadetPermissions = new HashSet<>();
        cadetPermissions.add(missionRead);
        cadetPermissions.add(missionStart);
        cadetPermissions.add(quizViewResults);
        cadetPermissions.add(starSystemRead);
        // 2026-08-26: a kadétok elveszítették a létrehozó jogokat — kizárólag missziókat
        // teljesítenek. Ezzel megszűnik az a csatorna, amin keresztül kadét által írt
        // szöveg egy admin chat-kontextusába (RAG-index) kerülhetett volna.
        // Ld. plans/pr0_retrieval_security_2026.md 2. szakasz.
        //   cadetPermissions.add(starSystemCreate);
        //   cadetPermissions.add(missionCreate);
        cadetPermissions.add(groupRead);
        cadetPermissions.add(sectorRead);
        createRoleIfNotFound("ROLE_CADET", cadetPermissions);

        // ROLE_ADMIN: Minden jog (Full Access)
        Set<Permission> adminPermissions = new HashSet<>();
        // Mission
        adminPermissions.add(missionRead);
        adminPermissions.add(missionStart);
        adminPermissions.add(missionCreate);
        adminPermissions.add(missionEdit);
        adminPermissions.add(missionDelete);
        adminPermissions.add(missionEditAny);
        adminPermissions.add(missionDeleteAny);
        adminPermissions.add(quizViewResults);
        adminPermissions.add(quizManage);
        adminPermissions.add(missionCreateAnySystem);
        // StarSystem
        adminPermissions.add(starSystemRead);
        adminPermissions.add(starSystemCreate);
        adminPermissions.add(starSystemEdit);
        adminPermissions.add(starSystemDelete);
        adminPermissions.add(starSystemEditAny);
        adminPermissions.add(starSystemDeleteAny);
        // User
        adminPermissions.add(userRead);
        adminPermissions.add(userCreate);
        adminPermissions.add(userEdit);
        adminPermissions.add(userDelete);
        adminPermissions.add(inheritanceAdmin);
        // Role
        adminPermissions.add(roleRead);
        adminPermissions.add(roleWrite);
        // Logs
        adminPermissions.add(logsRead);
        // Feature flags
        adminPermissions.add(featureFlagRead);
        adminPermissions.add(featureFlagWrite);
        // Group
        adminPermissions.add(groupCreate);
        adminPermissions.add(groupEdit);
        adminPermissions.add(groupDelete);
        adminPermissions.add(groupRead);
        // Sector
        adminPermissions.add(sectorRead);
        adminPermissions.add(sectorWrite);
        // H5P
        adminPermissions.add(h5pCreate);
        adminPermissions.add(h5pEdit);
        adminPermissions.add(h5pEditAny);
        adminPermissions.add(h5pDelete);
        adminPermissions.add(h5pDeleteAny);
        adminPermissions.add(h5pImport);
        adminPermissions.add(h5pExport);
        adminPermissions.add(h5pViewResults);
        adminPermissions.add(h5pManageLibraries);

        createRoleIfNotFound("ROLE_ADMIN", adminPermissions);

        // ROLE_CONTENT_CREATOR: Tartalom kezelés
        Set<Permission> contentCreatorPermissions = new HashSet<>();
        contentCreatorPermissions.add(starSystemRead);
        contentCreatorPermissions.add(starSystemCreate);
        contentCreatorPermissions.add(starSystemEdit);
        contentCreatorPermissions.add(missionRead);
        contentCreatorPermissions.add(missionCreate);
        contentCreatorPermissions.add(missionEdit);
        contentCreatorPermissions.add(groupCreate);
        contentCreatorPermissions.add(groupEdit);
        contentCreatorPermissions.add(groupDelete);
        contentCreatorPermissions.add(groupRead);
        contentCreatorPermissions.add(sectorRead);
        createRoleIfNotFound("ROLE_CONTENT_CREATOR", contentCreatorPermissions);

        System.out.println("--- Jogosultsági rendszer inicializálva (Permissions & Roles) ---");
    }

    private Permission createPermissionIfNotFound(String name, String description) {
        return permissionRepository.findByName(name)
                .orElseGet(() -> permissionRepository.save(
                        Permission.builder().name(name).description(description).build()
                ));
    }

    private Role createRoleIfNotFound(String name, Set<Permission> permissions) {
        return roleRepository.findByName(name)
                .map(existingRole -> {
                     existingRole.setPermissions(permissions);
                     return roleRepository.save(existingRole);
                })
                .orElseGet(() -> roleRepository.save(
                        Role.builder().name(name).permissions(permissions).build()
                ));
    }
}