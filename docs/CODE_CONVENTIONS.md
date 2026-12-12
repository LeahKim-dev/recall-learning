# 코드 컨벤션

Java 코드의 파일명 규칙과 도메인별 파일 구성을 정합니다.
브랜치·커밋·PR·라벨 규칙은 [CONVENTIONS.md](CONVENTIONS.md)(GitHub 협업 규칙의 정본)를 따르고, 이 문서에서 다시 적지 않습니다.
표기(**[제안]**, **[미결정 10-n]**)는 [API_SPEC.md](API_SPEC.md#표기와-관련-문서)와 같습니다. 표기가 없는 내용은 정해진 규칙입니다.
패키지 구조는 [ARCHITECTURE.md §2](ARCHITECTURE.md#2-패키지-구조)(base package `com.recall`, 도메인별 4계층), 테이블·열 이름은 [ERD.md §1](ERD.md#1-이름-규칙)을 따릅니다.

## 1. 정하지 않은 것

표기가 없는 내용은 정해진 규칙입니다. 아래만 아직 정하지 않았습니다.

| 항목 | 상태 |
| --- | --- |
| 도메인별 파일 목록 (§5) | **[제안]** 담당자가 구현하면서 바꿀 수 있다 |
| Request·Response를 `record`로 만들기 (§2) | **[제안]** |
| 코드 포매터, 정적 분석 도구, import 순서 | 정하지 않음. 필요하면 Issue로 제안 |

## 2. 일반 규칙

- 인코딩 UTF-8, 시간대 Asia/Seoul ([DEVELOPMENT_SETUP.md §3](DEVELOPMENT_SETUP.md#3-초기-설정안)).
- Request와 Response는 Java `record`로 만든다. 여러 API에서 같은 모양이 나오면 하나를 같이 쓴다. **[제안]**
- 오늘 날짜는 주입받은 `Clock`으로 구한다. `LocalDate.now()`, `LocalDateTime.now()`를 인자 없이 부르지 않는다 ([API_SPEC.md §0.1](API_SPEC.md#01-기본)).
- 비밀키, OAuth `client-secret`, DB 비밀번호는 코드와 설정 파일에 적지 않고 환경 변수로 받는다 ([CONVENTIONS.md §7](CONVENTIONS.md#7-민감정보), [DEVELOPMENT_SETUP.md §5](DEVELOPMENT_SETUP.md#5-환경-변수)).

## 3. 파일명 규칙

DTO에 `DTO` 접미사를 붙이지 않는다. `~Response`(O), `~ResponseDTO`(X). 나머지 파일 이름은 아래 표를 따른다.

| 종류 | 계층 | 이름 | 예 |
| --- | --- | --- | --- |
| Controller | presentation | `{대상}Controller` | `StudyController`, `AgendaController` |
| 요청 본문 | application/dto | `{동작}{대상}Request` | `CreateStudyRequest`, `SubmitAttemptRequest` |
| 응답 본문 | application/dto | `{대상}Response`, 필요하면 `{대상}{종류}Response` | `StudyResponse`, `StudyDetailResponse` |
| 다른 도메인에 넘기는 값 | application/dto | `{대상}Info` | `QuestionInfo`, `FirstAttemptStatInfo` |
| 같은 도메인 안의 Service 결과 | application/dto | `{대상}Result` | `TokenIssueResult` |
| Service | application | `{대상}Service` (UseCase 인터페이스는 구현이 둘 이상일 때만) | `AttemptService` |
| 다른 도메인에 제공하는 계약 | application | `{대상}Reader`(조회), `{대상}Writer`(변경) | `StudyAccessReader`, `ReviewScheduleWriter` |
| Entity | domain | 단수 명사 | `Attempt`, `ReviewState` |
| enum | domain | 단수 명사 | `MeetingStatus`, `Confidence` |
| 도메인 서비스 | domain | 하는 일을 나타내는 명사 | `ReviewIntervalPolicy`, `DailyQuotaCalculator` |
| Repository 인터페이스 | domain | `{Entity}Repository` | `AttemptRepository` |
| Spring Data 인터페이스 | infrastructure | `{Entity}JpaRepository` | `AttemptJpaRepository` |
| 오류 코드 | domain | `{도메인}ErrorCode` (global의 `ErrorCode` 인터페이스 구현) | `StudyErrorCode` |
| 테스트 | test | 대상 클래스명 + `Test` | `AttemptServiceTest` |

- Entity는 JPA 어노테이션을 바로 붙이는 합쳐 쓰기라 `JpaEntity`, `Mapper`, `RepositoryImpl` 클래스는 만들지 않는다 ([ARCHITECTURE.md §5](ARCHITECTURE.md#5-entity-방식)).

## 4. DTO와 오류 코드

- [API_SPEC.md §0.4](API_SPEC.md#04-오류-응답)의 오류 코드 문자열(`NOT_STUDY_LEADER` 등)은 enum 상수 이름과 같게 한다.
- 오류 응답 모양은 `{ "code", "message", "details" }`이다. 공통 클래스(`ErrorCode`, `GlobalErrorCode`, `BusinessException`, `ErrorResponse`, `GlobalExceptionHandler`)는 `global/error`에 둔다 ([API_SPEC.md §0.4](API_SPEC.md#04-오류-응답)).
- 성공 응답은 데이터를 그대로 돌려준다 (감싸는 객체 없음).

## 5. 도메인별 파일 [제안]

`com.recall` 아래 경로. 파일명은 §3을 따른 제안이며, 담당자가 구현하면서 바꿀 수 있다.

### global (공통 예외·`SecurityConfig`: A, `BaseEntity`·`JpaAuditingConfig`: C)

| 위치 | 파일 |
| --- | --- |
| `global/config` | `SecurityConfig`, `JpaAuditingConfig`, `ClockConfig`(`Clock` 빈) |
| `global/entity` | `BaseEntity` ([ERD.md §2](ERD.md#2-공통-필드). 모든 Entity가 상속) |
| `global/error` | `ErrorCode`(인터페이스), `GlobalErrorCode`(공통 오류 코드: `VALIDATION_ERROR`, `NOT_FOUND`, `CONCURRENT_MODIFICATION` 등), `BusinessException`, `ErrorResponse`, `GlobalExceptionHandler` |

### user (A)

| 계층 | 파일 |
| --- | --- |
| presentation | `AuthController`(`/api/auth/*`), `UserController`(`/api/users/me`), `DevLoginController`(`@Profile("local")`, `/dev/login`), `OAuth2SuccessHandler`, `OAuth2FailureHandler`(소셜 로그인 성공·실패. Spring Security가 HTTP 요청에서 부르는 입구라 presentation) |
| application | `AuthService`(refresh, logout, 토큰 발급), `UserService`(내 정보, 닉네임, 소셜 로그인 사용자 등록), `OAuthLoginService`(소셜 로그인: 사용자 등록 → 토큰 발급), `UserProfileReader`(계약: 닉네임 조회) |
| application/dto | `TokenResponse`, `MeResponse`, `UpdateNicknameRequest`, `DevLoginRequest`, `TokenIssueResult` |
| domain | `User`, `Provider`(enum), `OAuthProfile`(제공자 프로필), `RefreshToken`, `UserRepository`, `RefreshTokenRepository`, `AccessTokenIssuer`(구현은 `JwtProvider`), `UserErrorCode` |
| infrastructure | `UserJpaRepository`, `RefreshTokenJpaRepository` |
| infrastructure/oauth | `CustomOAuth2UserService`(제공자 프로필 → `OAuthProfile`), `OAuthAttributes`, `HttpCookieOAuth2AuthorizationRequestRepository` |
| infrastructure/jwt | `JwtProvider`, `JwtAuthenticationFilter`, `JwtAuthenticationEntryPoint` |

### study (C)

| 계층 | 파일 |
| --- | --- |
| presentation | `StudyController` (`/api/studies`, `/join`, `/{studyId}`, `/invite-code`, `/members/me`) |
| application | `StudyService`, `StudyAccessReader`(계약: 구성원·스터디장 확인, 소속 정보, 활동 중인 구성원 목록) |
| application/dto | `CreateStudyRequest`, `JoinStudyRequest`, `StudyResponse`, `StudyDetailResponse`, `MemberResponse`, `MembershipInfo` |
| domain | `Study`, `StudyMember`, `StudyRole`, `StudyMemberStatus`, `InviteCodeGenerator`, `StudyRepository`, `StudyMemberRepository`, `StudyErrorCode` |
| infrastructure | `StudyJpaRepository`, `StudyMemberJpaRepository` |

### problemset (A)

| 계층 | 파일 |
| --- | --- |
| presentation | `ProblemSetController` (`/api/studies/{studyId}/problem-sets`, `/api/problem-sets/{setId}`), `ProblemSetGuideController` (`/api/guides/problem-set`) |
| application | `ProblemSetService`(업로드, 목록, 상세, 삭제), `QuestionReader`(계약: 문제 읽기), `QuestionWriter`(계약: O 기준 변경), `ProblemSetWriter`(계약: 사용 표시 켜기·끄기) |
| application/dto | `UploadProblemSetRequest`, `QuestionRequest`, `ProblemSetResponse`, `ProblemSetSummaryResponse`, `ProblemSetDetailResponse`, `QuestionSummaryResponse`, `QuestionInfo` |
| domain | `ProblemSet`, `Question`, `ProblemSetValidator`(JSON 검증 규칙), `ProblemSetRepository`, `QuestionRepository`, `ProblemSetErrorCode` |
| infrastructure | `ProblemSetJpaRepository`, `QuestionJpaRepository` |

### learning (B)

| 계층 | 파일 |
| --- | --- |
| presentation | `LearningController` (`/api/learning/today`, `/questions/{id}`, `/questions/{id}/attempts`, `/questions/{id}/first-answers`), `AttemptController` (`/api/attempts/{id}`, `/grade`) |
| application | `TodayLearningService`, `AttemptService`(제출, 조회, 채점), `FirstAnswerService`, `LearningStatReader`(계약: 첫 풀이 통계, 구성원별 완료 수, 학습 시작 여부), `ReviewScheduleWriter`(계약: 공동 복습 반영) |
| application/dto | `TodayLearningResponse`, `QuestionToSolveResponse`, `SubmitAttemptRequest`, `SubmitAttemptResponse`, `AttemptResponse`, `GradeRequest`, `GradeResponse`, `FirstAnswersResponse`, `FirstAttemptStatInfo` |
| domain | `Attempt`, `ReviewState`, `Confidence`, `AttemptStatus`, `GradeResult`, `ReviewIntervalPolicy`(3·7·14·30·60일), `DailyQuotaCalculator`(권장량), `ReviewReason`(복습 사유), `AttemptRepository`, `ReviewStateRepository`, `LearningErrorCode` |
| infrastructure | `AttemptJpaRepository`, `ReviewStateJpaRepository` |

### meeting (C)

| 계층 | 파일 |
| --- | --- |
| presentation | `MeetingController` (모임, 범위, 진행 현황, 완료), `DiscussionController` (문제별 통계, 토론 후보, 안건, 토론 결과) |
| application | `MeetingService`(만들기, 현재 모임, 변경, 진행 현황, 완료), `CandidateService`(통계, 후보), `AgendaService`(안건 확정·조회, 토론 결과), `OpenRangeReader`(계약: 열린 범위 제공, learning이 부름) |
| application/dto | `CreateMeetingRequest`, `UpdateMeetingRequest`, `MeetingResponse`, `ProgressResponse`, `QuestionStatResponse`, `CandidateResponse`, `ConfirmAgendaRequest`, `AgendaItemResponse`, `SaveAgendaResultRequest`, `AgendaResultResponse`, `CompleteMeetingResponse`, `CurrentRangeInfo`, `PreviousRangeQuestionInfo` |
| domain | `Meeting`, `MeetingQuestion`, `AgendaItem`, `MeetingStatus`, `CandidateReason`, `CandidatePolicy`(후보 조건과 정렬), `MeetingRepository`, `MeetingQuestionRepository`, `AgendaItemRepository`, `MeetingErrorCode` |
| infrastructure | `MeetingJpaRepository`, `MeetingQuestionJpaRepository`, `AgendaItemJpaRepository` |

## 6. 테스트

- 테스트 클래스 이름은 대상 클래스명 + `Test` (§3).
- 도구: JUnit, Mockito, Testcontainers (팀 기술 스택). DB가 필요한 테스트는 Testcontainers의 MySQL로 돌린다 ([DEVELOPMENT_SETUP.md §1](DEVELOPMENT_SETUP.md#1-기술-스택)).
- 날짜가 걸린 규칙은 고정된 `Clock`을 넣어 자정 전후, 남은 일수 0 같은 경우를 확인한다 (기획서 14.3).
- 동시성 규칙(중복 제출, 중복 완료, 1인 1스터디)은 DB 제약이 실제로 막는지 통합 테스트로 확인한다. 검증 항목 목록은 [API_SPEC.md §9](API_SPEC.md#9-검증-계획과-연결).
