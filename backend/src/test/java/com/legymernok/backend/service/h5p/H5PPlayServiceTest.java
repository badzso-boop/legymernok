package com.legymernok.backend.service.h5p;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.dto.h5p.H5PAttemptResponse;
import com.legymernok.backend.dto.h5p.H5PPlayResponse;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.exception.ResourceNotFoundException;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.h5p.H5PAttempt;
import com.legymernok.backend.model.h5p.H5PContent;
import com.legymernok.backend.model.mission.Mission;
import com.legymernok.backend.model.mission.MissionType;
import com.legymernok.backend.repository.ConnectTables.CadetMissionRepository;
import com.legymernok.backend.repository.cadet.CadetRepository;
import com.legymernok.backend.repository.h5p.H5PAttemptRepository;
import com.legymernok.backend.repository.h5p.H5PContentRepository;
import com.legymernok.backend.repository.mission.MissionRepository;
import com.legymernok.backend.service.h5p.scoring.H5PScorerRegistry;
import com.legymernok.backend.service.h5p.scoring.MultiChoiceScorer;
import com.legymernok.backend.service.h5p.scoring.TrueFalseScorer;
import com.legymernok.backend.service.streak.StreakService;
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

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class H5PPlayServiceTest {

    @Mock private H5PContentRepository contentRepository;
    @Mock private H5PAttemptRepository attemptRepository;
    @Mock private com.legymernok.backend.repository.h5p.H5PSessionRepository sessionRepository;
    @Mock private MissionRepository missionRepository;
    @Mock private CadetRepository cadetRepository;
    @Mock private CadetMissionRepository cadetMissionRepository;
    @Mock private StreakService streakService;
    @Mock private H5PLibraryService libraryService;
    @TempDir Path storageRoot;

    private final ObjectMapper om = new ObjectMapper();
    private H5PPlayService service;
    private H5PStorageService storage;
    private Cadet cadet;
    private Mission mission;
    private H5PContent content;

    @BeforeEach
    void setUp() {
        storage = new H5PStorageService(storageRoot.toString());
        H5PScorerRegistry registry = new H5PScorerRegistry(List.of(new MultiChoiceScorer(om), new TrueFalseScorer(om),
                new com.legymernok.backend.service.h5p.scoring.SingleChoiceSetScorer(om),
                new com.legymernok.backend.service.h5p.scoring.BlanksScorer(om),
                new com.legymernok.backend.service.h5p.scoring.DragTextScorer(om),
                new com.legymernok.backend.service.h5p.scoring.BranchingScenarioScorer(om)));
        service = new H5PPlayService(contentRepository, attemptRepository, sessionRepository, missionRepository, cadetRepository,
                cadetMissionRepository, registry, storage, streakService, om, libraryService);

        cadet = new Cadet();
        cadet.setId(UUID.randomUUID());
        cadet.setUsername("kadet");
        cadet.setRoles(new HashSet<>());
        SecurityContextHolder.setContext(new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken("kadet", null, List.of())));
        lenient().when(cadetRepository.findByUsername("kadet")).thenReturn(Optional.of(cadet));

        mission = Mission.builder().id(UUID.randomUUID()).missionType(MissionType.H5P).build();
        content = H5PContent.builder().id(UUID.randomUUID()).mission(mission).storageKey(UUID.randomUUID())
                .mainLibrary("H5P.MultiChoice").majorVersion(1).minorVersion(16).title("Rakéta")
                .contentJson(H5PTestPackages.MC_CONTENT_JSON).h5pJson(H5PTestPackages.MC_H5P_JSON).build();
        lenient().when(missionRepository.findById(mission.getId())).thenReturn(Optional.of(mission));
        lenient().when(contentRepository.findByMissionId(mission.getId())).thenReturn(Optional.of(content));
        lenient().when(attemptRepository.save(any(H5PAttempt.class))).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getPlay_neverExposesCorrectAnswers() throws Exception {
        H5PPlayResponse play = service.getPlay(mission.getId());

        assertThat(om.writeValueAsString(play.getContent())).doesNotContain("\"correct\"");
        assertThat(play.getMeta().path("singleAnswer").asBoolean()).isTrue();
        assertThat(play.getContent().path("answers")).hasSize(2);
    }

    @Test
    void getPlay_blanks_neverExposesSolutions() throws Exception {
        content.setMainLibrary("H5P.Blanks");
        content.setContentJson("{\"text\":\"<p>Fill</p>\",\"questions\":[\"<p>The *secretsky/altsky:look up* is *secretblue*.</p>\"],"
                + "\"behaviour\":{\"caseSensitive\":false}}");

        H5PPlayResponse play = service.getPlay(mission.getId());

        String json = om.writeValueAsString(play);
        assertThat(json).doesNotContain("secretsky").doesNotContain("altsky").doesNotContain("secretblue").doesNotContain("questions");
        assertThat(play.getMeta().path("blankCount").asInt()).isEqualTo(2);
    }

    @Test
    void getPlay_dragText_neverExposesTextFieldOrFeedbacks() throws Exception {
        content.setMainLibrary("H5P.DragText");
        content.setContentJson("{\"taskDescription\":\"<p>Drag</p>\",\"textField\":\"A *cat\\\\+secretyes\\\\-secretno* sat.\","
                + "\"distractors\":\"*dog*\"}");

        H5PPlayResponse play = service.getPlay(mission.getId());

        String json = om.writeValueAsString(play);
        assertThat(json).doesNotContain("textField").doesNotContain("distractors").doesNotContain("secretyes").doesNotContain("secretno");
        assertThat(play.getContent().path("words")).hasSize(2);
    }

    @Test
    void submit_correctAnswer_marksMissionCompletedAndRecordsStreak() throws Exception {
        H5PAttemptResponse result = service.submit(mission.getId(), om.readTree("{\"selected\":[0]}"));

        assertThat(result.getPassed()).isTrue();
        assertThat(result.getScore()).isEqualTo(1);
        verify(cadetMissionRepository).upsertCompleted(cadet.getId(), mission.getId());
        verify(streakService).recordActivity(cadet.getId());
    }

    @Test
    void submit_wrongAnswer_savesAttemptButDoesNotComplete() throws Exception {
        H5PAttemptResponse result = service.submit(mission.getId(), om.readTree("{\"selected\":[1]}"));

        assertThat(result.getPassed()).isFalse();
        verify(attemptRepository).save(any(H5PAttempt.class));
        verifyNoInteractions(cadetMissionRepository, streakService);
    }

    @Test
    void submit_invalidAnswerFormat_isRejectedWithoutSaving() throws Exception {
        assertThrows(InvalidRequestException.class,
                () -> service.submit(mission.getId(), om.readTree("{\"selected\":[7]}")));
        verify(attemptRepository, never()).save(any());
    }

    @Test
    void submit_nonH5PMission_isRejected() throws Exception {
        mission.setMissionType(MissionType.QUIZ);
        assertThrows(InvalidRequestException.class,
                () -> service.submit(mission.getId(), om.readTree("{\"selected\":[0]}")));
    }

    private void useMemoryGame() {
        content.setMainLibrary("H5P.MemoryGame");
        content.setMajorVersion(1);
        content.setMinorVersion(3);
        content.setH5pJson("{\"title\":\"Memória\",\"mainLibrary\":\"H5P.MemoryGame\"}");
        content.setContentJson("{\"cards\":[{\"image\":{\"path\":\"images/a.png\"}}]}");
    }

    @Test
    void getPlay_typeWithoutScorerOrEnabledLibrary_isRejected() {
        useMemoryGame();
        when(libraryService.isEnabled("H5P.MemoryGame", 1, 3)).thenReturn(false);
        assertThrows(InvalidRequestException.class, () -> service.getPlay(mission.getId()));
    }

    @Test
    void getPlay_enabledLibraryType_isPlayedByTheOfficialPlayer() {
        useMemoryGame();
        when(libraryService.isEnabled("H5P.MemoryGame", 1, 3)).thenReturn(true);

        H5PPlayResponse play = service.getPlay(mission.getId());

        assertThat(play.getMeta().path("fallback").asBoolean()).isTrue();
        assertThat(play.getMeta().path("nonScored").asBoolean()).isFalse();
        assertThat(play.getMeta().path("contentPath").asText()).isEqualTo("/h5p-files/content/" + content.getStorageKey());
        assertThat(play.getMeta().path("librariesPath").asText()).isEqualTo("/h5p-files/libraries");
        assertThat(play.getMeta().path("h5pJson").path("mainLibrary").asText()).isEqualTo("H5P.MemoryGame");
        assertThat(play.getContent().path("cards")).hasSize(1);
    }

    @Test
    void submit_enabledLibraryType_acceptsAClientXapiResultWithinBounds() throws Exception {
        useMemoryGame();
        when(libraryService.isEnabled("H5P.MemoryGame", 1, 3)).thenReturn(true);

        H5PAttemptResponse result = service.submit(mission.getId(), om.readTree("{\"score\":3,\"maxScore\":3}"));
        assertThat(result.getPassed()).isTrue();
        assertThat(result.getScore()).isEqualTo(3);
        verify(cadetMissionRepository).upsertCompleted(cadet.getId(), mission.getId());

        H5PAttemptResponse partial = service.submit(mission.getId(), om.readTree("{\"score\":1,\"maxScore\":3}"));
        assertThat(partial.getPassed()).isFalse();
        // pontozott típusnál a „megtekintve” (0/0) nem teljesítés
        assertThrows(InvalidRequestException.class, () -> service.submit(mission.getId(), om.readTree("{\"score\":0,\"maxScore\":0}")));
    }

    @Test
    void submit_nonScoredLibraryType_isCompletedByViewing() throws Exception {
        useMemoryGame();
        content.setMainLibrary("H5P.Accordion");
        content.setMajorVersion(1);
        content.setMinorVersion(0);
        when(libraryService.isEnabled("H5P.Accordion", 1, 0)).thenReturn(true);
        assertThat(service.getPlay(mission.getId()).getMeta().path("nonScored").asBoolean()).isTrue();
        assertThat(service.submit(mission.getId(), om.readTree("{\"score\":0,\"maxScore\":0}")).getPassed()).isTrue();
    }

    @Test
    void submit_libraryTypeWithRetryDisabled_allowsOneAttempt() throws Exception {
        useMemoryGame();
        content.setContentJson("{\"behaviour\":{\"enableRetry\":false}}");
        when(libraryService.isEnabled("H5P.MemoryGame", 1, 3)).thenReturn(true);
        when(attemptRepository.existsByCadetIdAndMissionId(cadet.getId(), mission.getId())).thenReturn(true);
        assertThrows(com.legymernok.backend.exception.ResourceConflictException.class,
                () -> service.submit(mission.getId(), om.readTree("{\"score\":3,\"maxScore\":3}")));
    }

    @Test
    void submit_enabledLibraryType_rejectsImpossibleResults() {
        useMemoryGame();
        when(libraryService.isEnabled("H5P.MemoryGame", 1, 3)).thenReturn(true);
        for (String bad : new String[]{"{\"score\":4,\"maxScore\":3}", "{\"score\":-1,\"maxScore\":3}",
                "{\"score\":1,\"maxScore\":100000}", "{\"score\":\"3\",\"maxScore\":3}", "{\"score\":1,\"maxScore\":3,\"success\":\"yes\"}"}) {
            assertThrows(InvalidRequestException.class, () -> service.submit(mission.getId(), om.readTree(bad)), bad);
        }
        verify(attemptRepository, never()).save(any());
    }

    @Test
    void submit_disabledLibraryType_isRejected() {
        useMemoryGame();
        when(libraryService.isEnabled("H5P.MemoryGame", 1, 3)).thenReturn(false);
        assertThrows(InvalidRequestException.class, () -> service.submit(mission.getId(), om.readTree("{\"score\":3,\"maxScore\":3}")));
    }

    @Test
    void openMedia_servesFileWithContentType_andRejectsTraversal() throws Exception {
        storage.sinkFor(content.getStorageKey()).write("images/rocket.png", new ByteArrayInputStream(new byte[]{9}), 10);

        H5PPlayService.MediaFile media = service.openMedia(mission.getId(), "images/rocket.png");
        try (InputStream in = media.stream()) {
            assertThat(in.readAllBytes()).containsExactly(9);
        }
        assertThat(media.contentType()).isEqualTo("image/png");

        assertThrows(InvalidRequestException.class, () -> service.openMedia(mission.getId(), "../secret.png"));
        assertThrows(InvalidRequestException.class, () -> service.openMedia(mission.getId(), "x.html"));
        assertThrows(ResourceNotFoundException.class, () -> service.openMedia(mission.getId(), "missing.png"));
    }

    // ── Villámkvíz (munkamenetes) ──

    private static final String SCS_CONTENT = """
            {"choices":[{"question":"Q1","answers":["A1-jó","A1-rossz","A1-rossz2"]},
                        {"question":"Q2","answers":["A2-jó","A2-rossz"]}],
             "behaviour":{"passPercentage":50}}
            """;

    private com.legymernok.backend.model.h5p.H5PSession scsSession;

    private void useSingleChoiceSet() {
        content.setMainLibrary("H5P.SingleChoiceSet");
        content.setContentJson(SCS_CONTENT);
        lenient().when(sessionRepository.findByCadetIdAndMissionId(cadet.getId(), mission.getId()))
                .thenAnswer(i -> Optional.ofNullable(scsSession));
        lenient().when(sessionRepository.findForUpdate(cadet.getId(), mission.getId()))
                .thenAnswer(i -> Optional.ofNullable(scsSession));
        lenient().when(sessionRepository.save(any())).thenAnswer(i -> {
            scsSession = i.getArgument(0);
            return scsSession;
        });
        lenient().when(sessionRepository.insertIfAbsent(eq(cadet.getId()), eq(mission.getId()), anyString())).thenAnswer(i -> {
            if (scsSession != null) return 0;
            scsSession = com.legymernok.backend.model.h5p.H5PSession.builder().state(i.getArgument(2)).build();
            return 1;
        });
        lenient().doAnswer(i -> {
            scsSession = null;
            return null;
        }).when(sessionRepository).delete(any());
        grant("mission:start");
    }

    private void grant(String... authorities) {
        java.util.Set<com.legymernok.backend.model.auth.Permission> permissions = new HashSet<>();
        for (String name : authorities) {
            com.legymernok.backend.model.auth.Permission p = new com.legymernok.backend.model.auth.Permission();
            p.setName(name);
            permissions.add(p);
        }
        com.legymernok.backend.model.auth.Role role = new com.legymernok.backend.model.auth.Role();
        role.setName("TEST");
        role.setPermissions(permissions);
        cadet.setRoles(java.util.Set.of(role));
    }

    private int correctDisplayIndex(H5PPlayResponse play, int question, String correctText) {
        com.fasterxml.jackson.databind.JsonNode answers = play.getContent().path("choices").get(question).path("answers");
        for (int i = 0; i < answers.size(); i++) if (answers.get(i).asText().equals(correctText)) return i;
        throw new AssertionError();
    }

    @Test
    void singleChoiceSet_playCreatesSessionAndStepsAreLockedAndScoredOnServer() throws Exception {
        useSingleChoiceSet();
        H5PPlayResponse play = service.getPlay(mission.getId());
        assertThat(scsSession).isNotNull();
        assertThat(play.getSession().path("nextQuestion").asInt()).isZero();

        int correct0 = correctDisplayIndex(play, 0, "A1-jó");
        com.fasterxml.jackson.databind.JsonNode step0 = service.step(mission.getId(), om.readTree("{\"question\":0,\"answer\":" + correct0 + "}"));
        assertThat(step0.path("correct").asBoolean()).isTrue();

        // ugyanarra a kérdésre másodszor nem lehet válaszolni
        assertThrows(InvalidRequestException.class,
                () -> service.step(mission.getId(), om.readTree("{\"question\":0,\"answer\":0}")));

        int wrong1 = 1 - correctDisplayIndex(play, 1, "A2-jó");
        com.fasterxml.jackson.databind.JsonNode step1 = service.step(mission.getId(), om.readTree("{\"question\":1,\"answer\":" + wrong1 + "}"));
        assertThat(step1.path("correct").asBoolean()).isFalse();
        assertThat(step1.path("correctAnswer").asInt()).isEqualTo(1 - wrong1);
        assertThat(step1.path("done").asBoolean()).isTrue();

        // a beküldött "answers" nem számít, a zárolt lépések igen
        H5PAttemptResponse result = service.submit(mission.getId(), om.readTree("{\"cheat\":true}"));
        assertThat(result.getScore()).isEqualTo(1);
        assertThat(result.getMaxScore()).isEqualTo(2);
        assertThat(result.getPassed()).isTrue();
        verify(sessionRepository).delete(any());
    }

    @Test
    void singleChoiceSet_submitBeforeAllAnswered_isRejected() throws Exception {
        useSingleChoiceSet();
        service.getPlay(mission.getId());
        assertThrows(InvalidRequestException.class, () -> service.submit(mission.getId(), om.readTree("{}")));
        verify(attemptRepository, never()).save(any());
    }

    @Test
    void singleChoiceSet_stepWithoutSession_isRejected() {
        useSingleChoiceSet();
        assertThrows(InvalidRequestException.class,
                () -> service.step(mission.getId(), om.readTree("{\"question\":0,\"answer\":0}")));
    }

    @Test
    void step_onNonSessionType_isRejected() {
        assertThrows(InvalidRequestException.class,
                () -> service.step(mission.getId(), om.readTree("{\"question\":0,\"answer\":0}")));
    }

    @Test
    void submit_secondAttemptWhenRetryDisabled_isRejected() throws Exception {
        content.setContentJson("{\"question\":\"Q\",\"answers\":[{\"text\":\"a\",\"correct\":true},{\"text\":\"b\",\"correct\":false}],"
                + "\"behaviour\":{\"enableRetry\":false}}");
        when(attemptRepository.existsByCadetIdAndMissionId(cadet.getId(), mission.getId())).thenReturn(true);

        assertThrows(com.legymernok.backend.exception.ResourceConflictException.class,
                () -> service.submit(mission.getId(), om.readTree("{\"selected\":[0]}")));
        verify(attemptRepository, never()).save(any());
    }

    @Test
    void submit_failedWithRetryAllowed_hidesUnselectedSolutions_andStoresNormalizedAnswers() throws Exception {
        H5PAttemptResponse result = service.submit(mission.getId(), om.readTree("{\"selected\":[1],\"junk\":true}"));

        assertThat(result.getFeedback().path("showSolutions").asBoolean()).isFalse();
        verify(attemptRepository).save(argThat((H5PAttempt a) -> a.getAnswers().equals("{\"selected\":[1]}")));
    }

    @Test
    void singleChoiceSet_withoutMissionStart_isPreviewWithoutSession() {
        useSingleChoiceSet();
        cadet.setRoles(new HashSet<>());
        H5PPlayResponse play = service.getPlay(mission.getId());
        assertThat(play.getSession().path("preview").asBoolean()).isTrue();
        assertThat(play.getContent().path("choices")).hasSize(2);
        verify(sessionRepository, never()).insertIfAbsent(any(), any(), anyString());
    }

    @Test
    void singleChoiceSet_retryDisabledAndAlreadySubmitted_isLocked_andStepsRejected() throws Exception {
        useSingleChoiceSet();
        content.setContentJson(SCS_CONTENT.replace("\"passPercentage\":50", "\"passPercentage\":50,\"enableRetry\":false"));
        when(attemptRepository.existsByCadetIdAndMissionId(cadet.getId(), mission.getId())).thenReturn(true);

        H5PPlayResponse play = service.getPlay(mission.getId());
        assertThat(play.getSession().path("locked").asBoolean()).isTrue();
        verify(sessionRepository, never()).insertIfAbsent(any(), any(), anyString());
        assertThrows(com.legymernok.backend.exception.ResourceConflictException.class,
                () -> service.step(mission.getId(), om.readTree("{\"question\":0,\"answer\":0}")));
    }

    @Test
    void singleChoiceSet_sessionFromOlderContent_isRecreatedOnPlay_andRejectedOnStep() throws Exception {
        useSingleChoiceSet();
        service.getPlay(mission.getId());
        String oldState = scsSession.getState();

        // a tartalom közben megváltozott (pl. versenyhelyzet a szerkesztői mentéssel)
        content.setContentJson(SCS_CONTENT.replace("Q2", "Q2-új"));
        assertThrows(InvalidRequestException.class,
                () -> service.step(mission.getId(), om.readTree("{\"question\":0,\"answer\":0}")));

        service.getPlay(mission.getId());
        assertThat(scsSession.getState()).isNotEqualTo(oldState);
    }

    @Test
    void fingerprint_ignoresKeyOrderAndWhitespace() {
        assertThat(service.fingerprint("{\"a\":1,\"b\":[{\"y\":2,\"x\":3}]}"))
                .isEqualTo(service.fingerprint("{ \"b\": [ {\"x\":3, \"y\":2} ], \"a\": 1 }"));
    }

    private static final String STORY_CONTENT = """
            {"branchingScenario":{"endScreens":[{"endScreenTitle":"titok-vége","endScreenScore":1,"contentId":-1}],"content":[
              {"type":{"library":"H5P.AdvancedText 1.1","params":{"text":"nulla"}},"nextContentId":1},
              {"type":{"library":"H5P.AdvancedText 1.1","params":{"text":"titok-egy"}},"nextContentId":-1}],
             "scoringOptionGroup":{"scoringOption":"static-end-score"}}}""";

    private void useBranchingScenario() {
        useSingleChoiceSet();
        content.setMainLibrary("H5P.BranchingScenario");
        content.setContentJson(STORY_CONTENT);
    }

    @Test
    void branchingScenario_resumesMidStoryAndCompletesMissionAtTheEnd() throws Exception {
        useBranchingScenario();
        assertThat(om.writeValueAsString(service.getPlay(mission.getId()))).doesNotContain("titok");
        assertThrows(InvalidRequestException.class, () -> service.submit(mission.getId(), om.createObjectNode()));

        service.step(mission.getId(), om.readTree("{\"action\":\"proceed\",\"node\":0}"));
        H5PPlayResponse resumed = service.getPlay(mission.getId());
        assertThat(resumed.getContent().path("scene").path("text").asText()).isEqualTo("titok-egy");
        assertThat(resumed.getSession().path("started").asBoolean()).isTrue();

        service.step(mission.getId(), om.readTree("{\"action\":\"proceed\",\"node\":1}"));
        H5PAttemptResponse result = service.submit(mission.getId(), om.createObjectNode());
        assertThat(result.getPassed()).isTrue();
        assertThat(result.getFeedback()).isNull();
        assertThat(scsSession).isNull();
        verify(cadetMissionRepository).upsertCompleted(cadet.getId(), mission.getId());
        assertThrows(InvalidRequestException.class,
                () -> service.step(mission.getId(), om.readTree("{\"action\":\"lastDecision\"}")));
    }

    @Test
    void branchingScenario_previewShowsFirstSceneWithoutSession() throws Exception {
        useBranchingScenario();
        cadet.setRoles(new HashSet<>());

        H5PPlayResponse play = service.getPlay(mission.getId());

        assertThat(play.getSession().path("preview").asBoolean()).isTrue();
        assertThat(play.getContent().path("scene").path("text").asText()).isEqualTo("nulla");
        assertThat(scsSession).isNull();
    }
}
