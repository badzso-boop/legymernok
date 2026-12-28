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
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;

import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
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
    @Mock private H5PLibraryService libraryService;
    @Mock private com.legymernok.backend.repository.h5p.H5PSessionRepository sessionRepository;
    @TempDir Path storageRoot;

    private H5PStorageService storageService;
    private final TestTxManager txManager = new TestTxManager();

    /** Valódi tranzakció-szinkronizációt futtató, DB nélküli tranzakciókezelő. */
    static class TestTxManager extends AbstractPlatformTransactionManager {
        /** Ha meg van adva, az ennyiedik commit hibával elszáll (1-től számozva). */
        Integer failOnCommit;
        int commits;

        @Override protected Object doGetTransaction() { return new Object(); }
        @Override protected void doBegin(Object transaction, TransactionDefinition definition) { }
        @Override protected void doCommit(DefaultTransactionStatus status) {
            commits++;
            if (failOnCommit != null && commits == failOnCommit) throw new TransactionSystemException("commit failed");
        }
        @Override protected void doRollback(DefaultTransactionStatus status) { }
    }

    private final ObjectMapper objectMapper = new ObjectMapper();
    private H5PContentService service;

    private Cadet owner;
    private Cadet other;
    private Mission mission;

    @BeforeEach
    void setUp() {
        H5PNativeTypeRegistry registry = new H5PNativeTypeRegistry();
        storageService = new H5PStorageService(storageRoot.toString());
        service = new H5PContentService(contentRepository, missionRepository, cadetRepository,
                new H5PPackageService(objectMapper), storageService, registry, objectMapper,
                new TransactionTemplate(txManager), sessionRepository,
                new com.legymernok.backend.service.h5p.scoring.H5PScorerRegistry(java.util.List.of(
                        new com.legymernok.backend.service.h5p.scoring.SingleChoiceSetScorer(objectMapper),
                        new com.legymernok.backend.service.h5p.scoring.BranchingScenarioScorer(objectMapper))),
                libraryService);

        owner = cadet("owner");
        other = cadet("other");
        mission = Mission.builder().id(UUID.randomUUID()).owner(owner).missionType(MissionType.H5P).build();
        lenient().when(missionRepository.findById(mission.getId())).thenReturn(Optional.of(mission));
        lenient().when(contentRepository.saveAndFlush(any(H5PContent.class))).thenAnswer(i -> {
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
        lenient().when(cadetRepository.findByUsername(cadet.getUsername())).thenReturn(Optional.of(cadet));
    }

    private SaveH5PContentRequest mcRequest() throws Exception {
        return SaveH5PContentRequest.builder()
                .mainLibrary("H5P.MultiChoice")
                .title("  Rakéta kvíz  ")
                .content(objectMapper.readTree(H5PTestPackages.MC_CONTENT_JSON))
                .build();
    }

    private ByteArrayInputStream validPackage() {
        return new ByteArrayInputStream(zip(validMultiChoiceEntries()));
    }

    private long contentDirCount() throws Exception {
        Path dir = storageRoot.resolve("content");
        if (!Files.exists(dir)) return 0;
        try (Stream<Path> list = Files.list(dir)) {
            return list.count();
        }
    }

    @Test
    void importPackage_ownerWithImportAndEdit_storesContentAndMedia() {
        loginAs(owner, "h5p:import", "h5p:edit");
        when(contentRepository.findByMissionIdForUpdate(mission.getId())).thenReturn(Optional.empty());

        H5PContentResponse response = service.importPackage(mission.getId(), validPackage());

        assertThat(response.getMainLibrary()).isEqualTo("H5P.MultiChoice");
        assertThat(response.getContent().path("answers")).hasSize(2);
        assertThat(response.getMediaFiles()).containsExactly("images/rocket.png");
    }

    @Test
    void importPackage_reimport_deletesOldFilesAfterCommit() throws Exception {
        loginAs(owner, "h5p:import", "h5p:edit");
        UUID oldKey = UUID.randomUUID();
        storageService.sinkFor(oldKey).write("old.png", new ByteArrayInputStream(new byte[]{1}), 10);
        H5PContent existing = H5PContent.builder().id(UUID.randomUUID()).mission(mission).storageKey(oldKey).build();
        when(contentRepository.findByMissionIdForUpdate(mission.getId())).thenReturn(Optional.of(existing));

        service.importPackage(mission.getId(), validPackage());

        assertThat(storageService.listContentFiles(oldKey)).isEmpty();
        assertThat(storageService.listContentFiles(existing.getStorageKey())).containsExactly("images/rocket.png");
        assertThat(contentDirCount()).isEqualTo(1);
    }

    @Test
    void importPackage_commitFails_keepsOldFilesAndRemovesNewOnes() throws Exception {
        loginAs(owner, "h5p:import", "h5p:edit");
        UUID oldKey = UUID.randomUUID();
        storageService.sinkFor(oldKey).write("old.png", new ByteArrayInputStream(new byte[]{1}), 10);
        H5PContent existing = H5PContent.builder().id(UUID.randomUUID()).mission(mission).storageKey(oldKey).build();
        when(contentRepository.findByMissionIdForUpdate(mission.getId())).thenReturn(Optional.of(existing));
        txManager.failOnCommit = 2; // 1. = jogellenőrzés, 2. = az írási tranzakció

        assertThrows(TransactionSystemException.class, () -> service.importPackage(mission.getId(), validPackage()));

        assertThat(storageService.listContentFiles(oldKey)).containsExactly("old.png");
        assertThat(contentDirCount()).isEqualTo(1);
    }

    private static java.util.Map<String, byte[]> memoryGameEntries() {
        java.util.Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.put("h5p.json", ("{\"title\":\"Memória\",\"mainLibrary\":\"H5P.MemoryGame\",\"preloadedDependencies\":"
                + "[{\"machineName\":\"H5P.MemoryGame\",\"majorVersion\":1,\"minorVersion\":3}]}").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return entries;
    }

    @Test
    void importPackage_nonNativeType_requiresAnInstalledEnabledLibrary() throws Exception {
        loginAs(owner, "h5p:import", "h5p:edit");
        doThrow(new InvalidRequestException("Ez a H5P-típus nincs telepítve: H5P.MemoryGame 1.3"))
                .when(libraryService).requirePlayable(eq("H5P.MemoryGame"), eq(1), eq(3), any());

        assertThrows(InvalidRequestException.class,
                () -> service.importPackage(mission.getId(), new ByteArrayInputStream(zip(memoryGameEntries()))));
        assertThat(contentDirCount()).isZero();
        verify(contentRepository, never()).saveAndFlush(any());
    }

    @Test
    void importPackage_nonNativeType_withInstalledLibrary_isImported() throws Exception {
        loginAs(owner, "h5p:import", "h5p:edit");
        when(contentRepository.findByMissionIdForUpdate(mission.getId())).thenReturn(Optional.empty());

        H5PContentResponse response = service.importPackage(mission.getId(), new ByteArrayInputStream(zip(memoryGameEntries())));

        assertThat(response.getMainLibrary()).isEqualTo("H5P.MemoryGame");
        verify(libraryService).requirePlayable(eq("H5P.MemoryGame"), eq(1), eq(3), any());
    }

    @Test
    void importPackage_nativeMachineNameWithOtherMajor_isRejectedEvenIfALibraryExists() throws Exception {
        loginAs(owner, "h5p:import", "h5p:edit");
        java.util.Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.put("h5p.json", H5PTestPackages.MC_H5P_JSON.replace("\"majorVersion\":1,\"minorVersion\":16",
                "\"majorVersion\":2,\"minorVersion\":0").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertThrows(InvalidRequestException.class,
                () -> service.importPackage(mission.getId(), new ByteArrayInputStream(zip(entries))));
        verify(libraryService, never()).requirePlayable(any(), anyInt(), anyInt(), any());
    }

    @Test
    void importPackage_nativeType_doesNotNeedALibrary() {
        loginAs(owner, "h5p:import", "h5p:edit");
        when(contentRepository.findByMissionIdForUpdate(mission.getId())).thenReturn(Optional.empty());
        service.importPackage(mission.getId(), validPackage());
        verify(libraryService, never()).requirePlayable(any(), anyInt(), anyInt(), any());
    }

    @Test
    void importPackage_invalidPackage_leavesNoFilesBehind() throws Exception {
        loginAs(owner, "h5p:import", "h5p:edit");
        java.util.Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.put("content/z.html", new byte[]{1});

        assertThrows(InvalidRequestException.class,
                () -> service.importPackage(mission.getId(), new ByteArrayInputStream(zip(entries))));
        assertThat(contentDirCount()).isZero();
        verify(contentRepository, never()).saveAndFlush(any());
    }

    @Test
    void importPackage_ownerWithoutImportPermission_isRejected() throws Exception {
        loginAs(owner, "h5p:edit");

        assertThrows(UnauthorizedAccessException.class, () -> service.importPackage(mission.getId(), validPackage()));
        verify(contentRepository, never()).saveAndFlush(any());
        assertThat(contentDirCount()).isZero();
    }

    @Test
    void importPackage_otherUserWithoutEditAny_isRejected() {
        loginAs(other, "h5p:import", "h5p:edit");

        assertThrows(UnauthorizedAccessException.class, () -> service.importPackage(mission.getId(), validPackage()));
        verify(contentRepository, never()).saveAndFlush(any());
    }

    @Test
    void importPackage_intoNonH5PMission_isRejected() {
        loginAs(owner, "h5p:import", "h5p:edit");
        mission.setMissionType(MissionType.QUIZ);

        assertThrows(InvalidRequestException.class, () -> service.importPackage(mission.getId(), validPackage()));
    }

    @Test
    void saveContent_ownerWithEdit_generatesH5pJsonAndTrimsTitle() throws Exception {
        loginAs(owner, "h5p:edit");
        when(contentRepository.findByMissionIdForUpdate(mission.getId())).thenReturn(Optional.empty());

        H5PContentResponse response = service.saveContent(mission.getId(), mcRequest());

        assertThat(response.getTitle()).isEqualTo("Rakéta kvíz");
        assertThat(response.getMajorVersion()).isEqualTo(1);
        assertThat(response.getMinorVersion()).isEqualTo(16);
        verify(contentRepository).saveAndFlush(argThat(c ->
                c.getH5pJson().contains("\"mainLibrary\":\"H5P.MultiChoice\"")));
    }

    @Test
    void saveContent_otherUserWithEditAny_isAllowed() throws Exception {
        loginAs(other, "h5p:edit_any");
        when(contentRepository.findByMissionIdForUpdate(mission.getId())).thenReturn(Optional.empty());

        service.saveContent(mission.getId(), mcRequest());

        verify(contentRepository).saveAndFlush(any(H5PContent.class));
    }

    @Test
    void saveContent_otherUserWithOnlyEdit_isRejected() throws Exception {
        loginAs(other, "h5p:edit");

        assertThrows(UnauthorizedAccessException.class, () -> service.saveContent(mission.getId(), mcRequest()));
        verify(contentRepository, never()).saveAndFlush(any());
    }

    @Test
    void saveContent_unsupportedLibrary_isRejected() throws Exception {
        loginAs(owner, "h5p:edit");
        SaveH5PContentRequest request = mcRequest();
        request.setMainLibrary("H5P.MemoryGame");

        assertThrows(InvalidRequestException.class, () -> service.saveContent(mission.getId(), request));
        verify(contentRepository, never()).saveAndFlush(any());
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
    void exportPackage_ownerWithExport_buildsZip() throws Exception {
        loginAs(owner, "h5p:export");
        UUID key = UUID.randomUUID();
        storageService.sinkFor(key).write("images/rocket.png", new ByteArrayInputStream(new byte[]{7}), 10);
        H5PContent content = H5PContent.builder().id(UUID.randomUUID()).mission(mission)
                .mainLibrary("H5P.MultiChoice").majorVersion(1).minorVersion(16).title("t").storageKey(key)
                .h5pJson(H5PTestPackages.MC_H5P_JSON).contentJson(H5PTestPackages.MC_CONTENT_JSON).build();
        when(contentRepository.findByMissionId(mission.getId())).thenReturn(Optional.of(content));

        H5PContentService.ExportedPackage exported = service.exportPackage(mission.getId());
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        exported.writer().writeTo(out);

        assertThat(exported.filename()).isEqualTo("mission-" + mission.getId() + ".h5p");
        java.util.Map<String, byte[]> media = new java.util.HashMap<>();
        new H5PPackageService(objectMapper)
                .parse(new ByteArrayInputStream(out.toByteArray()), H5PTestPackages.memorySink(media));
        assertThat(media.get("images/rocket.png")).containsExactly(7);
    }

    @Test
    void getForEditor_otherUserWithoutEditAny_isRejected() {
        loginAs(other, "h5p:edit");

        assertThrows(UnauthorizedAccessException.class, () -> service.getForEditor(mission.getId()));
    }

    private H5PContent contentWithFile() {
        UUID key = UUID.randomUUID();
        storageService.sinkFor(key).write("a.png", new ByteArrayInputStream(new byte[]{1}), 10);
        H5PContent content = H5PContent.builder().id(UUID.randomUUID()).mission(mission).storageKey(key).build();
        when(contentRepository.findByMissionId(mission.getId())).thenReturn(Optional.of(content));
        return content;
    }

    @Test
    void deleteForMission_committed_deletesRowAndFiles() {
        H5PContent content = contentWithFile();

        new TransactionTemplate(txManager).executeWithoutResult(status -> service.deleteForMission(mission.getId()));

        verify(contentRepository).delete(content);
        assertThat(storageService.listContentFiles(content.getStorageKey())).isEmpty();
    }

    @Test
    void deleteForMission_rolledBack_keepsFiles() {
        H5PContent content = contentWithFile();

        new TransactionTemplate(txManager).executeWithoutResult(status -> {
            service.deleteForMission(mission.getId());
            status.setRollbackOnly();
        });

        assertThat(storageService.listContentFiles(content.getStorageKey())).containsExactly("a.png");
    }

    @Test
    void saveContent_invalidSingleChoiceSet_isRejected() throws Exception {
        loginAs(owner, "h5p:edit");
        SaveH5PContentRequest request = SaveH5PContentRequest.builder()
                .mainLibrary("H5P.SingleChoiceSet").title("Villám")
                .content(objectMapper.readTree("{\"choices\":[{\"question\":\"Q\",\"answers\":[\"csak egy\"]}]}"))
                .build();

        assertThrows(InvalidRequestException.class, () -> service.saveContent(mission.getId(), request));
        verify(contentRepository, never()).saveAndFlush(any());
    }

    @Test
    void saveContent_branchingScenario_isValidatedAndListsChildLibraries() throws Exception {
        loginAs(owner, "h5p:edit");
        SaveH5PContentRequest request = SaveH5PContentRequest.builder()
                .mainLibrary("H5P.BranchingScenario").title("Történet")
                .content(objectMapper.readTree(Path.of("../h5p-stories/a-szag-nyomaban/content/content.json").toFile()))
                .build();
        when(contentRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

        service.saveContent(mission.getId(), request);

        org.mockito.ArgumentCaptor<H5PContent> saved = org.mockito.ArgumentCaptor.forClass(H5PContent.class);
        verify(contentRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getMajorVersion()).isEqualTo(1);
        assertThat(saved.getValue().getMinorVersion()).isEqualTo(11);
        assertThat(objectMapper.readTree(saved.getValue().getH5pJson()).path("preloadedDependencies").findValuesAsText("machineName"))
                .containsExactlyInAnyOrder("H5P.BranchingScenario", "H5P.AdvancedText", "H5P.BranchingQuestion", "H5P.Image");

        SaveH5PContentRequest broken = SaveH5PContentRequest.builder()
                .mainLibrary("H5P.BranchingScenario").title("Történet")
                .content(objectMapper.readTree("{\"branchingScenario\":{\"content\":[]}}")).build();
        assertThrows(InvalidRequestException.class, () -> service.saveContent(mission.getId(), broken));
    }

    @Test
    void saveContent_titleOnlyChange_keepsRunningSessions() throws Exception {
        loginAs(owner, "h5p:edit");
        H5PContent existing = H5PContent.builder().id(UUID.randomUUID()).mission(mission).storageKey(UUID.randomUUID())
                .mainLibrary("H5P.MultiChoice").majorVersion(1).minorVersion(16).title("régi")
                .contentJson(objectMapper.writeValueAsString(mcRequest().getContent())).h5pJson("{}").build();
        when(contentRepository.findByMissionIdForUpdate(mission.getId())).thenReturn(Optional.of(existing));

        service.saveContent(mission.getId(), mcRequest());

        verify(sessionRepository, never()).deleteAllByMissionId(any());
    }
}
