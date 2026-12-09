# 아키텍처

패키지 구조, 계층 규칙, 도메인 사이의 의존 방향과 계약을 정합니다.
표기(**[확정]**, **[제안]**, **[미결정 10-n]**, **[확인 필요 11-n]**)는 [API_SPEC.md](API_SPEC.md#표기와-관련-문서)와 같습니다.

| 관련 문서 | 내용 |
| --- | --- |
| [API_SPEC.md](API_SPEC.md) | API 요청·응답, 오류 코드, 미결정 목록(§10) |
| [CODE_CONVENTIONS.md](CODE_CONVENTIONS.md) | 파일명 규칙, 도메인별 파일 목록 |
| [ERD.md](ERD.md) | 엔티티, 테이블, 제약 |
| [DEVELOPMENT_SETUP.md](DEVELOPMENT_SETUP.md) | 기술 스택, 초기 설정 |

## 1. 결정 상태 요약

| 항목 | 상태 | 근거 |
| --- | --- | --- |
| 도메인 패키지마다 4계층(presentation / application / domain / infrastructure) | **[확정]** | 12/9 회의 |
| 각 계층에 두는 것(회의 정의) | **[확정]** | 12/9 회의 (§4) |
| 도메인 패키지 이름(`user`, `problemset`, `study`, `learning`, `meeting`, `global`) | **[확정]** | API 명세 8.1 |
| 계층별 호출 규칙, 다른 도메인은 id로만 참조 | **[확정]** | API 명세 8.1 |
| 의존 방향 `user ◀ study ◀ problemset ◀ learning ◀ meeting` | **[확정]** | API 명세 8.4 |
| 도메인 간 계약의 클래스·메서드 이름 | **[제안]** | API 명세 8.4 ("이름은 담당자끼리 확정") |
| base package 이름 | **[미결정 10-12]** | 12/9 회의 미결정 |
| Entity 방식 (domain Entity와 JPA Entity 분리 여부) | **[미결정 10-11]** | §5 |

## 2. 패키지 구조

```
com.(base)                 base package는 미결정 10-12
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
- base package 후보를 정할 때 주의: 저장소가 `recall-learning`이라 `com.recall.learning`으로 하면 학습 도메인이 `com.recall.learning.learning`이 되어 겹친다. 초기 설정안은 [DEVELOPMENT_SETUP.md §3](DEVELOPMENT_SETUP.md#3-초기-설정안)을 본다.

## 3. 역할별 소유 데이터

담당은 Notion "팀원 및 역할 분담" 3절(도메인 간 책임 범위)을 따릅니다. **스터디와 구성원 관계는 C 담당**입니다.

| 역할 | 패키지 | 소유 데이터 |
| --- | --- | --- |
| A. 회원 및 문제집 관리 | `user`, `problemset` | 회원, 인증·인가 기반, 문제집과 문제 원본 |
| B. 개인 학습 및 복습 엔진 | `learning` | 개인 답변·채점 결과, 풀이 이력, 복습 상태, 토론 결과에 따른 복습 갱신 |
| C. 스터디 그룹 및 모임 관리 | `study`, `meeting` | 스터디·참여 관계, 모임 일정과 학습 범위, 학습 현황 집계, 안건과 토론 결과 |

- `global`: 공통 예외는 A 담당, 나머지는 담당 합의 (API 명세 8.3).
- DB 마이그레이션(Flyway) 담당: C (API 명세 8.6).
- 문제집 보관 관계(`problem_set.study_id`)는 명세 최신본에서 A 관리로 적었으나 확인이 남아 있다. **[확인 필요 11-7]**

## 4. 계층 규칙

### 4.1 12/9 회의에서 정한 계층별 구성 [확정]

| 계층 | 회의에서 정한 구성 |
| --- | --- |
| presentation | Controller |
| application | UseCase, ApplicationService, Request/Response DTO |
| domain | Entity, VO, DomainService, DomainEvent, Repository Interface |
| infrastructure | JPA Entity, Repository Impl, External Client, Mapper |

### 4.2 명세의 구체화

| 계층 | 두는 것 | 부를 수 있는 것 |
| --- | --- | --- |
| presentation | Controller. 요청 검증(`@Valid`), 로그인 사용자 id 꺼내기, Service 호출만 한다 | 같은 도메인의 application |
| application | Service(트랜잭션 경계), 다른 도메인에 제공하는 계약 클래스, `dto/` | 같은 도메인의 domain, **다른 도메인의 application** |
| domain | Entity, enum, 도메인 서비스(계산 규칙), Repository 인터페이스, ErrorCode | 같은 도메인의 domain, `global` |
| infrastructure | Repository 구현, 외부 연동, (방식 2) JPA Entity와 Mapper | 같은 도메인의 domain |

- **다른 도메인은 application 계층으로만 부른다.** 다른 도메인의 Entity, Repository를 직접 쓰지 않는다. 계약은 §6에 적는다.
- **다른 도메인의 Entity는 id(Long)로만 가리킨다.** 같은 도메인 안에서만 `@ManyToOne`을 쓴다. 예: `Question`은 `ProblemSet`을 `@ManyToOne`으로, `Attempt`는 문제를 `questionId`(Long)로 가리킨다. 패키지 사이에 JPA 연관관계가 생기면 한 도메인의 Entity를 바꿀 때 다른 담당자의 코드가 깨지기 때문이다. DB의 외래 키 제약은 그대로 건다 ([ERD.md §4](ERD.md#4-erd)).
- 회의 정의와 명세의 차이 (둘 다 유지하고 결정을 기다립니다):
  - UseCase 인터페이스: 명세는 "구현이 둘 이상일 때만" 두자고 **[제안]** 한다 ([CODE_CONVENTIONS.md §3](CODE_CONVENTIONS.md#3-파일명-규칙), 미결정 10-13).
  - VO, DomainEvent: 회의 정의에는 있지만 명세의 도메인별 파일 목록에는 아직 없다. 필요할 때 domain 계층에 둔다.
  - JPA Entity, Mapper: 회의 정의에는 infrastructure에 있지만, 둘지 여부는 Entity 방식(§5, 미결정 10-11)에 따른다.

## 5. Entity 방식 (미결정 10-11)

12/9 회의에서 domain에는 "Entity", infrastructure에는 "JPA Entity, Mapper"를 두기로 했다. 이것을 그대로 따르는 방식(방식 2)과, domain Entity에 JPA 어노테이션을 바로 붙이는 방식(방식 1)을 모두 적어 둔다. **이 문서는 어느 쪽도 고르지 않는다.** 개발 착수(12/11) 전에 정해야 첫 Entity 코드를 쓸 수 있다.

어느 쪽으로 정해도 presentation, application, 계약(§6), ERD는 바뀌지 않는다. 바뀌는 것은 domain과 infrastructure 안쪽뿐이다.

| 항목 | 방식 1: 합쳐 쓰기 | 방식 2: 나눠 쓰기 (12/9 회의안) |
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
    Optional<CurrentRangeInfo> currentRange(Long studyId);    // 모임 id, 모임일, 현재 범위 문제를 순서대로
    List<Long> previousRangeQuestionIds(Long studyId);        // 이전 범위 문제를 순서대로
    boolean isOpen(Long studyId, Long questionId);            // 현재·이전 범위에 들어간 문제인가
}

// meeting/application/MeetingOpenRangeReader.java (C가 구현)
@Component
class MeetingOpenRangeReader implements OpenRangeReader { ... }
```

- 개발 초반에는 B가 고정된 문제 목록을 돌려주는 **가짜 구현**(테스트용)을 넣고 먼저 개발한다. C의 구현이 완성되면 바뀐다.

기획서 10번이 "개발 초기에 협의"하자고 한 네 가지(학습 범위 제공, 첫 풀이 기록 조회, O 기준 변경, 공동 복습 반영)와 권한 확인을 메서드로 적었다. **클래스와 메서드 이름은 [제안]이며 담당자끼리 확정한다.**

| 계약 | 부르는 쪽 → 제공하는 쪽 | 클래스와 메서드 [제안] |
| --- | --- | --- |
| 권한 확인 | 모두 → study (C) | `StudyAccessReader.requireMember(userId, studyId)`, `requireLeader(userId, studyId)`, `currentStudyId(userId)` |
| 활동 중인 구성원 | learning, meeting → study (C) | `StudyAccessReader.activeMemberIds(studyId)` |
| 문제 읽기 | learning, meeting → problemset (A) | `QuestionReader.getQuestion(questionId)` → `QuestionInfo`, `questionIdsInOrder(problemSetIds)` |
| O 기준 변경 | meeting → problemset (A) | `QuestionWriter.changeCriterion(questionId, newCriterion)` |
| 문제집 사용 표시 | meeting → problemset (A) | `ProblemSetWriter.markInUse(problemSetIds)`, `unmarkInUse(problemSetIds)`. 모임 범위를 정하거나 바꿀 때 ([API_SPEC.md §5](API_SPEC.md#5-모임과-학습-범위-기획서-64-68)) **[확인 필요 11-8]** |
| 학습 범위 제공 | learning → `OpenRangeReader` (구현: meeting, C) | 위 인터페이스 |
| 첫 풀이 통계 | meeting → learning (B) | `LearningStatReader.firstAttemptStats(studyId, questionIds)` → `List<FirstAttemptStatInfo>` 문제별 집계만 |
| 범위 진행 현황 | meeting → learning (B) | `LearningStatReader.completedCountByMember(studyId, questionIds)` → `Map<Long, Integer>` |
| 공동 복습 반영 | meeting → learning (B) | `ReviewScheduleWriter.pullForwardReview(studyId, questionId, LocalDate latest)` → 바꾼 인원 수. 그 문제를 푼 ACTIVE 구성원만 바꾼다 |

- 첫 풀이 기록은 **집계 결과로만** 다른 도메인에 넘긴다. 첫 답변 비교 API도 learning이 직접 제공한다. 사용자와 답을 잇는 데이터가 learning 밖으로 나가지 않으므로, 익명 규칙을 지키고 테스트할 곳이 learning 한 곳이다.
- 공동 복습 반영은 meeting의 모임 완료 트랜잭션 안에서 부른다. `ReviewScheduleWriter`는 자기 트랜잭션을 새로 열지 않는다 (기본 전파 `REQUIRED`). 그래야 일부 구성원에게만 반영되는 일이 없다 (기획서 8.3).
- **문제집 보관 관계** (명세 최신본: A 관리, **[확인 필요 11-7]**): MVP에서 문제집은 올린 스터디 하나에만 속하므로, 별도 테이블 없이 `problem_set.study_id`로 둔다. A는 스터디 id를 숫자로만 저장하고, 구성원 확인만 `StudyAccessReader`(C)로 한다.
  - 별도 테이블(`study_problem_set`, C 관리)로 두면 A↔C 호출이 업로드·보관함 목록·접근 확인 세 곳에서 늘어난다. 한 문제집을 여러 스터디가 쓰게 될 때(기획서 16장 3단계) 그 구조로 옮긴다.
- 문제집이 모임에 쓰였는지는 C가 `ProblemSetWriter`로 `problem_set.in_use`에 표시해 두고, A는 그 열만 본다.

### 6.1 계약에서 빠진 것 [확인 필요]

| 번호 | 내용 |
| --- | --- |
| 11-3 | `GET /api/users/me`는 소속 스터디(`study`)를 내려줘야 하지만, user는 study를 부를 수 없다(user가 가장 왼쪽). API를 조합하는 위치나 역전 인터페이스를 정해야 한다 |
| 11-9 | 닉네임 조회 계약이 없다. study(구성원 목록), problemset(`uploaderNickname`), meeting(학습 현황 `members[].nickname`)이 user의 닉네임을 필요로 한다. 방향상 호출은 가능하므로 `user` 쪽 계약(예: Reader) 이름만 정하면 된다 |

## 7. 공통 규칙

- **오늘 날짜:** `LocalDate.now()`를 직접 부르지 않고 주입받은 `Clock`(Asia/Seoul)을 쓴다. `global/config/ClockConfig`에 빈을 둔다 ([API_SPEC.md §0.1](API_SPEC.md#01-기본)).
- **트랜잭션 경계:** application의 Service. 채점 저장과 복습 일정 갱신, 모임 완료와 공동 복습 반영, 모임 만들기와 `markInUse`는 각각 한 트랜잭션이다.
- **동시성:** 동시 요청에도 지켜야 하는 규칙은 서비스의 확인이 아니라 DB 고유 제약과 낙관적 락으로 막는다 ([ERD.md §5](ERD.md#5-고유-제약)).
- **인증 정보:** JWT 필터가 User id만 인증 정보로 넣고, 컨트롤러는 `@AuthenticationPrincipal`로 받는다. 스터디 역할은 토큰에 넣지 않고 요청마다 `StudyAccessReader`로 확인한다.
