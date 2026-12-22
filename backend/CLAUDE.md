# Backend — Claude Code Útmutató

## Tech stack

- **Java 17**, Spring Boot 3.4.1
- **Spring Security** JWT (jjwt-api 0.11.5) + RBAC
- **Spring Data JPA** + PostgreSQL 16
- **WebSocket** (STOMP) — real-time log streaming
- **Lombok** — builder, getter/setter generálás
- **JUnit 5 + Mockito** — unit tesztek
- **SpringDoc OpenAPI** 2.8.9 — Swagger UI
- Build: Maven

---

## Csomagstruktúra

```
com.legymernok.backend/
├── config/
│   ├── AppConfig.java              # RestClient, ObjectMapper bean-ek
│   ├── DataInitializer.java        # Permission + Role seed (startup)
│   ├── SecurityConfig.java         # CORS, JWT filter, nyilvános útvonalak
│   ├── WebSocketConfig.java        # STOMP WebSocket konfig
│   └── WebSocketLogAppender.java   # Logback → WebSocket bridge
├── dto/
│   ├── cadet/                      # CreateCadetRequest, CadetResponse
│   ├── mission/                    # CreateMissionInitialRequest, MissionResponse,
│   │                               #   MissionForgeContentRequest, CreateForgeMissionRequest
│   ├── quiz/                       # QuizDefinition (config + questions + options)
│   ├── Roles/                      # CreateRoleRequest, RoleResponse
│   ├── starsystem/                 # CreateStarSystemRequest, StarSystemResponse,
│   │                               #   StarSystemWithMissionResponse
│   ├── user/                       # LoginRequest, LoginResponse, RegisterRequest/Response
│   └── Permission/                 # PermissionResponse
├── exception/
│   ├── GlobalExceptionHandler.java # @RestControllerAdvice, minden kivétel kezelés
│   ├── ResourceNotFoundException   # 404
│   ├── ResourceConflictException   # 409, .setData() extra payload-hoz
│   ├── InvalidRequestException     # 400, üzleti szabály miatt elutasított kérés
│   ├── UnauthorizedAccessException # 403
│   └── ExternalServiceException    # Gitea / külső API hiba
├── integration/
│   └── GiteaService.java           # Teljes Gitea REST API kliens
├── model/
│   ├── auth/
│   │   ├── Permission.java         # id, name (pl. "mission:read"), description
│   │   └── Role.java               # id, name (pl. "ROLE_ADMIN"), Set<Permission>
│   ├── audience/
│   │   └── Audience.java           # ENGINEER | ACADEMY — termékélmény, NEM jogosultság
│   ├── cadet/
│   │   ├── Cadet.java              # id, username, email, passwordHash, fullName,
│   │   │                           #   avatarUrl, giteaUserId, Set<Role>, themePreference,
│   │   │                           #   streak mezők, audience, birthYear, guardianConsentStatus
│   │   ├── GuardianConsentStatus   # NOT_REQUIRED | PENDING | GRANTED | REVOKED
│   │   ├── GuardianConsentPolicy   # 16 éves korhatár, Europe/Budapest, óvatos döntés
│   │   └── CadetRole.java          # Junction segéd entitás
│   ├── mission/
│   │   ├── Mission.java            # Ld. mezők lent
│   │   ├── MissionResult.java      # Kvíz eredmény: score, maxScore, percentage,
│   │   │                           #   detailedAnswers(JSON), submissionHash, isLate
│   │   ├── QuizSession.java        # quizSnapshot(JSON), currentAnswers(JSON),
│   │   │                           #   startTime, endTimeLimit, completed
│   │   ├── MissionType.java        # CODING, CIRCUIT_SIMULATION, QUIZ, CONTENT, FILL_IN_BLANK, H5P
│   │   ├── MissionStatus.java      # LOCKED, NOT_STARTED, IN_PROGRESS, COMPLETED
│   │   ├── VerificationStatus.java # DRAFT, PENDING, SUCCESS, FAILED,
│   │   │                           #   APPROVED, REJECTED, REVIEW_NEEDED
│   │   └── Difficulty.java         # EASY, MEDIUM, HARD, EXPERT
│   ├── starsystem/
│   │   └── StarSystem.java         # id, name, description, iconUrl, owner(Cadet)
│   └── ConnectTable/
│       └── CadetMission.java       # cadetId, missionId, status, repositoryUrl,
│                                   #   startedAt, completedAt
├── repository/
│   ├── auth/                       # PermissionRepository, RoleRepository
│   ├── cadet/                      # CadetRepository
│   ├── mission/                    # MissionRepository, MissionResultRepository
│   ├── quiz/                       # QuizSessionRepository
│   ├── starsystem/                 # StarSystemRepository
│   └── ConnectTables/              # CadetMissionRepository
├── security/
│   ├── JwtAuthenticationFilter.java # Bearer token kinyerés, SecurityContext set
│   ├── AcademyFeatureGateFilter.java # /api/academy/** 404 kikapcsolt navigator_academy flagnél,
│   │                                 #   a security lánc ELŐTT (AcademyFeatureGateConfig regisztrálja)
│   └── PathFeatureGateFilter.java    # paraméterezett változat: /api/h5p/** 404 kikapcsolt h5p_missions
│                                     #   flagnél (H5PFeatureGateConfig regisztrálja)
├── service/
│   ├── admin/                      # LogService, WebSocketLogService
│   ├── cadet/CadetService.java     # CRUD + Gitea user provision
│   ├── mission/
│   │   ├── MissionService.java     # Forge logika, fájlkezelés, hozzáférés-ellenőrzés
│   │   └── MissionLogService.java  # Audit logging
│   ├── quiz/QuizService.java       # Start, sync, submit, pontozás
│   ├── role/RoleService.java       # RBAC management
│   ├── starsystem/StarSystemService.java
│   └── user/AuthService.java       # Register, login, JWT generálás
└── web/
    ├── AdminLogController.java     # GET /api/admin-logs
    ├── mission/
    │   ├── MissionController.java          # Mission CRUD + Forge endpointok
    │   └── MissionVerificationController.java # Gitea callback
    ├── quiz/QuizController.java    # Quiz start/sync/submit/results
    ├── Role/RoleController.java
    ├── starsystem/StarSystemController.java
    ├── cadet/CadetController.java
    └── user/AuthController.java
```

