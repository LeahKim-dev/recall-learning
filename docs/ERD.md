# ERD

엔티티, 테이블, 고유 제약, 인덱스를 정합니다. 실제 테이블은 Flyway 마이그레이션으로 만들며, 이 문서는 그 기준입니다 (첫 마이그레이션: `src/main/resources/db/migration/V1__init.sql`).
표기(**[확정]**, **[제안]**, **[미결정 10-n]**, **[확인 필요 11-n]**)는 [API_SPEC.md](API_SPEC.md#표기와-관련-문서)와 같습니다.

| 관련 문서 | 내용 |
| --- | --- |
| [ARCHITECTURE.md](ARCHITECTURE.md) | 패키지 사이에는 id로만 참조, Entity 방식 |
| [API_SPEC.md](API_SPEC.md) | 각 열을 쓰는 API와 오류 코드 |
| [DEVELOPMENT_SETUP.md](DEVELOPMENT_SETUP.md) | Flyway, `ddl-auto=validate`, 시간대 설정 |

## 1. 이름 규칙

- 테이블은 Flyway 마이그레이션으로 만들고, JPA는 `ddl-auto=validate`로 맞는지만 확인한다. DB 마이그레이션 담당: C.
- 이름은 테이블·열 모두 snake_case.
- **테이블 이름은 단수형**으로, Entity 이름을 snake_case로 바꾼 것이다 (Spring 기본 규칙과 같아서 `@Table`이 필요 없다).
- 예외는 `users` 하나다. `user`는 MySQL 키워드라 피한다. 엔티티는 `@Table(name = "users")`. 다른 테이블을 새로 만들 때도 예약어(`order`, `group` 등)와 겹치면 같은 방법으로 복수형을 쓴다.
- 외래 키는 DB에 모두 건다. 코드에서는 다른 패키지의 Entity를 id로만 가리키지만([ARCHITECTURE.md §4](ARCHITECTURE.md#4-계층-규칙)), 잘못된 id가 들어가는 것은 DB가 막는다.

## 2. 공통 필드

모든 엔티티의 공통 필드: **id, createdAt, updatedAt** (**[확정] DEC-004** 팀 합의)

```java
// global/entity/BaseEntity.java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected BaseEntity() {
    }

    // getId(), getCreatedAt(), getUpdatedAt()만 둔다 (setter 없음)
}
// global/config/JpaAuditingConfig: @EnableJpaAuditing 한 번, 시각은 주입한 Clock(Asia/Seoul)으로 만든다
```

- 모든 Entity가 `BaseEntity`를 상속한다 ([ARCHITECTURE.md §5](ARCHITECTURE.md#5-entity-방식)). 아래 표의 "주요 필드"에는 공통 필드를 적지 않는다.
- 연결 엔티티(StudyMember, MeetingQuestion)도 복합 키 대신 `id`를 쓴다. JPA에서 복합 키는 코드가 길어지고, 고유성은 고유 제약으로 따로 지키면 된다.
- 시각은 한국 시간 `LocalDateTime`으로 저장한다. 서버와 DB 연결의 시간대를 맞춘다 (`spring.jpa.properties.hibernate.jdbc.time_zone=Asia/Seoul`, 컨테이너 `TZ=Asia/Seoul`).
- **주의: 벌크 UPDATE(JPQL `update`)는 `updatedAt`을 바꾸지 않는다.** `@LastModifiedDate`는 엔티티를 고쳐 저장할 때만 동작하므로, 벌크 쿼리에는 `updatedAt = :now`를 직접 넣는다.
- `Meeting`, `ReviewState`처럼 낙관적 락(`version`)을 쓰는 엔티티는 벌크로 바꾸지 않고 엔티티를 고친다. 벌크 쿼리는 `version`을 올리지 않아 같은 시점의 다른 수정과 부딪혀도 충돌이 잡히지 않고 나중에 쓰는 쪽이 덮어쓰기 때문이다. 모임 완료의 공동 복습 반영도 구성원별 `ReviewState`를 고친다 ([ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약)).
- `createdAt`, `updatedAt`은 **기록용 시각**이다. 서비스 규칙에 쓰는 시각(`completedAt`, `gradedAt`, `lastLoginAt`, `nextReviewDate`)은 따로 둔다. `updatedAt`은 아무 필드나 바뀌어도 갱신되므로 "언제 채점했나" 같은 질문에 답할 수 없기 때문이다.

## 3. 엔티티

### 3.1 엔티티 목록

| 패키지 | 엔티티 | 주요 필드 (공통 필드 제외) | 메모 |
| --- | --- | --- | --- |
| user | User | provider, providerId, email, nickname, lastLoginAt | (provider, providerId) 고유. 비밀번호 없음. §3.2 참고 |
| user | RefreshToken | user, tokenHash(고유), expiresAt | 토큰 원문이 아니라 SHA-256 해시만 저장. 로그아웃하면 삭제. 만료된 행은 로그인할 때 그 사용자 것을 함께 지운다 |
| study | Study | name, inviteCode(고유) | 스터디장은 `StudyMember.role`로만 둔다 (같은 정보를 두 곳에 두지 않음) |
| study | StudyMember | study, userId, role(LEADER/MEMBER), status(ACTIVE/LEFT), activeFlag | 1인 1스터디는 activeFlag 고유 제약으로 막는다 (§5) |
| problemset | ProblemSet | studyId, uploaderId, title, inUse | inUse는 이 문제집의 문제가 하나라도 모임 범위에 들어 있는지. C가 계약으로 켜고 끈다 ([ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약)). V1의 열 주석("모임 범위에 쓰인 적 있음")이 아니라 이 설명이 기준이다(병합된 마이그레이션은 고치지 않음). **[확정]** |
| problemset | Question | problemSet, orderNo, content, modelAnswer, criterion | criterion은 **현재** 기준 |
| meeting | Meeting | studyId, title, meetingDate, status(IN_PROGRESS/COMPLETED), inProgressFlag, completedAt, version | 스터디당 진행 중 모임 하나는 inProgressFlag 고유 제약, 중복 완료는 version으로 막는다 |
| meeting | MeetingQuestion | meeting, questionId, orderNo | 이것이 "학습 범위". 문제 단위이며, orderNo는 범위 안 순서 |
| meeting | AgendaItem | meeting, questionId, 확정 당시 통계, conclusion, criterionBefore, criterionAfter | 결론과 기준 변경 기록 |
| learning | Attempt | userId, questionId, answer, confidence, criterionSnapshot, status(SUBMITTED/GRADED), result, gradedAt, firstFlag, openFlag | **기록**. 쌓기만 한다. 제출 시각 = createdAt |
| learning | ReviewState | userId, questionId, step, nextReviewDate, lastConfidentWrong, version | **현재 상태**. (userId, questionId) 고유. **첫 채점 때 만든다** (제출 때는 다음 복습일이 정해지지 않았다) |

- 같은 패키지 안의 연관(`StudyMember.study`, `Question.problemSet`, `MeetingQuestion.meeting`, `AgendaItem.meeting`, `RefreshToken.user`)만 `@ManyToOne`이고, 나머지 `~Id` 필드는 Long이다.

### 3.2 User와 OAuth

| 필드 | 타입 | 규칙 |
| --- | --- | --- |
| id | BIGINT (공통) | 서비스 안에서 쓰는 사용자 번호. 다른 테이블은 모두 이 값을 가리킨다 |
| provider | VARCHAR(20) | enum `GOOGLE`, `NAVER`, `KAKAO`, `DEV`(시드·개발용) |
| providerId | VARCHAR(100) | 제공자가 주는 사용자 고유 번호 (Google `sub`, Naver `response.id`, Kakao `id`). Kakao는 숫자라 문자열로 바꿔 저장 |
| email | VARCHAR(255), NULL 허용 | 제공자가 주면 저장. 로그인 판단에는 쓰지 않음 |
| nickname | VARCHAR(20) | 처음 로그인 때 제공자 프로필 이름으로 채움 |
| createdAt | DATETIME (공통) | 처음 로그인(=가입) 시각 |
| updatedAt | DATETIME (공통) | 마지막으로 바뀐 시각. 로그인할 때도 lastLoginAt이 바뀌므로 갱신됨 |
| lastLoginAt | DATETIME | 로그인할 때마다 갱신 |

- **사용자를 찾는 기준은 (provider, providerId)이다.** 이메일은 기준으로 쓰지 않는다. 제공자에 따라 이메일을 주지 않거나 사용자가 바꿀 수 있기 때문이다.
- 로그인할 때마다 하는 일 (`CustomOAuth2UserService`):
  - (provider, providerId)로 찾아서 없으면 새로 만든다.
  - 있으면 `lastLoginAt`만 갱신하고, email은 제공자가 준 값으로 갱신한다.
  - **nickname은 덮어쓰지 않는다.** 사용자가 바꾼 닉네임이 다음 로그인 때 제공자 이름으로 되돌아가면 안 된다.
- 제공자마다 프로필 응답 모양이 다르다. 변환 클래스(`OAuthAttributes`)에서 제공자별로 꺼내고, 서비스 코드는 (provider, providerId, email, name)만 보게 한다.

| 제공자 | providerId | email | 이름 (닉네임 초기값) |
| --- | --- | --- | --- |
| Google | `sub` | `email` | `name` |
| Naver | `response.id` | `response.email` | `response.nickname` (없으면 `response.name`) |
| Kakao | `id` | `kakao_account.email` | `kakao_account.profile.nickname` |

- 이름 값이 없으면 `사용자1234`처럼 임시 닉네임을 넣는다.
- **같은 이메일이라도 제공자가 다르면 다른 사용자다.** Google로 가입한 사람이 Kakao로 로그인하면 새 계정이 생긴다. 계정 합치기는 MVP에서 하지 않는다 (이메일만 보고 합치면 남의 계정에 들어갈 위험이 있다).
- 토큰에는 **User id만** 담는다. JWT 필터가 이 id를 인증 정보로 넣고, 컨트롤러는 `@AuthenticationPrincipal`로 로그인 사용자 id를 받는다.
- 시드 데이터의 가상 구성원은 `provider = DEV`, `providerId = seed-1`처럼 넣고, `/dev/login`으로만 로그인한다.

### 3.3 기록과 현재 상태

- 기획서 8.1의 "학습 기록과 현재 상태 분리" = Attempt와 ReviewState를 나눈 것.
- 기준 변경 이력은 별도 테이블 없이, 풀이마다의 `criterionSnapshot`과 AgendaItem의 변경 전후로 충분하다 (기획서: 복잡한 버전 관리는 하지 않음).

## 4. ERD

아래 다이어그램은 GitHub와 Notion에서 Mermaid로 그려진다.

```mermaid
erDiagram
    users ||--o{ refresh_token : "가짐"
    users ||--o{ study_member : "참여"
    study ||--o{ study_member : "구성원"
    study ||--o{ problem_set : "보관함"
    users ||--o{ problem_set : "올림"
    problem_set ||--|{ question : "포함"
    study ||--o{ meeting : "진행"
    meeting ||--|{ meeting_question : "학습 범위"
    question ||--o| meeting_question : "범위에 쓰임"
    meeting ||--o{ agenda_item : "안건"
    question ||--o{ agenda_item : "토론 대상"
    users ||--o{ attempt : "풀이"
    question ||--o{ attempt : "풀이 대상"
    users ||--o{ review_state : "복습 상태"
    question ||--o{ review_state : "복습 대상"

    users {
        bigint id PK
        varchar provider "GOOGLE, NAVER, KAKAO, DEV"
        varchar provider_id
        varchar email "NULL 허용"
        varchar nickname
        datetime last_login_at
        datetime created_at
        datetime updated_at
    }
    refresh_token {
        bigint id PK
        bigint user_id FK
        char token_hash UK "SHA-256"
        datetime expires_at
        datetime created_at
        datetime updated_at
    }
    study {
        bigint id PK
        varchar name
        char invite_code UK
        datetime created_at
        datetime updated_at
    }
    study_member {
        bigint id PK
        bigint study_id FK
        bigint user_id FK
        varchar role "LEADER, MEMBER"
        varchar status "ACTIVE, LEFT"
        tinyint active_flag "ACTIVE면 1, LEFT면 NULL"
        datetime created_at
        datetime updated_at
    }
    problem_set {
        bigint id PK
        bigint study_id FK
        bigint uploader_id FK
        varchar title
        boolean in_use "문제가 하나라도 모임 범위에 들어감"
        datetime created_at
        datetime updated_at
    }
    question {
        bigint id PK
        bigint problem_set_id FK
        int order_no
        text content
        text model_answer
        text criterion "현재 O 기준"
        datetime created_at
        datetime updated_at
    }
    meeting {
        bigint id PK
        bigint study_id FK
        varchar title
        date meeting_date
        varchar status "IN_PROGRESS, COMPLETED"
        tinyint in_progress_flag "진행 중이면 1, 완료면 NULL"
        datetime completed_at "NULL 허용"
        bigint version
        datetime created_at
        datetime updated_at
    }
    meeting_question {
        bigint id PK
        bigint meeting_id FK
        bigint question_id FK
        int order_no
        datetime created_at
        datetime updated_at
    }
    agenda_item {
        bigint id PK
        bigint meeting_id FK
        bigint question_id FK
        int snapshot_first_attempts
        decimal snapshot_correct_rate
        int snapshot_confident_wrong
        varchar snapshot_reasons "CONFIDENT_WRONG,SPLIT 처럼 쉼표로"
        text conclusion "NULL 허용"
        text criterion_before "NULL 허용"
        text criterion_after "NULL 허용"
        datetime created_at
        datetime updated_at
    }
    attempt {
        bigint id PK
        bigint user_id FK
        bigint question_id FK
        text answer
        varchar confidence "CONFIDENT, UNSURE"
        text criterion_snapshot "제출 당시 O 기준"
        varchar status "SUBMITTED, GRADED"
        char result "O, X, 채점 전 NULL"
        datetime graded_at "NULL 허용"
        tinyint first_flag "첫 풀이만 1"
        tinyint open_flag "채점 전만 1"
        datetime created_at "제출 시각"
        datetime updated_at
    }
    review_state {
        bigint id PK
        bigint user_id FK
        bigint question_id FK
        int step "0이면 초기화 상태"
        date next_review_date
        boolean last_confident_wrong
        bigint version
        datetime created_at
        datetime updated_at
    }
```

## 5. 고유 제약

동시 요청에도 지켜져야 하는 규칙은 서비스의 확인이 아니라 DB가 막는다.

| 테이블 | 고유 제약 | 막는 것 |
| --- | --- | --- |
| users | (provider, provider_id) | 같은 계정으로 사용자가 두 번 생김. 동시 첫 로그인의 둘째는 먼저 만든 사용자를 다시 찾아 로그인 ([API_SPEC.md §2](API_SPEC.md#2-회원-oauth-로그인)) |
| refresh_token | (token_hash) | |
| study | (invite_code) | |
| study_member | (study_id, user_id) | 같은 스터디에 두 번 가입 |
| study_member | (user_id, active_flag) | **1인 1스터디.** 동시에 두 스터디에 가입 요청이 와도 하나만 성공 → 400 `ALREADY_IN_STUDY` |
| question | (problem_set_id, order_no) | |
| meeting | (study_id, in_progress_flag) | **스터디당 진행 중 모임 하나** → 400 `ACTIVE_MEETING_EXISTS` |
| meeting_question | (question_id) | **같은 문제는 한 모임의 범위에만.** 같은 범위에 두 번 넣는 것과 두 모임이 동시에 고르는 것을 함께 막는다 → 400 `QUESTION_ALREADY_IN_RANGE` |
| meeting_question | (meeting_id, order_no) | 범위 안 순서 중복 |
| agenda_item | (meeting_id, question_id) | 같은 안건 두 번 |
| attempt | (user_id, question_id, first_flag) | 사람당 첫 풀이 하나. 동시 제출의 둘째는 400 `ATTEMPT_IN_PROGRESS` |
| attempt | (user_id, question_id, open_flag) | 채점 안 한 풀이 하나. 동시 제출의 둘째는 400 `ATTEMPT_IN_PROGRESS` |
| review_state | (user_id, question_id) | 같은 풀이를 동시에 처음 채점해도 한 행만. 둘째는 **일반 코드** `CONCURRENT_MODIFICATION`으로 응답 ([API_SPEC.md §0.4](API_SPEC.md#04-오류-응답)) |

- `~_flag` 열은 모두 같은 방법이다: 조건에 맞는 행만 1, 나머지는 NULL. MySQL의 고유 제약은 NULL끼리 겹치는 것을 허용하므로 1인 행만 하나로 제한된다. 상태가 바뀔 때(탈퇴, 모임 완료, 채점) NULL로 바꾼다.

## 6. 조회용 인덱스

고유 제약이 이미 만드는 인덱스는 뺐다.

| 테이블 | 인덱스 | 쓰는 곳 |
| --- | --- | --- |
| review_state | (user_id, next_review_date) | 오늘의 학습 복습 목록 |
| attempt | (question_id, first_flag) | 문제별 첫 풀이 통계, 토론 후보 |
| attempt | (user_id, created_at) | 오늘 풀기 시작한 수 (`doneToday`) |
| problem_set | (study_id) | 보관함 목록 |
| meeting | (study_id, status) | 지난 모임 목록 |

- 기획서 13번의 "인덱스 적용 전후 성능 비교"는 위 인덱스를 대상으로 한다.

## 7. 마이그레이션에서 정한 것

| 항목 | 내용 |
| --- | --- |
| 열 길이 | V1에서 정함: `study.name` VARCHAR(50), `invite_code` CHAR(6), `problem_set.title`·`meeting.title` VARCHAR(100), `token_hash` CHAR(64)(SHA-256 16진수), 상태·종류 값 VARCHAR(20), `snapshot_reasons` VARCHAR(100), `snapshot_correct_rate` DECIMAL(5,4). 바꾸려면 새 마이그레이션을 추가한다 |
