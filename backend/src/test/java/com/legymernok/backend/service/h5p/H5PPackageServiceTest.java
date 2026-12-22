package com.legymernok.backend.service.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static com.legymernok.backend.service.h5p.H5PTestPackages.memorySink;
import static com.legymernok.backend.service.h5p.H5PTestPackages.validMultiChoiceEntries;
import static com.legymernok.backend.service.h5p.H5PTestPackages.zip;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class H5PPackageServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final H5PPackageService service = new H5PPackageService(objectMapper);

    private final Map<String, byte[]> written = new java.util.LinkedHashMap<>();

    private H5PPackageService.ParsedPackage parse(Map<String, byte[]> entries) {
        written.clear();
        return service.parse(new ByteArrayInputStream(zip(entries)), memorySink(written));
    }

    @Test
    void parse_validPackage_returnsContentAndMediaButNotLibraries() throws Exception {
        H5PPackageService.ParsedPackage parsed = parse(validMultiChoiceEntries());

        assertThat(parsed.title()).isEqualTo("Rakéta kvíz");
        assertThat(parsed.mainLibrary()).isEqualTo("H5P.MultiChoice");
        assertThat(parsed.majorVersion()).isEqualTo(1);
        assertThat(parsed.minorVersion()).isEqualTo(16);
        assertThat(objectMapper.readTree(parsed.contentJson()).path("answers")).hasSize(2);
        assertThat(parsed.mediaFiles()).containsExactly("images/rocket.png");
        assertThat(written).containsOnlyKeys("images/rocket.png");
    }

    @Test
    void parse_missingH5pJson_isRejected() {
        Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.remove("h5p.json");
        assertThrows(InvalidRequestException.class, () -> parse(entries));
    }

    @Test
    void parse_missingContentJson_isRejected() {
        Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.remove("content/content.json");
        assertThrows(InvalidRequestException.class, () -> parse(entries));
    }

    @Test
    void parse_nonNativeMainLibrary_isParsed_theCallerDecidesIfItIsSupported() {
        // a támogatottságot (natív vagy telepített library) a H5PContentService.requireSupported dönti el
        Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.put("h5p.json", """
                {"title":"Memória","mainLibrary":"H5P.MemoryGame",
                 "preloadedDependencies":[{"machineName":"H5P.MemoryGame","majorVersion":1,"minorVersion":3}]}
                """.getBytes(StandardCharsets.UTF_8));
        H5PPackageService.ParsedPackage parsed = parse(entries);
        assertThat(parsed.mainLibrary()).isEqualTo("H5P.MemoryGame");
        assertThat(parsed.majorVersion()).isEqualTo(1);
        assertThat(parsed.minorVersion()).isEqualTo(3);
    }

    @Test
    void parse_versionsAsStrings_likeH5pOrgExports() {
        Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.put("h5p.json", H5PTestPackages.MC_H5P_JSON.replace("\"majorVersion\":1,\"minorVersion\":16",
                "\"majorVersion\":\"1\",\"minorVersion\":\"16\"").getBytes(StandardCharsets.UTF_8));
        H5PPackageService.ParsedPackage parsed = parse(entries);
        assertThat(parsed.majorVersion()).isEqualTo(1);
        assertThat(parsed.minorVersion()).isEqualTo(16);

        entries.put("h5p.json", H5PTestPackages.MC_H5P_JSON.replace("\"majorVersion\":1", "\"majorVersion\":\"x\"")
                .getBytes(StandardCharsets.UTF_8));
        assertThrows(InvalidRequestException.class, () -> parse(entries));
    }

    @Test
    void parse_zipSlipEntry_isRejected() {
        Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.put("content/../../evil.png", new byte[]{1});
        assertThrows(InvalidRequestException.class, () -> parse(entries));
    }

    @Test
    void parse_disallowedExtensions_areRejected() {
        for (String name : new String[]{"content/x.html", "content/x.svg", "content/x.js", "content/noext"}) {
            Map<String, byte[]> entries = validMultiChoiceEntries();
            entries.put(name, new byte[]{1});
            assertThrows(InvalidRequestException.class, () -> parse(entries), name);
        }
    }

    @Test
    void parse_tooLargeContentJson_isRejected() {
        Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.put("content/content.json", new byte[(int) H5PPackageService.MAX_CONTENT_JSON + 1]);
        assertThrows(InvalidRequestException.class, () -> parse(entries));
    }

    @Test
    void parse_notAZip_isRejected() {
        assertThrows(InvalidRequestException.class,
                () -> service.parse(new ByteArrayInputStream("not a zip".getBytes(StandardCharsets.UTF_8)), memorySink(written)));
    }

    @Test
    void validateMediaPath_rejectsTraversalAndAbsolutePaths() {
        for (String path : new String[]{"../a.png", "a/../../b.png", "/etc/a.png", "a//b.png", "a\\b.png", "./a.png"}) {
            assertThrows(InvalidRequestException.class, () -> H5PPackageService.validateMediaPath(path), path);
        }
        assertThat(H5PPackageService.validateMediaPath("images/rocket-1 (2).png")).isEqualTo("images/rocket-1 (2).png");
    }

    @Test
    void write_thenParse_roundTripsContentAndMedia() throws Exception {
        H5PPackageService.ParsedPackage original = parse(validMultiChoiceEntries());
        Map<String, byte[]> media = Map.copyOf(written);

        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        service.write(out, original.h5pJson(), original.contentJson(), original.mediaFiles(),
                path -> new ByteArrayInputStream(media.get(path)));
        written.clear();
        H5PPackageService.ParsedPackage reparsed = service.parse(new ByteArrayInputStream(out.toByteArray()), memorySink(written));

        assertThat(reparsed.contentJson()).isEqualTo(original.contentJson());
        assertThat(reparsed.h5pJson()).isEqualTo(original.h5pJson());
        assertThat(written.get("images/rocket.png")).containsExactly(1, 2, 3);
    }

    @Test
    void parse_tooManyEntries_isRejected() {
        Map<String, byte[]> entries = validMultiChoiceEntries();
        for (int i = 0; i <= H5PPackageService.MAX_ENTRIES; i++) {
            entries.put("SomeLib-1.0/f" + i + ".js", new byte[0]);
        }
        assertThrows(InvalidRequestException.class, () -> parse(entries));
    }

    @Test
    void parse_libraryBytesCountTowardTotalLimit() {
        Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.put("SomeLib-1.0/big.js", new byte[(int) H5PPackageService.MAX_TOTAL_UNCOMPRESSED + 1]);
        assertThrows(InvalidRequestException.class, () -> parse(entries));
    }

    @Test
    void parse_oversizedMediaEntry_isRejected() {
        Map<String, byte[]> entries = validMultiChoiceEntries();
        entries.put("content/big.mp4", new byte[(int) H5PPackageService.MAX_TOTAL_UNCOMPRESSED + 1]);
        assertThrows(InvalidRequestException.class, () -> parse(entries));
    }

    @Test
    void buildH5pJson_hugeVersionNumberInContent_isIgnoredInsteadOfCrashing() throws Exception {
        String content = "{\"a\":{\"library\":\"H5P.MultiChoice 99999999999.0\"}}";
        JsonNode h5p = objectMapper.readTree(service.buildH5pJson(null, "t", "H5P.MultiChoice", 1, 16, content));
        assertThat(h5p.path("preloadedDependencies")).hasSize(1);
    }

    @Test
    void buildH5pJson_keepsExistingFieldsAndCollectsSubContentLibraries() throws Exception {
        String content = """
                {"questions":[{"library":"H5P.MultiChoice 1.16","params":{}},
                              {"library":"H5P.TrueFalse 1.8","params":{}},
                              {"library":"H5P.MultiChoice 1.16","params":{}}]}
                """;
        String existing = "{\"title\":\"régi\",\"authors\":[{\"name\":\"Norbi\"}],\"license\":\"CC BY\"}";

        JsonNode h5p = objectMapper.readTree(service.buildH5pJson(existing, "Új cím", "H5P.QuestionSet", 1, 21, content));

        assertThat(h5p.path("title").asText()).isEqualTo("Új cím");
        assertThat(h5p.path("license").asText()).isEqualTo("CC BY");
        assertThat(h5p.path("authors")).hasSize(1);
        assertThat(h5p.path("mainLibrary").asText()).isEqualTo("H5P.QuestionSet");
        assertThat(h5p.path("preloadedDependencies")).hasSize(3);
        assertThat(h5p.path("preloadedDependencies").get(0).path("machineName").asText()).isEqualTo("H5P.QuestionSet");
    }
}