---

## REST API endpointok

### Auth — `/api/auth`
| Metódus | Path | Permission | Leírás |
|---|---|---|---|
| POST | `/api/auth/register` | Nyilvános | Regisztráció (`@Valid`; opcionális `audience` + `birthYear`) |
| POST | `/api/auth/login` | Nyilvános | Bejelentkezés → JWT |
| GET | `/api/auth/me` | Auth | Saját profil (`audience`, `birthYear`, `guardianConsentStatus` is) |

**Regisztráció — Navigátor Akadémia (ld. `plans/navigator_academy_implementation.md`):**
- `audience`: `ENGINEER` (default, ha hiányzik) vagy `ACADEMY`
- `ACADEMY`-hez kötelező a `birthYear`; jövőbeli év → 400 (`@AssertTrue` a DTO-n)
- `ACADEMY` csak bekapcsolt `navigator_academy` flaggel → különben 400 (`InvalidRequestException`),
  még a Gitea-user létrehozása előtt
- `GuardianConsentPolicy`: 16 év alatt (óvatos, `Europe/Budapest` zóna) `guardianConsentStatus = PENDING`
  — következménye még nincs, a hozzájárulási folyamat külön lépés

### Missions — `/api/missions`
| Metódus | Path | Permission | Leírás |
|---|---|---|---|
| GET | `/api/missions` | `mission:read` | Összes mission (szűrhető: `?starSystemId=`) |
| GET | `/api/missions/{id}` | `mission:read` | Egy mission |
| GET | `/api/missions/my-missions` | `mission:read` | Saját (owned) missionök |
| GET | `/api/missions/next-order` | `mission:read` | Következő sorrend szám (`?starSystemId=`) |
| POST | `/api/missions/forge/initialize` | `mission:create` | Forge mission létrehozás |
| GET | `/api/missions/{id}/forge/files` | `mission:read` | Mission fájlok betöltése Gitea-ból |
| POST | `/api/missions/{id}/forge/save` | `mission:edit` | Mission fájlok mentése Gitea-ba |
| PUT | `/api/missions/{id}` | `mission:edit` | Mission frissítés |
| DELETE | `/api/missions/{id}` | `mission:delete` | Mission törlés |
| POST | `/api/missions/{id}/start` | `mission:start` | Mission indítás (CadetMission létrehozás) |

### Quiz — `/api/quiz`
| Metódus | Path | Permission | Leírás |
|---|---|---|---|
| POST | `/api/quiz/{missionId}/start` | `mission:start` | Kvíz indítás/folytatás → QuizDefinition (válaszok nélkül) |
| PUT | `/api/quiz/{missionId}/sync` | `mission:start` | Válaszok autosave |
| POST | `/api/quiz/{missionId}/submit` | `mission:start` | Beküldés → MissionResult |
| GET | `/api/quiz/{missionId}/results` | `quiz:view_results` | Korábbi eredmények |

