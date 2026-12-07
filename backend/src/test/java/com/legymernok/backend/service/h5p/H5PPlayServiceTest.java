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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class H5PPlayServiceTest {

    @Mock private H5PContentRepository contentRepository;
    @Mock private H5PAttemptRepository attemptRepository;
    @Mock private MissionRepository missionRepository;
    @Mock private CadetRepository cadetRepository;
    @Mock private CadetMissionRepository cadetMissionRepository;
    @Mock private StreakService streakService;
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
        H5PScorerRegistry registry = new H5PScorerRegistry(List.of(new MultiChoiceScorer(om), new TrueFalseScorer(om)));
        service = new H5PPlayService(contentRepository, attemptRepository, missionRepository, cadetRepository,
                cadetMissionRepository, registry, storage, streakService, om);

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

    @Test
    void getPlay_typeWithoutScorer_isRejected() {
        content.setMainLibrary("H5P.Blanks");
        assertThrows(InvalidRequestException.class, () -> service.getPlay(mission.getId()));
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
}
