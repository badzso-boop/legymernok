package com.legymernok.backend.service.h5p;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.dto.h5p.H5PContentResponse;
import com.legymernok.backend.dto.h5p.SaveH5PContentRequest;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.exception.UnauthorizedAccessException;
import com.legymernok.backend.model.auth.Permission;
import com.legymernok.backend.model.auth.Role;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.h5p.H5PContent;
import com.legymernok.backend.model.mission.Mission;
import com.legymernok.backend.model.mission.MissionType;
import com.legymernok.backend.repository.cadet.CadetRepository;
import com.legymernok.backend.repository.h5p.H5PContentRepository;
import com.legymernok.backend.repository.mission.MissionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;

import java.io.ByteArrayInputStream;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static com.legymernok.backend.service.h5p.H5PTestPackages.validMultiChoiceEntries;
import static com.legymernok.backend.service.h5p.H5PTestPackages.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class H5PContentServiceTest {

    @Mock private H5PContentRepository contentRepository;
    @Mock private MissionRepository missionRepository;
    @Mock private CadetRepository cadetRepository;
    @Mock private H5PStorageService storageService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private H5PContentService service;

    private Cadet owner;
    private Cadet other;
    private Mission mission;

    @BeforeEach
    void setUp() {
        H5PNativeTypeRegistry registry = new H5PNativeTypeRegistry();
        service = new H5PContentService(contentRepository, missionRepository, cadetRepository,
                new H5PPackageService(objectMapper, registry), storageService, registry, objectMapper);

        owner = cadet("owner");
        other = cadet("other");
        mission = Mission.builder().id(UUID.randomUUID()).owner(owner).missionType(MissionType.H5P).build();
        lenient().when(missionRepository.findById(mission.getId())).thenReturn(Optional.of(mission));
        lenient().when(contentRepository.save(any(H5PContent.class))).thenAnswer(i -> {
            H5PContent c = i.getArgument(0);
            if (c.getId() == null) c.setId(UUID.randomUUID());
            return c;
        });
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private Cadet cadet(String username) {
        Cadet cadet = new Cadet();
        cadet.setId(UUID.randomUUID());
        cadet.setUsername(username);
        cadet.setRoles(new HashSet<>());
        return cadet;
    }

    private void loginAs(Cadet cadet, String... authorities) {
        Set<Permission> permissions = new HashSet<>();
        for (String name : authorities) {
            Permission p = new Permission();
            p.setName(name);
            permissions.add(p);
        }
        Role role = new Role();
        role.setName("TEST_ROLE");
        role.setPermissions(permissions);
        cadet.setRoles(Set.of(role));
        SecurityContextHolder.setContext(new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken(cadet.getUsername(), null, cadet.getAuthorities())));
        when(cadetRepository.findByUsername(cadet.getUsername())).thenReturn(Optional.of(cadet));
    }

    private SaveH5PContentRequest mcRequest() throws Exception {
        return SaveH5PContentRequest.builder()
                .mainLibrary("H5P.MultiChoice")
                .title("  Rakéta kvíz  ")
                .content(objectMapper.readTree(H5PTestPackages.MC_CONTENT_JSON))
                .build();
    }

    @Test
    void importPackage_ownerWithImportAndEdit_storesContentAndMedia() {
        loginAs(owner, "h5p:import", "h5p:edit");

        H5PContentResponse response = service.importPackage(mission.getId(),
                new ByteArrayInputStream(zip(validMultiChoiceEntries())));

        assertThat(response.getMainLibrary()).isEqualTo("H5P.MultiChoice");
        assertThat(response.getContent().path("answers")).hasSize(2);
        verify(storageService).replaceContentFiles(any(UUID.class), argThat(files -> files.containsKey("images/rocket.png")));
    }

    @Test
    void importPackage_ownerWithoutImportPermission_isRejected() {
        loginAs(owner, "h5p:edit");

        assertThrows(UnauthorizedAccessException.class, () -> service.importPackage(mission.getId(),
                new ByteArrayInputStream(zip(validMultiChoiceEntries()))));
        verify(contentRepository, never()).save(any());
        verifyNoInteractions(storageService);
    }

    @Test
    void importPackage_otherUserWithoutEditAny_isRejected() {
        loginAs(other, "h5p:import", "h5p:edit");

        assertThrows(UnauthorizedAccessException.class, () -> service.importPackage(mission.getId(),
                new ByteArrayInputStream(zip(validMultiChoiceEntries()))));
        verify(contentRepository, never()).save(any());
    }

    @Test
    void importPackage_intoNonH5PMission_isRejected() {
        loginAs(owner, "h5p:import", "h5p:edit");
        mission.setMissionType(MissionType.QUIZ);

        assertThrows(InvalidRequestException.class, () -> service.importPackage(mission.getId(),
                new ByteArrayInputStream(zip(validMultiChoiceEntries()))));
    }

    @Test
    void saveContent_ownerWithEdit_generatesH5pJsonAndTrimsTitle() throws Exception {
        loginAs(owner, "h5p:edit");
        when(contentRepository.findByMissionId(mission.getId())).thenReturn(Optional.empty());

        H5PContentResponse response = service.saveContent(mission.getId(), mcRequest());

        assertThat(response.getTitle()).isEqualTo("Rakéta kvíz");
        assertThat(response.getMajorVersion()).isEqualTo(1);
        assertThat(response.getMinorVersion()).isEqualTo(16);
        verify(contentRepository).save(argThat(c ->
                c.getH5pJson().contains("\"mainLibrary\":\"H5P.MultiChoice\"")));
    }

    @Test
    void saveContent_otherUserWithEditAny_isAllowed() throws Exception {
        loginAs(other, "h5p:edit_any");
        when(contentRepository.findByMissionId(mission.getId())).thenReturn(Optional.empty());

        service.saveContent(mission.getId(), mcRequest());

        verify(contentRepository).save(any(H5PContent.class));
    }

    @Test
    void saveContent_otherUserWithOnlyEdit_isRejected() throws Exception {
        loginAs(other, "h5p:edit");

        assertThrows(UnauthorizedAccessException.class, () -> service.saveContent(mission.getId(), mcRequest()));
        verify(contentRepository, never()).save(any());
    }

    @Test
    void saveContent_unsupportedLibrary_isRejected() throws Exception {
        loginAs(owner, "h5p:edit");
        SaveH5PContentRequest request = mcRequest();
        request.setMainLibrary("H5P.MemoryGame");

        assertThrows(InvalidRequestException.class, () -> service.saveContent(mission.getId(), request));
        verify(contentRepository, never()).save(any());
    }

    @Test
    void saveContent_nonObjectContent_isRejected() throws Exception {
        loginAs(owner, "h5p:edit");
        SaveH5PContentRequest request = mcRequest();
        request.setContent(objectMapper.readTree("[1,2]"));

        assertThrows(InvalidRequestException.class, () -> service.saveContent(mission.getId(), request));
    }

    @Test
    void exportPackage_ownerWithoutExportPermission_isRejected() {
        loginAs(owner, "h5p:edit");

        assertThrows(UnauthorizedAccessException.class, () -> service.exportPackage(mission.getId()));
    }

    @Test
    void exportPackage_otherUserWithExportButNoEditAny_isRejected() {
        loginAs(other, "h5p:export");

        assertThrows(UnauthorizedAccessException.class, () -> service.exportPackage(mission.getId()));
    }

    @Test
    void exportPackage_ownerWithExport_buildsZip() {
        loginAs(owner, "h5p:export");
        H5PContent content = H5PContent.builder().id(UUID.randomUUID()).mission(mission)
                .mainLibrary("H5P.MultiChoice").majorVersion(1).minorVersion(16).title("t")
                .h5pJson(H5PTestPackages.MC_H5P_JSON).contentJson(H5PTestPackages.MC_CONTENT_JSON).build();
        when(contentRepository.findByMissionId(mission.getId())).thenReturn(Optional.of(content));
        when(storageService.readContentFiles(content.getId())).thenReturn(java.util.Map.of());

        H5PContentService.ExportedPackage exported = service.exportPackage(mission.getId());

        assertThat(exported.filename()).isEqualTo("mission-" + mission.getId() + ".h5p");
        assertThat(exported.data()).isNotEmpty();
    }

    @Test
    void getForEditor_otherUserWithoutEditAny_isRejected() {
        loginAs(other, "h5p:edit");

        assertThrows(UnauthorizedAccessException.class, () -> service.getForEditor(mission.getId()));
    }

    @Test
    void deleteForMission_deletesRowAndFiles() {
        H5PContent content = H5PContent.builder().id(UUID.randomUUID()).mission(mission).build();
        when(contentRepository.findByMissionId(mission.getId())).thenReturn(Optional.of(content));

        service.deleteForMission(mission.getId());

        verify(contentRepository).delete(content);
        verify(storageService).deleteContent(eq(content.getId()));
    }
}