### Star Systems — `/api/star-systems`
| Metódus | Path | Permission | Leírás |
|---|---|---|---|
| GET | `/api/star-systems` | `starsystem:read` | Összes |
| GET | `/api/star-systems/my-systems` | `starsystem:read` | Saját rendszerek |
| GET | `/api/star-systems/{id}` | `starsystem:read` | Missionökkel együtt |
| POST | `/api/star-systems` | `starsystem:create` | Létrehozás |
| PUT | `/api/star-systems/{id}` | `starsystem:edit` | Frissítés |
| DELETE | `/api/star-systems/{id}` | `starsystem:delete` | Törlés |

### Egyéb
| Metódus | Path | Permission | Leírás |
|---|---|---|---|
| POST | `/api/mission-verification/{id}/callback` | Nyilvános | Gitea Actions webhook |
| GET | `/api/admin-logs` | `logs:read` | Rendszerlogok |
| — | `/api/academy/**` | — | Navigátor Akadémia (még nincs végpont); `navigator_academy` flag KI → 404 |
| POST | `/api/h5p/missions/{id}/import` | `h5p:import` (+ owner vagy `h5p:edit_any`) | `.h5p` feltöltés (multipart `file`, max 50 MB) |
| GET | `/api/h5p/missions/{id}/export` | `h5p:export` (+ owner vagy `h5p:edit_any`) | `.h5p` letöltés (library-k nélkül) |
| GET/PUT | `/api/h5p/missions/{id}/content` | `h5p:edit` (saját) / `h5p:edit_any` | Szerkesztői tartalom (helyes válaszokkal!) |
| GET | `/api/sectors`, `/api/sectors/{id}`, `/api/sectors/{id}/star-systems` | `sector:read` | **Audience-szűrt**: idegen audience → 404. Mindent lát: `sector:write`, `starsystem:create`, `starsystem:edit` |
| GET | `/api/users` | `user:read` | Felhasználók listája |
| PUT | `/api/users/{id}` | `user:edit` | Felhasználó szerkesztés |
| DELETE | `/api/users/{id}` | `user:delete` | Törlés |
| GET/POST/PUT/DELETE | `/api/roles/**` | `role:read/write` | RBAC kezelés |
| GET | `/api/permissions` | `role:read` | Permissionök listája |

---

## Mission entitás mezők

```java
UUID id
StarSystem starSystem           // ManyToOne
String name
String descriptionMarkdown
String templateRepositoryUrl    // Gitea repo clone URL
MissionType missionType         // CODING | CIRCUIT_SIMULATION | QUIZ
Difficulty difficulty           // EASY | MEDIUM | HARD | EXPERT
Integer orderInSystem           // Pozíció a star systemben (UNIQUE per system)
Cadet owner                     // ManyToOne, a készítő
VerificationStatus verificationStatus  // DRAFT → PENDING → SUCCESS/FAILED
Instant createdAt, updatedAt
```

---

## Mission Forge logika (MissionService)

**Hozzáférés-ellenőrzés minta** (minden Forge metódusban):
1. Betölti az aktuális cadetet az auth contextből
2. Ellenőrzi: `cadet == mission.owner` VAGY `cadet.hasAuthority("mission:edit_any")`
3. Ha sem: `UnauthorizedAccessException`

**`initializeForgeMission`**: StarSystem ownership-et ellenőriz → Mission létrehoz (DRAFT) → Gitea repo → templateRepositoryUrl beállítás

**`saveForgeMissionContent`**: Fájlokat Gitea-ra tölti → VerificationStatus = PENDING

**`getMissionFiles`**: Gitea-ból visszaolvassa → Quiz mission esetén nem-ownernek `isCorrect` mezőket kivágja

**Sorrend-shifting**: Ha az `orderInSystem`-re már van mission, az ütközőket +1-gyel tolja el.

---

## Quiz logika (QuizService)

**Pontozás**: `pointsPerCorrect = question.points / correctAnswers.count`
- Helyes válasz: +pointsPerCorrect
- Helytelen válasz: -pointsPerCorrect (de minimum 0 per kérdés)

**Duplikáció-megelőzés**: `submissionHash = SHA-256(sorba rendezett válaszok)` → `409 ResourceConflictException` ha már létezik, payload = az eredeti MissionResult

