# 개발 환경 설정

기술 스택, 프로젝트 초기 설정, 환경 변수, 실행 방법, CI, 온보딩을 정합니다.
표기(**[확정]**, **[제안]**, **[미결정 10-n]**)는 [API_SPEC.md](API_SPEC.md#표기와-관련-문서)와 같고, 이 문서에서만 하나를 더 씁니다.

| 표기 | 뜻 |
| --- | --- |
| **[초기 설정안]** | 팀 회의에서 정하지 않았지만 프로젝트를 초기화하려면 필요한 값. 초기화 PR(Issue #10)에 적용했지만 팀 확인 전이다. 바꾸려면 팀 협의를 거친다 ([AGENTS.md §7](../AGENTS.md#7-중요-정책-변경은-팀-협의)) |

처음이라면 [§8 온보딩](#8-온보딩)부터 읽으세요.

## 1. 기술 스택

팀 기술 스택 자료 기준입니다. 라이브러리 추가·버전 변경은 팀 협의 대상입니다 ([AGENTS.md §7](../AGENTS.md#7-중요-정책-변경은-팀-협의)).

| 구분 | 기술 | 비고 |
| --- | --- | --- |
| Language | Java 21 | |
| Framework | Spring Boot 4.1.2 | §3 |
| 빌드 | Gradle 9.9.3 (Kotlin DSL, Wrapper 포함) | §3 |
| ORM | Spring Data JPA | |
| Database | MySQL 8.4 | 로컬은 Docker Compose (§6) |
| 인증 및 인가 | Spring Security | OAuth 2.0 소셜 로그인 + JWT (**[확정] DEC-001**) |
| API | REST API | [API_SPEC.md](API_SPEC.md) |
| DB 마이그레이션 | Flyway | |
| 테스트 | JUnit, Mockito, Testcontainers | Testcontainers는 MySQL 8.4 (§6.4) |
| API 문서화 | (비어 있음) | 미정. 후보: SpringDoc OpenAPI, Spring REST Docs |
| 성능 테스트 | k6 | |
| 배포 | Docker Compose | nginx, app, mysql 세 컨테이너 (10-9) |
| CI/CD | GitHub Actions | CI는 §7. 배포(CD)는 아직 없음 |
| 클라우드 | 단일 VM 기반 배포 | |
| 프론트엔드 | React, TypeScript | React는 **[확정] DEC-002**. 아직 `frontend/` 없음 |

로컬 LLM 실행 환경은 팀원 간에 통일하지 않습니다.

## 2. 결정 상태 요약

| 항목 | 상태 |
| --- | --- |
| 기술 스택 (§1) | 팀 기술 스택 자료 |
| Flyway로 스키마 관리, Hibernate `ddl-auto=validate` | **[확정]** API 명세 8.6([ERD.md](ERD.md), [대응표](API_SPEC.md#8-도메인-구조와-데이터-다른-문서로-이동)). 적용함 |
| 시간대 Asia/Seoul (서버 `Clock`, JDBC, 컨테이너) | **[확정]** API 명세 0.1, 8.5([ERD.md §2](ERD.md#2-공통-필드), [대응표](API_SPEC.md#8-도메인-구조와-데이터-다른-문서로-이동)). 적용함 |
| `local` 프로필에서만 `/dev/login` | **[확정]** API 명세 2장. `local` 프로필은 만들었고, 기능은 회원 담당(A)이 구현 |
| 버전, 빌드 도구, 그룹·아티팩트, 포트, 디렉터리 구조, 의존성, 환경 변수 이름 (§3~§5) | **[초기 설정안]** 적용함 |
| base package `com.recall` | 정함 ([ARCHITECTURE.md §2](ARCHITECTURE.md#2-패키지-구조)). 적용함 |
| Entity 방식 | 정함: 합쳐 쓰기 ([ARCHITECTURE.md §5](ARCHITECTURE.md#5-entity-방식)) |
| 프론트엔드 연결 방식 (Vite proxy, Nginx) | 정함 (10-9, [API_SPEC.md §0.3](API_SPEC.md#03-프론트엔드-연결)) |
| JWT 라이브러리 | **[초기 설정안]** JJWT 0.13.0 (#41에서 제안, 팀 확인 전). 적용함 |
| API 문서화 도구 | 미정 |

## 3. 초기 설정안

| 항목 | 값 | 상태와 메모 |
| --- | --- | --- |
| Java | 21 | 기술 스택. Gradle toolchain으로 지정 |
| Spring Boot | 4.1.2 | **[초기 설정안]** 최신 패치는 4.1.3이다(Spring Initializr의 4.1 계열 선택지도 4.1.3). 4.1.3으로 올릴지는 정하지 않았다 |
| 빌드 도구 | Gradle 9.9.3, Kotlin DSL (`build.gradle.kts`) | **[초기 설정안]** Wrapper 배포본 체크섬(`distributionSha256Sum`)을 고정했다 |
| MySQL | 8.4 | **[초기 설정안]** 로컬(Docker Compose), Testcontainers 모두 `mysql:8.4` |
| Group | `com.recall` | **[초기 설정안]** |
| Artifact | `recall-learning` | **[초기 설정안]** 저장소 이름과 같음 |
| Base package | `com.recall` | 정함. 도메인 패키지는 `com.recall.user` 등 |
| Packaging | Jar | **[초기 설정안]** |
| 인코딩 | UTF-8 | **[초기 설정안]** `JavaCompile` 인코딩 지정 |
| 시간대 | Asia/Seoul | **[확정]** `global/config/ClockConfig`의 `Clock` 빈, `hibernate.jdbc.time_zone`, 컨테이너 `TZ` |
| 백엔드 포트 | 8080 | **[초기 설정안]** API 명세 0.3과 같음 |
| 프론트엔드 포트 | 5173 (Vite 기본) | **[초기 설정안]** |
| 스키마 관리 | Flyway, `spring.jpa.hibernate.ddl-auto=validate` | **[확정]** 마이그레이션 위치 `classpath:db/migration` |

### 3.1 의존성 [초기 설정안]

[`build.gradle.kts`](../build.gradle.kts)에 적용한 목록입니다. 의존성 추가·변경은 팀 협의 대상입니다. Spring Boot 4부터는 기능마다 starter와 테스트 starter가 나뉘어 있습니다.

| 의존성 | 이유 |
| --- | --- |
| `spring-boot-starter-webmvc` | REST API (Spring Boot 4의 Spring Web) |
| `spring-boot-starter-validation` | `@Valid` 요청 검증 |
| `spring-boot-starter-security`, `spring-boot-starter-security-oauth2-client` | 소셜 로그인, JWT 필터 기반 |
| `jjwt-api`, `jjwt-impl`, `jjwt-gson` (0.13.0) | Access Token(JWT) 발급·검증. JSON 처리는 Jackson 2를 추가로 들이지 않으려고 Gson 모듈을 쓴다(Spring Boot 4는 Jackson 3) |
| `spring-boot-starter-data-jpa`, `mysql-connector-j` | ORM, DB |
| `spring-boot-starter-flyway`, `flyway-mysql` | 마이그레이션 (MySQL용 Flyway 모듈 포함) |
| Lombok | 의존성은 들어 있지만 지금 코드에서 쓰는 곳은 없다(`BaseEntity`는 getter를 직접 쓴다). **쓸지는 정하지 않았다** |
| 테스트: 위 starter별 `-test` starter, `spring-boot-testcontainers`, `testcontainers-junit-jupiter`, `testcontainers-mysql` | 계층별 테스트, MySQL 통합 테스트 |

정하지 않은 것: API 문서화 도구, Actuator 사용 여부.

## 4. 저장소 구조 [초기 설정안]

백엔드는 저장소 루트, 프론트엔드는 `frontend/`(아직 없음)에 둡니다. 경로는 `.github/labeler.yml`의 영역 라벨 규칙과 맞춘 것입니다.

```
recall-learning/
├─ build.gradle.kts, settings.gradle.kts    Gradle 빌드 설정
├─ gradlew, gradlew.bat, gradle/wrapper/    Gradle Wrapper (Gradle 설치 불필요)
├─ compose.yaml                             로컬 개발용 MySQL 8.4
├─ .env.example                             환경 변수 이름 (값 없음). 복사해서 .env로 사용
├─ src/main/java/com/recall/
│   ├─ RecallLearningApplication.java
│   ├─ global/config/ClockConfig.java       Asia/Seoul Clock 빈
│   ├─ global/config/JpaAuditingConfig.java JPA Auditing (Clock으로 시각 생성)
│   ├─ global/config/SecurityConfig.java    보안 설정: 세션 없음(STATELESS), 공개 경로, JWT 필터 등록
│   ├─ global/entity/BaseEntity.java        공통 필드 id, createdAt, updatedAt (ERD.md §2)
│   ├─ global/error/                        공통 오류 응답과 예외 처리 (CODE_CONVENTIONS.md §4)
│   ├─ user/domain/                         User, RefreshToken(해시만 저장)과 Repository, 인증 오류 코드 UserErrorCode (401)
│   ├─ user/application/                    AuthService(토큰 발급·재발급·폐기), UserService(내 정보, 소셜 로그인 사용자 등록), OAuthLoginService(소셜 로그인), DevUserSeeder(local 전용 DEV 사용자 시드)
│   ├─ user/presentation/                   AuthController(/api/auth/refresh, /api/auth/logout), UserController(/api/users/me), DevLoginController(local 전용 /dev/login), 소셜 로그인 성공·실패 처리(OAuth2SuccessHandler, OAuth2FailureHandler)
│   ├─ user/infrastructure/jwt/             Access Token 발급·검증과 인증 필터 (JwtProvider, JwtAuthenticationFilter, JwtAuthenticationEntryPoint)
│   ├─ user/infrastructure/oauth/           소셜 로그인 외부 연동 (CustomOAuth2UserService, OAuthAttributes, HttpCookieOAuth2AuthorizationRequestRepository)
│   ├─ study/domain/, study/infrastructure/   Study, StudyMember와 Repository, 초대 코드 생성 InviteCodeGenerator, StudyErrorCode (ERD.md §3)
│   ├─ study/presentation/, study/application/   StudyController(/api/studies, /join, /{studyId}), StudyService와 dto
│   ├─ study/application/, meeting/application/   도메인 간 계약 StudyAccessReader, OpenRangeReader와 dto (ARCHITECTURE.md §6)
│   ├─ meeting/domain/, meeting/infrastructure/   모임 Meeting, 학습 범위 MeetingQuestion, MeetingStatus와 Repository (ERD.md §3)
│   ├─ learning/domain/, learning/infrastructure/   풀이 기록 Attempt, 복습 상태 ReviewState, 복습 간격 규칙, Repository, LearningType, LearningErrorCode, 권장량 계산 DailyQuotaCalculator, 복습 사유 ReviewReason (ERD.md §3)
│   ├─ learning/application/                AttemptService, TodayLearningService(오늘의 학습), 도메인 간 계약 LearningStatReader, ReviewScheduleWriter와 dto (ARCHITECTURE.md §6)
│   ├─ learning/presentation/               LearningController(오늘의 학습·문제 보기·풀이 제출), AttemptController(풀이 조회·채점)
│   ├─ user/application/, problemset/application/   도메인 간 계약 UserProfileReader, QuestionReader, QuestionWriter, ProblemSetWriter와 dto (ARCHITECTURE.md §6)
│   ├─ problemset/domain/, problemset/infrastructure/   문제집 ProblemSet, 문제 Question과 Repository, 오류 코드 ProblemSetErrorCode, 형식 검증 ProblemSetValidator
│   ├─ problemset/application/, problemset/presentation/   ProblemSetService(업로드, 보관함 목록), ProblemSetController(/api/studies/{studyId}/problem-sets)
│   └─ user, problemset, study, learning, meeting/
│       └─ presentation, application, domain, infrastructure/   (ARCHITECTURE.md §2)
├─ src/main/resources/
│   ├─ application.yml                      공통 설정 (비밀값 없음, 환경 변수로 받음)
│   ├─ application-local.yml                local 프로필: .env를 읽음
│   └─ db/migration/                        Flyway 마이그레이션 (V1__init.sql, §6.5)
├─ src/test/java/com/recall/
│   ├─ TestcontainersConfiguration.java     테스트용 MySQL 8.4 컨테이너
│   ├─ RecallLearningApplicationTests.java  환경 확인 테스트
│   ├─ TestRecallLearningApplication.java   Testcontainers MySQL로 앱 실행 (bootTestRun)
│   ├─ V1InitMigrationTest.java             V1 마이그레이션 검증
│   ├─ global/config/JpaAuditingConfigTest.java
│   ├─ global/config/SecurityConfigTest.java
│   ├─ global/error/GlobalExceptionHandlerTest.java
│   ├─ learning/domain/, learning/application/, learning/infrastructure/, learning/presentation/   learning 도메인 규칙 단위 테스트, 계약·AttemptService·오늘의 학습 테스트, Repository·동시 제출·동시 채점 테스트, 풀이·오늘의 학습 API 테스트
│   ├─ problemset/application/, problemset/domain/   problemset 계약 통합 테스트(트랜잭션 밖에서 실행), 오류 코드·형식 검증 테스트
│   ├─ problemset/presentation/ProblemSetControllerTest.java   업로드·보관함 목록 API
│   ├─ meeting/domain/, meeting/application/, meeting/infrastructure/   meeting 도메인 단위 테스트, 열린 범위 계약 통합 테스트(트랜잭션 밖에서 실행), Repository·고유 제약 테스트
│   ├─ study/domain/, study/application/, study/infrastructure/, study/presentation/   study 도메인 단위 테스트, 계약·서비스·동시 가입 테스트, Repository 테스트, API 테스트
│   ├─ user/application/UserProfileReaderTest.java, UserServiceNicknameTest.java, OAuthLoginServiceTest.java(가입·재로그인·동시 첫 로그인), OAuthLoginServiceRetryTest.java
│   ├─ user/presentation/AuthControllerTest.java, DevLoginControllerTest.java, UserControllerTest.java, GoogleOAuthLoginTest.java(Google 로그인 흐름)
│   ├─ user/infrastructure/jwt/JwtProviderTest.java
│   └─ user/infrastructure/oauth/           프로필 변환(OAuthAttributesTest, CustomOAuth2UserServiceTest), 쿠키 저장
├─ src/test/resources/config/application.yml 테스트 전용 jwt.secret, 가짜 Google 클라이언트 값 (실제 비밀값 아님)
├─ .github/workflows/backend-ci.yml         백엔드 CI (§7)
├─ .github/workflows/pr-automation.yml      PR 영역 라벨·담당자 자동 지정
├─ scripts/setup-labels.sh                  라벨 정의 (CONVENTIONS.md §5)
├─ frontend/                                React + TypeScript (Vite), 아직 없음
└─ docs/
```

- 배포 프로필 이름(예: `prod`)과 배포용 Docker Compose 파일은 배포 작업에서 정합니다. 루트의 `compose.yaml`은 로컬 개발용입니다.

## 5. 환경 변수

비밀값은 저장소에 올리지 않고 환경 변수로 받습니다 ([CONVENTIONS.md §7](CONVENTIONS.md#7-민감정보), [AGENTS.md §8](../AGENTS.md#8-민감정보)). 저장소에는 값이 없는 [`.env.example`](../.env.example)만 둡니다. 이름은 **[초기 설정안]** 입니다.

| 변수 | 용도 | 읽는 곳 |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | 실행 프로필. 로컬은 `local` | Spring. `./gradlew bootRun`은 값이 없으면 `local` |
| `TZ` | `Asia/Seoul` | 컨테이너 |
| `DB_URL` | 애플리케이션의 JDBC URL (예: `jdbc:mysql://localhost:3306/recall`) | `application.yml` |
| `DB_USERNAME`, `DB_PASSWORD` | DB 사용자. 로컬 Compose가 이 사용자를 만든다 (`root` 불가) | `application.yml`, `compose.yaml` |
| `DB_NAME`, `DB_PORT` | 로컬 DB 이름, 호스트 포트(기본 3306). `DB_URL`과 맞춘다 | `compose.yaml` |
| `MYSQL_ROOT_PASSWORD` | 로컬 MySQL root 비밀번호 | `compose.yaml` |
| `JWT_SECRET` | HS256 서명 키 (API 명세 0.2). **32바이트 이상**의 임의 문자열. 없거나 짧으면 애플리케이션이 뜨지 않는다 | `application.yml`(`jwt.secret`) |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google OAuth (API 명세 2장) | `application.yml`(`spring.security.oauth2.client.registration.google`) |
| `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET` | Naver OAuth (P1, 10-2) | 아직 없음 |
| `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET` | Kakao OAuth (P1, 10-2) | 아직 없음 |

- **`.env`를 읽는 방법:** Docker Compose는 같은 폴더의 `.env`를 자동으로 읽습니다. 애플리케이션은 `local` 프로필일 때 `application-local.yml`의 `spring.config.import: optional:file:.env[.properties]`로 읽습니다. 실행 위치(작업 디렉터리)가 프로젝트 루트여야 합니다.
- **테스트:** `.env`를 읽지 않습니다. DB 접속 정보는 Testcontainers가 넣습니다. `jwt.secret`과 Google 클라이언트 값은 `src/test/resources/config/application.yml`의 테스트 전용 값을 씁니다(실제 비밀값 아님, 테스트는 Google을 부르지 않음). 예외로 `local` 프로필을 켜는 테스트(`SecurityConfigTest.LocalProfile`, `DevLoginControllerTest.LocalProfile`)는 `.env`가 있으면 읽지만, DB는 Testcontainers 접속 정보가 우선하고 `jwt.secret`도 테스트 값으로 덮어써서 결과에 영향이 없습니다.
- 토큰 수명은 Access 30분, Refresh 14일이다 (10-1). `application.yml`의 `jwt.access-token-validity`, `jwt.refresh-token-validity`로 둔다.
- 각 OAuth 제공자 콘솔에 돌아오는 주소를 등록해야 한다. 로컬 주소는 Vite proxy 기준 `http://localhost:5173/login/oauth2/code/{provider}`이고, 콘솔 앱 등록과 값 관리는 A가 한다 ([API_SPEC.md §2](API_SPEC.md#2-회원-oauth-로그인)).

## 6. 실행 방법

아래 명령은 초기화 작업에서 Windows(Git Bash) + Docker Desktop으로 실제 실행해 확인했습니다. macOS·Linux도 같은 명령입니다. Windows의 PowerShell·명령 프롬프트에서는 `./gradlew` 대신 `.\gradlew`를 씁니다.

### 6.1 처음 한 번

```bash
cp .env.example .env
# .env에서 DB_USERNAME(root 제외), DB_PASSWORD, MYSQL_ROOT_PASSWORD, JWT_SECRET(32바이트 이상)을 채운다
# JWT_SECRET은 openssl rand -base64 48 의 결과를 넣으면 된다
```

### 6.2 로컬 MySQL

```bash
docker compose up -d --wait     # MySQL 8.4 실행, healthy가 될 때까지 기다림
docker compose ps               # 상태 확인
docker compose down             # 중지 (데이터 유지)
docker compose down -v          # 중지하고 데이터까지 삭제 (DB를 처음부터 다시 만들 때)
```

데이터는 Docker 볼륨 `recall-learning_mysql-data`에 남습니다. 마이그레이션 파일을 고쳐서 Flyway 체크섬 오류가 나면 `down -v`로 DB를 새로 만듭니다.

### 6.3 애플리케이션

```bash
./gradlew bootRun               # local 프로필, http://localhost:8080
```

- 정상이면 로그에 `The following 1 profile is active: "local"`, Flyway `Successfully validated`, `Tomcat started on port 8080`이 나옵니다.
- `.env`에 `JWT_SECRET`(32바이트 이상)이 없으면 뜨지 않습니다(§5).
- `/api/**`는 로그인이 필요해서 토큰 없이 부르면 `401`과 `{ code, message, details }` 형식의 오류 응답이 옵니다.
- **개발용 로그인 (`local` 프로필 전용):** 서버가 뜰 때 가상 구성원 `seed-1`~`seed-4`(`provider = DEV`)가 없으면 만들고, 로그에 `/dev/login용 DEV 사용자: seed-1(개발용1) → userId 1, ...`처럼 id를 남깁니다. id는 로컬 DB마다 다를 수 있으니 로그로 확인합니다.
  - `POST /dev/login` 본문 `{ "userId": 1 }` → `{ "accessToken": "...", "expiresIn": 1800 }`과 Refresh Token 쿠키. 이후 요청에 `Authorization: Bearer {accessToken}`을 붙입니다.
  - Access Token은 30분 뒤 만료됩니다. 그때는 `POST /api/auth/refresh`(Refresh Token 쿠키를 붙여서)로 새로 받거나 `/dev/login`을 다시 부릅니다.
  - 여러 사람이 필요한 기능(토론 후보 등)은 DEV 사용자마다 로그인해 각자 토큰으로 요청합니다. 스터디 가입 같은 데이터도 그 토큰으로 API를 불러 만듭니다.
- 8080을 다른 프로그램이 쓰고 있으면 `./gradlew bootRun --args='--server.port=18080'`처럼 포트를 바꿔 실행합니다.
- IntelliJ에서 실행할 때: Run Configuration의 Active profiles에 `local`, Working directory는 프로젝트 루트.
- 로컬 MySQL 없이 띄우려면 `./gradlew bootTestRun` (Testcontainers MySQL 사용, 종료하면 데이터가 사라짐).

### 6.4 빌드와 테스트

```bash
./gradlew build                 # 컴파일 + 테스트 + jar
./gradlew test                  # 테스트만
```

- 테스트는 Testcontainers가 `mysql:8.4` 컨테이너를 띄우므로 **Docker가 실행 중이어야** 합니다. 처음에는 이미지를 받느라 1분 정도 걸립니다.
- DB가 필요한 테스트는 `@Import(TestcontainersConfiguration.class)`를 붙입니다. 테스트 클래스마다 설정이 같으면 Spring 컨텍스트와 컨테이너를 다시 쓰므로 빨라집니다.
- 날짜가 걸린 규칙은 고정된 `Clock`으로 테스트합니다 ([CODE_CONVENTIONS.md](CODE_CONVENTIONS.md)).
- 실패한 테스트 보고서: `build/reports/tests/test/index.html`

### 6.5 Flyway 마이그레이션

- 위치: `src/main/resources/db/migration/`. 파일 이름은 Flyway 규칙 `V<버전>__<설명>.sql` (밑줄 두 개)을 따릅니다.
- 마이그레이션 담당은 C입니다 ([ARCHITECTURE.md §3](ARCHITECTURE.md#3-역할별-소유-데이터)).
- `V1__init.sql`: [ERD.md](ERD.md)의 테이블 11개(열, 외래 키, 고유 제약, 조회용 인덱스)를 만드는 첫 마이그레이션입니다.
- **V1 이후 파일의 버전 번호는 날짜 + 그날의 순번으로 씁니다.** 세 명이 동시에 파일을 추가해도 번호가 겹치지 않게 하기 위해서입니다.
  - 형식: `V{yyyyMMdd}_{순번}__{설명}.sql` (한국 시간 날짜, 순번은 그날 1부터, 설명은 영어 소문자와 `_`)
  - 예: `V20261213_1__add_problem_set_tag.sql`, 같은 날 두 번째 파일은 `V20261213_2__...`
  - Flyway는 `20261213_1`을 버전 `20261213.1`로 읽으므로 V1 다음에, 날짜와 순번 순서대로 실행됩니다.
  - 같은 날 같은 순번이 겹치면 **늦게 병합하는 쪽이 병합 전에** 순번을 올립니다.
  - PR을 오래 열어 두는 사이 더 늦은 번호의 파일이 먼저 `main`에 병합되면, 내 파일이 그보다 이른 번호가 되어 Flyway가 실행을 거부합니다(`outOfOrder` 기본값 false). 이때도 병합 전에 내 파일의 번호를 병합하는 날짜와 순번으로 바꿉니다.
- 이미 `main`에 병합된 마이그레이션 파일은 고치지 않고 새 버전 파일을 추가합니다.
- `ddl-auto=validate`이므로 Entity와 테이블이 맞지 않으면 애플리케이션과 테스트가 시작되지 않습니다. V1에 없는 테이블·열이 필요하면 그 Entity를 바꾸는 PR에 새 마이그레이션 파일을 함께 넣습니다.

## 7. CI

[`.github/workflows/backend-ci.yml`](../.github/workflows/backend-ci.yml)이 모든 PR과 `main` Push에서 `./gradlew build`(테스트 포함)를 실행합니다.

- GitHub 호스트 러너(ubuntu)의 Docker로 Testcontainers MySQL을 띄웁니다. 비밀값은 쓰지 않습니다.
- Gradle Wrapper jar 체크섬을 Gradle 공식 값과 비교하고, 의존성은 `actions/setup-java`의 Gradle 캐시로 재사용합니다. 저장소 Actions 정책상 GitHub 소유 action(`actions/*`)만 쓸 수 있습니다.
- 실패하면 PR의 Checks 탭에서 로그를 보고, Artifacts의 `test-reports`에서 테스트 보고서를 받습니다.
- 같은 PR에 새 커밋을 Push하면 이전 실행은 취소됩니다. `main` Push도 같은 방식이라, 연달아 병합하면 앞의 `main` 실행이 취소될 수 있습니다.
- `빌드와 테스트`는 Ruleset 필수 상태 체크라서 통과해야 병합할 수 있습니다. 최신 `main` 반영은 강제하지 않으며, 공통 코드·API 계약·DB 스키마를 바꾸는 PR만 반영 후 다시 검증합니다.
- `main`에 병합된 뒤에도 실행됩니다. `main`의 CI가 실패하면 다른 PR 병합보다 수정이 먼저입니다.
- 위 규칙의 상세 내용: [CONVENTIONS.md §4](CONVENTIONS.md#병합-전후-확인)

## 8. 온보딩

### 8.1 공통 준비

| 준비 | 확인 방법 |
| --- | --- |
| JDK 21 | `java -version`이 21. Gradle toolchain도 21을 찾아야 하므로 IntelliJ의 Gradle JVM도 21로 둔다 |
| Docker Desktop (또는 호환 엔진) | `docker info`가 오류 없이 나옴. Testcontainers와 로컬 MySQL에 필요 |
| Git, GitHub CLI(선택) | `gh auth status`. AI로 Issue·PR을 다룰 때 필요 |
| IntelliJ IDEA (권장) | Lombok 플러그인과 Annotation Processing 켜기 |

Gradle은 따로 설치하지 않습니다. `./gradlew`가 맞는 버전을 받습니다.

### 8.2 첫 실행 순서

1. 저장소를 받고 §6.1~§6.4를 따라 `docker compose up -d --wait`, `./gradlew build`, `./gradlew bootRun`이 되는지 확인한다.
2. 협업 규칙을 읽는다: [CONVENTIONS.md](CONVENTIONS.md) (Issue → 브랜치 → PR → 리뷰 → Squash merge), AI를 쓴다면 [AGENTS.md](../AGENTS.md).
3. 자기 도메인 문서를 읽는다: [API_SPEC.md](API_SPEC.md)의 담당 API, [ARCHITECTURE.md](ARCHITECTURE.md) §4(계층 규칙)·§6(도메인 간 계약), [ERD.md](ERD.md)의 담당 테이블, [CODE_CONVENTIONS.md](CODE_CONVENTIONS.md)의 파일 목록.
4. 작업은 Issue를 만들고 `<type>/<이슈번호>-<설명>` 브랜치에서 시작한다.
5. AI로 Issue를 만들면 AI가 우선순위(P0/P1/P2)를 판단해 지정하고 근거를 보고한다. 직접 정하고 싶으면 요청에 적는다. 기준은 [CONVENTIONS.md §6](CONVENTIONS.md#6-github-projects).

### 8.3 코드 작성 전에 정한 것

첫 Entity·API 코드를 쓰기 전에 정한 내용입니다. 아직 정하지 않은 것은 [API_SPEC.md §10](API_SPEC.md#10-정할-것)에 있습니다.

- Entity 방식은 합쳐 쓰기로 정했다. Entity 규칙 4개를 지킨다 ([ARCHITECTURE.md §5](ARCHITECTURE.md#5-entity-방식)).
- 공통 오류 응답과 `BaseEntity`, 보안 설정의 담당: 공통 오류 응답·보안 설정은 A, `BaseEntity`·`JpaAuditingConfig`는 C ([ARCHITECTURE.md §3](ARCHITECTURE.md#3-역할별-소유-데이터)).

### 8.4 역할별 시작점

역할과 소유 데이터는 [ARCHITECTURE.md §3](ARCHITECTURE.md#3-역할별-소유-데이터)을 따릅니다. 다른 도메인의 패키지는 고치지 않고, 필요한 기능은 상대 도메인의 계약(application 계층)으로 요청합니다. 계약 목록과 이름은 [ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약)에 있습니다. A(problemset) 계약은 A가 #29에서 확인했습니다.

아래 표는 개발을 시작할 때의 계획입니다. 지금 진행 상황은 GitHub Projects의 Issue와 PR을 봅니다.

| 역할 | 패키지 | 먼저 할 일 | 다른 역할이 기다리는 것 |
| --- | --- | --- | --- |
| A. 회원 및 문제집 | `user`, `problemset`, `global`의 공통 예외 | 보안 설정(`SecurityConfig`), 공통 오류 응답·예외, `local` 프로필 `/dev/login`, OAuth·JWT 환경 변수(§5)를 설정에 연결 | 공통 오류 응답, 로그인 사용자 id를 꺼내는 방법, `/dev/login` (B·C의 API 테스트에 필요), 계약 `QuestionReader`·`QuestionWriter`·`ProblemSetWriter` |
| B. 개인 학습 및 복습 | `learning` | 풀이 기록·복습 상태 도메인 규칙과 단위 테스트(고정 `Clock`) | 계약 `LearningStatReader`·`ReviewScheduleWriter` (C의 meeting이 사용) |
| C. 스터디 및 모임 | `study`, `meeting`, Flyway 마이그레이션, `global`의 `BaseEntity`·`JpaAuditingConfig` | 첫 마이그레이션과 버전 규칙(§6.5), `BaseEntity`·`JpaAuditingConfig`, 스터디 구성원 확인 계약 | 테이블 마이그레이션과 `BaseEntity`(모든 Entity가 필요), 계약 `StudyAccessReader`(모든 도메인이 사용)와 `OpenRangeReader`(B가 사용) |

- 컨트롤러는 로그인 사용자 id를 `@AuthenticationPrincipal Long userId`로 받습니다. 컨트롤러 테스트에서는 `spring-security-test`의 `.with(authentication(UsernamePasswordAuthenticationToken.authenticated(1L, null, List.of())))`로 userId를 넣습니다. `@WithMockUser`는 principal이 `Long`이 아니라서 userId가 `null`로 들어옵니다.
- `global`은 공통 예외·`SecurityConfig`·JWT 필터를 A가, `BaseEntity`·`JpaAuditingConfig`를 C가 만듭니다.
