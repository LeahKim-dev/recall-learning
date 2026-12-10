# 아키텍처

패키지 구조, 계층 규칙, 도메인 사이의 의존 방향과 계약을 정합니다.
표기(**[제안]**, **[미결정 10-n]**, **[확인 필요 11-n]**)는 [API_SPEC.md](API_SPEC.md#표기와-관련-문서)와 같습니다. 표기가 없는 내용은 정해진 규칙입니다.

| 관련 문서 | 내용 |
| --- | --- |
| [API_SPEC.md](API_SPEC.md) | API 요청·응답, 오류 코드, 미결정 목록(§10) |
| [CODE_CONVENTIONS.md](CODE_CONVENTIONS.md) | 파일명 규칙, 도메인별 파일 목록 |
| [ERD.md](ERD.md) | 엔티티, 테이블, 제약 |
| [DEVELOPMENT_SETUP.md](DEVELOPMENT_SETUP.md) | 기술 스택, 초기 설정 |

## 1. 정하지 않은 것

표기가 없는 내용은 정해진 규칙입니다. 아래만 아직 정하지 않았습니다.

| 항목 | 상태 |
| --- | --- |
| Entity 방식 (domain Entity와 JPA Entity 분리 여부) | **[미결정 10-11]** §5 |
| 도메인 간 계약의 클래스·메서드 이름 | **[제안]** 담당자끼리 확정 (§6) |
| `GET /api/users/me`의 스터디 정보 조합 위치, 닉네임 조회 계약 | **[확인 필요 11-3, 11-9]** §6.1 |

## 2. 패키지 구조

```
com.recall
├─ global                  공통 설정, 보안 설정, 오류 응답, BaseEntity (계층 나누지 않음)
├─ user         [A]        회원, OAuth 로그인, JWT, Refresh Token
├─ problemset   [A]        문제집, 문제, 현재 O 기준
├─ study        [C]        스터디, 구성원, 권한 확인
├─ learning     [B]        풀이 기록, 현재 복습 상태, 오늘의 학습, 첫 답변 비교, 공동 복습 반영
└─ meeting      [C]        모임, 학습 범위, 진행 현황, 토론 후보, 안건·토론 결과, 모임 완료

각 도메인 패키지
└─ (domain)
    ├─ presentation        Controller
    ├─ application         Service, 다른 도메인에 제공하는 계약, dto/ (Request, Response, Info)
    ├─ domain              Entity, enum, 도메인 서비스, Repository 인터페이스, ErrorCode
    └─ infrastructure      Repository 구현, 외부 연동(OAuth, JWT), (방식 2일 때) JPA Entity와 Mapper
```

- 토론은 따로 패키지를 두지 않고 `meeting`에 둔다. 안건과 토론 결과가 모임에 속하는 데이터이기 때문이다.
- API 명세 1장의 "도메인" 열: 회원 = `user`, 스터디 = `study`, 문제집 = `problemset`, 학습 = `learning`, 모임 = `meeting`.
- base package는 `com.recall`이다. 도메인 패키지는 `com.recall.user`, `com.recall.learning`처럼 쓴다.

## 3. 역할별 소유 데이터

담당은 Notion "팀원 및 역할 분담" 3절(도메인 간 책임 범위)을 따릅니다. **스터디와 구성원 관계는 C 담당**입니다.

| 역할 | 패키지 | 소유 데이터 |
| --- | --- | --- |
| A. 회원 및 문제집 관리 | `user`, `problemset` | 회원, 인증·인가 기반, 문제집과 문제 원본 |
| B. 개인 학습 및 복습 엔진 | `learning` | 개인 답변·채점 결과, 풀이 이력, 복습 상태, 토론 결과에 따른 복습 갱신 |
| C. 스터디 그룹 및 모임 관리 | `study`, `meeting` | 스터디·참여 관계, 모임 일정과 학습 범위, 학습 현황 집계, 안건과 토론 결과 |

- `global`: 공통 예외(`global/error`)와 `SecurityConfig`·JWT 필터는 A, `BaseEntity`·`JpaAuditingConfig`는 C 담당. `ClockConfig`는 초기화 때 만들었다.
- DB 마이그레이션(Flyway) 담당: C (API 명세 8.6).
- 문제집 보관 관계(`problem_set.study_id`)는 A가 관리한다.

## 4. 계층 규칙

| 계층 | 두는 것 | 부를 수 있는 것 |
| --- | --- | --- |
| presentation | Controller. 요청 검증(`@Valid`), 로그인 사용자 id 꺼내기, Service 호출만 한다 | 같은 도메인의 application |
| application | Service(트랜잭션 경계. UseCase 인터페이스는 구현이 둘 이상일 때만 둔다), 다른 도메인에 제공하는 계약 클래스, `dto/`(Request, Response, Info) | 같은 도메인의 domain, **다른 도메인의 application** |
| domain | Entity, VO, enum, 도메인 서비스(계산 규칙), DomainEvent, Repository 인터페이스, ErrorCode. VO와 DomainEvent는 필요할 때 둔다 | 같은 도메인의 domain, `global` |
| infrastructure | Repository 구현, 외부 연동(OAuth, JWT 등), JPA Entity와 Mapper(방식 2일 때만, §5) | 같은 도메인의 domain |

- **다른 도메인은 application 계층으로만 부른다.** 다른 도메인의 Entity, Repository를 직접 쓰지 않는다. 계약은 §6에 적는다.
- **다른 도메인의 Entity는 id(Long)로만 가리킨다.** 같은 도메인 안에서만 `@ManyToOne`을 쓴다. 예: `Question`은 `ProblemSet`을 `@ManyToOne`으로, `Attempt`는 문제를 `questionId`(Long)로 가리킨다. 패키지 사이에 JPA 연관관계가 생기면 한 도메인의 Entity를 바꿀 때 다른 담당자의 코드가 깨지기 때문이다. DB의 외래 키 제약은 그대로 건다 ([ERD.md §4](ERD.md#4-erd)).
- 파일 이름은 [CODE_CONVENTIONS.md §3](CODE_CONVENTIONS.md#3-파일명-규칙)을 따른다.

## 5. Entity 방식 (미결정 10-11)

계층 구성(§4)은 domain에 Entity, infrastructure에 JPA Entity와 Mapper를 둔다. 이것을 그대로 따르는 방식(방식 2)과, domain Entity에 JPA 어노테이션을 바로 붙이는 방식(방식 1)을 모두 적어 둔다. **이 문서는 어느 쪽도 고르지 않는다.** 개발 착수(12/11) 전에 정해야 첫 Entity 코드를 쓸 수 있다.

어느 쪽으로 정해도 presentation, application, 계약(§6), ERD는 바뀌지 않는다. 바뀌는 것은 domain과 infrastructure 안쪽뿐이다.

| 항목 | 방식 1: 합쳐 쓰기 | 방식 2: 나눠 쓰기 (계층 구성 그대로) |
| --- | --- | --- |
| domain의 Entity | JPA 어노테이션이 붙은 클래스 (`@Entity`) | JPA를 모르는 순수 자바 클래스 |
| infrastructure | `{Entity}JpaRepository` 하나 | `{Entity}JpaEntity`, `{Entity}Mapper`, `{Entity}JpaRepository`, `{Entity}RepositoryImpl` |
| 엔티티 하나당 파일 (Repository 포함) | 3개 (Entity, Repository, JpaRepository) | 6개 (Entity, Repository, JpaEntity, Mapper, JpaRepository, RepositoryImpl) |
| 상태 변경 저장 | 트랜잭션 안에서 Entity 값을 바꾸면 끝날 때 자동 반영 (변경 감지) | 도메인 객체를 바꾼 뒤 `repository.save()`를 **반드시** 불러야 함. Mapper가 JpaEntity로 옮긴다 |
| 같은 패키지 안 연관관계 | Entity에 `@ManyToOne` | JpaEntity에만 `@ManyToOne`. 도메인 객체는 id나 하위 객체 목록으로 들고, Mapper가 이어 준다 |
| 낙관적 락 (`version`) | `@Version` 필드 그대로 | 도메인 객체에도 `version`을 두고 Mapper가 주고받아야 함. 빠뜨리면 락이 동작하지 않는다 |
| `BaseEntity` ([ERD.md §2](ERD.md#2-공통-필드)) | Entity가 상속 | JpaEntity가 상속. 도메인 객체에는 필요한 시각만 따로 둔다 |
| 좋은 점 | 코드가 적고 Spring Data, 변경 감지를 그대로 쓴다 | 도메인 규칙을 DB 없이 단위 테스트하기 쉽다. JPA 설정이 도메인 코드에 섞이지 않는다 |
| 걸리는 점 | 도메인 코드가 JPA에 묶인다 | 엔티티 11개 × 클래스 3개(도메인, JpaEntity, Mapper)가 늘고, 변환 누락이 새 버그가 된다 (8일 일정) |

방식 1

```java
// study/domain/Study.java
@Entity
public class Study extends BaseEntity { ... }

// study/domain/StudyRepository.java
public interface StudyRepository {
    Study save(Study study);
    Optional<Study> findById(Long id);
    Optional<Study> findByInviteCode(String inviteCode);
}

// study/infrastructure/StudyJpaRepository.java
// domain의 인터페이스를 함께 상속하면 구현 클래스를 따로 쓰지 않아도 Spring Data가 만든다
interface StudyJpaRepository extends JpaRepository<Study, Long>, StudyRepository {
}
```

방식 2

```java
// study/domain/Study.java  (JPA 어노테이션 없음)
public class Study { private Long id; private String name; private String inviteCode; ... }

// study/domain/StudyRepository.java  (방식 1과 같음)
public interface StudyRepository { ... }

// study/infrastructure/StudyJpaEntity.java
@Entity @Table(name = "study")
class StudyJpaEntity extends BaseEntity { ... }

// study/infrastructure/StudyMapper.java
class StudyMapper {
    static Study toDomain(StudyJpaEntity e) { ... }
    static StudyJpaEntity toJpaEntity(Study s) { ... }
}

// study/infrastructure/StudyJpaRepository.java
interface StudyJpaRepository extends JpaRepository<StudyJpaEntity, Long> {
    Optional<StudyJpaEntity> findByInviteCode(String inviteCode);
}

// study/infrastructure/StudyRepositoryImpl.java
@Repository
class StudyRepositoryImpl implements StudyRepository {
    private final StudyJpaRepository jpa;
    public Study save(Study s) { return StudyMapper.toDomain(jpa.save(StudyMapper.toJpaEntity(s))); }
    ...
}
```

## 6. 의존 방향과 도메인 간 계약

```
user ◀── study ◀── problemset ◀── learning ◀── meeting
```

- **오른쪽은 왼쪽을 불러도 되지만, 왼쪽은 오른쪽을 부르지 않는다.** 순환을 막기 위해서다.
- 학습은 오늘의 학습을 만들 때 "열린 범위"가 필요하지만 meeting을 직접 부르지 않는다. learning의 application에 `OpenRangeReader` **인터페이스만** 두고, 구현은 meeting이 한다 (의존성 역전).

```java
// learning/application/OpenRangeReader.java (B가 정의)
public interface OpenRangeReader {
    Optional<CurrentRangeInfo> currentRange(Long studyId);                     // 진행 중인 모임과 범위 문제(범위 순서)
    List<PreviousRangeQuestionInfo> previousRangeQuestions(Long studyId);      // 이전 범위 문제(범위 순서)와 그 모임
    boolean isOpen(Long studyId, Long questionId);                             // 현재·이전 범위에 들어간 문제인가
}

// learning/application/dto
public record CurrentRangeInfo(Long meetingId, String meetingTitle, LocalDate meetingDate, List<Long> questionIds) {}
public record PreviousRangeQuestionInfo(Long questionId, Long meetingId, String meetingTitle) {}

// meeting/application/MeetingOpenRangeReader.java (C가 구현)
@Component
class MeetingOpenRangeReader implements OpenRangeReader { ... }
```

- 개발 초반에는 B가 고정된 문제 목록을 돌려주는 **가짜 구현**(테스트용)을 넣고 먼저 개발한다. C의 구현이 완성되면 바뀐다.

- `meetingTitle`은 오늘의 학습 응답의 `meeting.title`과 `carryOver.items[].meetingTitle`에 쓴다 ([API_SPEC.md §6](API_SPEC.md#6-개인-학습-기획서-65-66-67)).

기획서 10번이 "개발 초기에 협의"하자고 한 네 가지(학습 범위 제공, 첫 풀이 기록 조회, O 기준 변경, 공동 복습 반영)와 권한 확인을 메서드로 적었다. 아래 계약의 메서드·반환 필드·동작 규칙은 팀에서 정했다. A(problemset) 계약은 A가 이 내용을 반영한 PR 리뷰에서 확인한다.

모든 계약의 공통 규칙:

- 계약 인터페이스는 **제공하는 쪽**의 application에, 넘기는 값(`~Info`)은 그 application/dto에 `record`로 둔다. `OpenRangeReader`만 예외로 learning에 두고 meeting이 구현한다.
- 권한 확인은 **부르는 쪽** Service가 먼저 한다. 계약은 권한을 다시 확인하지 않는다.
- 결과가 없으면 예외 대신 `Optional.empty()` 또는 빈 목록을 돌려준다. 예외를 던지는 것은 `StudyAccessReader`의 `require~` 메서드뿐이다.
- 계약은 새 트랜잭션을 열지 않는다 (기본 전파 `REQUIRED`). 부르는 쪽의 트랜잭션에 참여한다.
- `QuestionInfo.studyId`는 그 문제가 속한 문제집의 스터디다(`problem_set.study_id`). 부르는 쪽은 이 값으로 다른 스터디의 문제가 섞이지 않았는지 확인한다 (예: 모임 범위 지정과 남은 문제 조회, [API_SPEC.md §5](API_SPEC.md#5-모임과-학습-범위-기획서-64-68)).
- `getQuestions`는 없는 id를 예외 없이 결과에서 뺀다. 부르는 쪽은 돌려받은 개수가 요청보다 적으면 없는 문제가 섞였다고 판단한다 (모임 범위 지정에서는 404 `NOT_FOUND`).

```java
// problemset/application/dto (A)
public record QuestionInfo(Long questionId, Long studyId, Long problemSetId, String problemSetTitle,
                           int orderNo, String content, String modelAnswer, String criterion) {}

// learning/application/dto (B)
public record FirstAttemptStatInfo(Long questionId, int firstAttempts, int oCount, int xCount, int confidentWrong) {}
```

| 계약 | 부르는 쪽 → 제공하는 쪽 | 클래스와 메서드 |
| --- | --- | --- |
| 권한 확인 | 모두 → study (C) | `StudyAccessReader.requireMember(userId, studyId)`, `requireLeader(userId, studyId)`: 아니면 403 `NOT_STUDY_MEMBER`·`NOT_STUDY_LEADER`. `currentStudyId(userId)` → `Optional<Long>` |
| 활동 중인 구성원 | learning, meeting → study (C) | `StudyAccessReader.activeMemberIds(studyId)` → `List<Long>` |
| 문제 읽기 | learning, meeting → problemset (A) | `QuestionReader.getQuestion(questionId)` → `Optional<QuestionInfo>`, `getQuestions(questionIds)` → `List<QuestionInfo>`(요청 순서, 없는 id는 빠짐. 여러 문제를 한 번에: 오늘의 학습, 토론 후보, 모임 범위 지정의 스터디 확인과 문제집 사용 표시), `questionsOf(problemSetId)` → `List<QuestionInfo>`(문제집 안 순서, 없는 문제집이면 빈 목록: 범위로 고를 수 있는 남은 문제) |
| O 기준 변경 | meeting → problemset (A) | `QuestionWriter.changeCriterion(questionId, newCriterion)` |
| 문제집 사용 표시 | meeting → problemset (A) | `ProblemSetWriter.markInUse(problemSetIds)`, `unmarkInUse(problemSetIds)`. 모임 범위를 정하거나 바꾸거나 모임을 취소할 때. 범위는 문제 단위이므로 범위에 든 문제의 문제집을 켜고, 그 문제집의 문제가 어느 범위에도 남지 않았을 때만 끈다 ([API_SPEC.md §5](API_SPEC.md#5-모임과-학습-범위-기획서-64-68)) |
| 학습 범위 제공 | learning → `OpenRangeReader` (구현: meeting, C) | 위 인터페이스 |
| 첫 풀이 통계 | meeting → learning (B) | `LearningStatReader.firstAttemptStats(studyId, questionIds)` → `List<FirstAttemptStatInfo>`(`questionIds` 순서, 푼 사람이 없어도 0으로 포함). 문제별 집계만 주고, 정답률과 후보 사유는 meeting이 계산한다 |
| 범위 진행 현황 | meeting → learning (B) | `LearningStatReader.completedCountByMember(studyId, questionIds)` → `Map<Long, Integer>`(userId → 첫 풀이 채점 완료 수). ACTIVE 구성원은 0이어도 모두 포함 |
| 공동 복습 반영 | meeting → learning (B) | `ReviewScheduleWriter.pullForwardReview(studyId, questionId, LocalDate latest)` → 바꾼 인원 수. 그 문제의 복습 상태가 있는 ACTIVE 구성원만 다음 복습일을 `min(기존, latest)`로 바꾸고 단계는 유지한다 |

- `LearningStatReader`의 통계는 **ACTIVE 구성원의 기록만** 센다. 탈퇴한 사람의 기록이 토론 후보 계산에 남지 않게 하기 위해서다.
- 첫 풀이 기록은 **집계 결과로만** 다른 도메인에 넘긴다. 첫 답변 비교 API도 learning이 직접 제공한다. 사용자와 답을 잇는 데이터가 learning 밖으로 나가지 않으므로, 익명 규칙을 지키고 테스트할 곳이 learning 한 곳이다.
- 공동 복습 반영은 meeting의 모임 완료 트랜잭션 안에서 부른다. `ReviewScheduleWriter`는 자기 트랜잭션을 새로 열지 않는다 (기본 전파 `REQUIRED`). 그래야 일부 구성원에게만 반영되는 일이 없다 (기획서 8.3).
- **문제집 보관 관계** (A 관리): MVP에서 문제집은 올린 스터디 하나에만 속하므로, 별도 테이블 없이 `problem_set.study_id`로 둔다. A는 스터디 id를 숫자로만 저장하고, 구성원 확인만 `StudyAccessReader`(C)로 한다.
  - 별도 테이블(`study_problem_set`, C 관리)로 두면 A↔C 호출이 업로드·보관함 목록·접근 확인 세 곳에서 늘어난다. 한 문제집을 여러 스터디가 쓰게 될 때(기획서 16장 3단계) 그 구조로 옮긴다.
- 문제집의 문제가 모임 범위에 들어갔는지는 C가 `ProblemSetWriter`로 `problem_set.in_use`에 표시해 두고, A는 그 열만 본다. 어느 문제가 어느 범위에 들었는지는 C의 `meeting_question`에만 있다.

### 6.1 계약에서 빠진 것 [확인 필요]

| 번호 | 내용 |
| --- | --- |
| 11-3 | `GET /api/users/me`는 소속 스터디(`study`)를 내려줘야 하지만, user는 study를 부를 수 없다(user가 가장 왼쪽). API를 조합하는 위치나 역전 인터페이스를 정해야 한다 |
| 11-9 | 닉네임 조회 계약이 없다. study(구성원 목록), problemset(`uploaderNickname`), meeting(학습 현황 `members[].nickname`)이 user의 닉네임을 필요로 한다. 방향상 호출은 가능하므로 `user` 쪽 계약(예: Reader) 이름만 정하면 된다 |

## 7. 공통 규칙

- **오늘 날짜:** `LocalDate.now()`를 직접 부르지 않고 주입받은 `Clock`(Asia/Seoul)을 쓴다. `global/config/ClockConfig`에 빈을 둔다 ([API_SPEC.md §0.1](API_SPEC.md#01-기본)).
- **트랜잭션 경계:** application의 Service. 채점 저장과 복습 일정 갱신, 모임 완료와 공동 복습 반영, 모임 만들기와 `markInUse`, 모임 범위 변경·취소와 `unmarkInUse`는 각각 한 트랜잭션이다.
- **동시성:** 동시 요청에도 지켜야 하는 규칙은 서비스의 확인이 아니라 DB 고유 제약과 낙관적 락으로 막는다 ([ERD.md §5](ERD.md#5-고유-제약)).
- **인증 정보:** JWT 필터가 User id만 인증 정보로 넣고, 컨트롤러는 `@AuthenticationPrincipal`로 받는다. 스터디 역할은 토큰에 넣지 않고 요청마다 `StudyAccessReader`로 확인한다.