**Késői beküldés**: `isLate = Instant.now().isAfter(session.endTimeLimit)`

**quiz.json struktúra** (Gitea repo gyökérben):
```json
{
  "config": { "timeLimitSeconds": 900, "allowNavigation": true, "showSolutions": false },
  "questions": [
    {
      "id": "q1", "text": "...", "points": 10,
      "options": [
        { "id": "o1", "text": "...", "isCorrect": false },
        { "id": "o2", "text": "...", "isCorrect": true }
      ]
    }
  ]
}
```

---

## GiteaService — metódusok

```java
// Felhasználó
createGiteaUser(username, email, password) → Long (giteaUserId)
deleteGiteaUser(username)

// Repository
createEmptyRepository(repoName, isPrivate) → String (cloneUrl)
deleteAdminRepository(repoName)            // admin saját repója
deleteRepository(owner, repoName)
copyRepositoryContents(srcOwner, srcRepo, targetRepoName)
createMissionRepository(missionId, templateLanguage, cadet, missionType) → String

// Fájlok
uploadFile(owner, repo, filePath, content) → String
uploadFiles(owner, repo, Map<filename,content>, commitMessage, cadet)
getFileContent(owner, repo, filePath) → String
getRepoContents(owner, repo, path) → List<GiteaContent>

// Együttműködők
addCollaborator(repoOwner, repoName, username, permission)

// Getter
getAdminUsername() → String
```

---

## Teszt struktúra

```
backend/src/test/java/com/legymernok/backend/
├── config/MockDatabaseTest.java               # @MockDatabase annotation (no-DB unit tests)
├── service/
│   ├── cadet/CadetServiceTest.java            # Cadet CRUD + Gitea provision
│   ├── mission/MissionServiceTest.java        # Forge init/save/get/delete, quiz filtering
│   ├── quiz/ (nincs külön, QuizService coverage a MissionServiceTest-ben)
│   ├── role/RoleServiceTest.java              # RBAC CRUD
│   ├── starsystem/StarSystemServiceTest.java  # StarSystem CRUD + ownership
│   └── users/AuthServiceTest.java             # Login, register, JWT
└── web/
    ├── AdminLogControllerSecurityTest.java
    ├── cadet/CadetControllerSecurityTest.java
    ├── mission/MissionControllerSecurityTest.java   # Forge endpointok biztonsága
    ├── role/RoleControllerSecurityTest.java
    ├── starsystem/StarSystemControllerSecurityTest.java
    └── user/AuthControllerSecurityTest.java
```

### Teszt futtatás (user végzi)
```bash
mvn test                               # Összes
mvn test -Dtest=MissionServiceTest     # Egy osztály
```

---

## H5P-missziók (plans/h5p_fejlesztesi_terv.md)

- Az egész `/api/h5p/**` a `h5p_missions` feature flag mögött (KI → 404). H5P-misszió csak bekapcsolt flaggel és
  `h5p:create` joggal hozható létre — a `MissionService` a sima `/api/missions` végpontokon is ellenőrzi a `h5p:*`
  jogokat (`H5PPermissions`), és tiltja a típusváltást H5P-be/H5P-ből.
- Tartalom: `h5p_contents` (a hivatalos `content.json` + `h5p.json` jsonb-ben), média a `h5p_data` volume-on
  (`h5p.storage.path`, `<root>/content/<storage_key>/`). Import csak a `H5PNativeTypeRegistry` típusait fogadja el;
  a csomag library-mappáit (futtatható JS) nem csomagoljuk ki. A médiát streamelve írjuk/olvassuk (nem memóriában).
- **Fájl ↔ DB konzisztencia:** minden import új `storage_key`-be ír; a régi mappa csak sikeres commit után, az új
  rollbackkor törlődik (`TransactionSynchronization`). Misszió-törléskor is csak commit után törlünk fájlt — ha
  új H5P-fájlműveletet írsz, ezt a mintát kövesd.
- **A tartalomban lévő hivatkozások nincsenek validálva** (al-tartalom `library` mezők, média `path`-ok): a
  lejátszó/szerkesztő ne bízzon bennük (whitelist a regiszter ellen, relatív útvonal a tartalom mappáján belül).
- **Hivatalos lejátszó (nem natív típusok, PR 6):** a `h5p_libraries` (V15) a telepített library-k; a kódjuk a
  `<h5p.storage.path>/libraries/<Név-fő.mellék>/` alatt (`H5PLibraryService.install`, csak `h5p:manage_libraries`). Új
  fő library alapból KIKAPCSOLT. Import nem natív típusra: telepített + engedélyezett fő library és minden (tranzitív)
  függősége kell. Lejátszás: `meta.fallback` + teljes tartalom → a frontend sandboxolt iframe-je
  (`public/h5p-player/`, `allow-same-origin` NÉLKÜL — ezt sose kapcsold be, különben a library-kód eléri a JWT-t). A
  pont a kliens xAPI-jából jön (CLIENT_XAPI, csak korlát-ellenőrzés); 0/0 csak a `NON_SCORED_LIBRARIES` típusoknál.
- **`/h5p-files/` (nginx, csak olvasható mount):** a library-k ÉS minden H5P-tartalom médiája auth nélkül elérhető
  annak, aki ismeri a `storageKey` UUID-t (capability URL) — a hivatalos lejátszó `<img>`-je nem küldhet tokent.
  Titkos médiát ezért ne tegyünk H5P-tartalomba.
- `h5p:*` jogok: create, edit, edit_any, delete, delete_any, import, export, view_results, manage_libraries —
  kezdetben csak ROLE_ADMIN. Moderátor: külön, egyedi szerepkörként (a `DataInitializer` minden induláskor
  felülírja a beépített szerepkörök jogait).

## Konvenciók

- **Kivételek**: mindig a `exception/` csomag egyedi osztályait használd
- **Új permission hozzáadása**: `DataInitializer.java`-ban seed + Role-hoz rendelés + `@PreAuthorize` a controllerben
- **Új entitás**: model → repository → service → controller → DTO sorrend
- **Lombok**: `@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor` — mindig
- **Response wrap**: `ResponseEntity<T>` minden controllerből
- **Tranzakció**: `@Transactional` a service rétegen, ahol szükséges
- **Feature flag**: `FeatureFlagService.isEnabled(key)` — hiányzó flag esetén `false` (fail-closed)
- **Service-teszt + SecurityContext**: `SecurityContextHolder.setContext(new SecurityContextImpl(auth))`,
  NE `getContext().setAuthentication(...)` — más tesztosztályok mockolt contextet hagynak a szálon
- **Verziókezelés**: kis, gyakori commitok (egy logikai változás = egy commit) + branch/PR minden változtatáshoz (`gh pr create`), a projekt gyökér `CLAUDE.md`-ben leírt irányelv szerint — ne push-olj közvetlenül `main`-re

## Biztonsági minták — kötelező, konkrét hibaosztályok alapján

A `plans/security_audit_2026-07-30.md` teljes átvilágítás talált olyan endpointokat, ahol ezek
hiányoztak — új kód írásakor mindig kövesd ezeket:

- **Owner-ellenőrzés minden mutáló service-metódusban, ne csak `@PreAuthorize`.** A helyes
  minta a `MissionService.requireMissionEditAccess()`-ben van: `cadet == entity.owner` VAGY
  `cadet.hasAuthority("<domain>:edit_any")`. Ha egy új entitáshoz (pl. `MissionGroup`,
  `FillInBlank`) service-metódust írsz, EZT a mintát másold, ne csak a permission-annotációt.
- **`GiteaService`-ben minden fájlműveleti metódus (olvasó ÉS író) hívja `validateFilePath()`-et**
  amint bármelyik hívási útvonala user-supplied path-ot fogadhat — ne csak az író metódusok.
- **`@Valid` a controlleren + validációs annotációk a DTO-n minden POST/PUT-nál.** Ha egy DTO-n
  már van `@NotNull`/`@NotBlank`, de a controller metódus paraméterén nincs `@Valid`, az halott
  kód — mindig ellenőrizd mindkettőt együtt.
- **`GlobalExceptionHandler`-ben új `catch`-ághoz sose add vissza `ex.getMessage()`-et** nyersen
  a kliensnek generikus/rendszerszintű kivételnél — csak üzleti kivételeknél (pl.
  `ResourceNotFoundException`) szabad a specifikus üzenetet visszaadni.
- **STOMP/WebSocket topicokhoz mindig auth + ownership-check kell a feliratkozásnál**, ha az
  adott topic nem kifejezetten publikus tartalom. `permitAll()` + `setAllowedOriginPatterns("*")`
  csak tudatos, indokolt döntéssel használható.
- **Lombok `@Data` entitást (`Cadet` stb.) sose logolj ki teljes objektumként**
  (`log.info("...", cadet)`) — a `passwordHash` mező bekerül a generált `toString()`-be. Csak a
  szükséges mezőt logold.
