# 개발 환경 설정

기술 스택, 프로젝트 초기 설정, 환경 변수, 실행 방법을 정합니다.
표기(**[확정]**, **[제안]**, **[미결정 10-n]**)는 [API_SPEC.md](API_SPEC.md#표기와-관련-문서)와 같고, 이 문서에서만 하나를 더 씁니다.

| 표기 | 뜻 |
| --- | --- |
| **[초기 설정안]** | 팀 회의에서 정하지 않았지만 프로젝트를 초기화하려면 필요한 값. 초기화 PR 리뷰에서 팀이 확인한다 |

> 애플리케이션 코드와 빌드 파일은 아직 없습니다. §6 실행 방법은 프로젝트 초기화 PR에서 실제로 확인한 뒤 채웁니다.

## 1. 기술 스택

팀 기술 스택 자료 기준입니다. 라이브러리 추가·버전 변경은 팀 협의 대상입니다 ([AGENTS.md §7](../AGENTS.md#7-중요-정책-변경은-팀-협의)).

| 구분 | 기술 | 비고 |
| --- | --- | --- |
| Language | Java 21 | |
| Framework | Spring Boot | 버전은 §3 |
| ORM | Spring Data JPA | |
| Database | MySQL | 버전은 §3 |
| 인증 및 인가 | Spring Security | OAuth 2.0 소셜 로그인 + JWT (**[확정] DEC-001**) |
| API | REST API | [API_SPEC.md](API_SPEC.md) |
| DB 마이그레이션 | Flyway | |
| 테스트 | JUnit, Mockito, Testcontainers | |
| API 문서화 | (비어 있음) | 미정. 후보: SpringDoc OpenAPI, Spring REST Docs |
| 성능 테스트 | k6 | |
| 배포 | Docker Compose | nginx, app, mysql 세 컨테이너 **[제안, 미결정 10-9]** |
| CI/CD | GitHub Actions | |
| 클라우드 | 단일 VM 기반 배포 | |
| 프론트엔드 | React, TypeScript | React는 **[확정] DEC-002** |

12/9 회의에서 정한 것: 로컬 LLM 실행 환경은 팀원 간에 통일하지 않는다.

## 2. 결정 상태 요약

| 항목 | 상태 |
| --- | --- |
| 기술 스택 (§1) | 팀 기술 스택 자료 |
| Flyway로 스키마 관리, Hibernate `ddl-auto=validate` | **[확정]** API 명세 8.6 |
| 시간대 Asia/Seoul (서버, JDBC, 컨테이너) | **[확정]** API 명세 0.1, 8.5 |
| `local` 프로필에서만 `/dev/login` | **[확정]** API 명세 2장 |
| 버전, 빌드 도구, 그룹·아티팩트, 포트, 디렉터리 구조 (§3, §4) | **[초기 설정안]** |
| base package | **[미결정 10-12]** (초기 설정안 `com.recall`) |
| 프론트엔드 연결 방식 (Vite proxy, Nginx) | **[제안, 미결정 10-9]** |
| API 문서화 도구, JWT 라이브러리 | 미정 |

## 3. 초기 설정안

| 항목 | 값 | 상태와 메모 |
| --- | --- | --- |
| Java | 21 | 기술 스택 |
| Spring Boot | 4.1.2 | **[초기 설정안]** Maven Central에 4.1.2와 최신 패치 4.1.3이 모두 있다(2026-12-10 확인). Spring Initializr의 4.1 계열 선택지는 4.1.3뿐이므로, 4.1.2로 하려면 생성 후 플러그인 버전을 바꾼다. 4.1.3 채택 여부는 초기화 PR에서 정한다 |
| 빌드 도구 | Gradle (Kotlin DSL, `build.gradle.kts`) | **[초기 설정안]** |
| MySQL | 8.4 LTS | **[초기 설정안]** 로컬(Docker), Testcontainers, 배포 이미지 모두 같은 버전 |
| Group | `com.recall` | **[초기 설정안]** |
| Artifact | `recall-learning` | **[초기 설정안]** 저장소 이름과 같음 |
| Base package | `com.recall` | **[초기 설정안, 미결정 10-12]** 도메인 패키지는 `com.recall.user`, `com.recall.learning` 등. `com.recall.learning`으로 하면 `com.recall.learning.learning`이 되어 겹친다 |
| Packaging | Jar | **[초기 설정안]** |
| 인코딩 | UTF-8 | **[초기 설정안]** 소스, 리소스, 테스트 출력 |
| 시간대 | Asia/Seoul | **[확정]** `Clock` 빈, `hibernate.jdbc.time_zone`, 컨테이너 `TZ` |
| 백엔드 포트 | 8080 | **[초기 설정안]** API 명세 0.3과 같음 |
| 프론트엔드 포트 | 5173 (Vite 기본) | **[초기 설정안]** |
| 스키마 관리 | Flyway, `spring.jpa.hibernate.ddl-auto=validate` | **[확정]** |

### 3.1 초기 의존성 [초기 설정안]

의존성 추가는 팀 협의 대상이므로 초기화 PR에서 목록을 확인받습니다.

| 의존성 (Initializr id) | 이유 |
| --- | --- |
| Spring Web (`web`) | REST API |
| Spring Security (`security`), OAuth2 Client (`oauth2-client`) | 소셜 로그인, JWT 필터 |
| Spring Data JPA (`data-jpa`), MySQL Driver (`mysql`) | ORM, DB |
| Flyway Migration (`flyway`) | 마이그레이션. MySQL용 Flyway 모듈이 함께 들어가는지 확인 |
| Validation (`validation`) | `@Valid` 요청 검증 |
| Testcontainers (`testcontainers`) | MySQL 통합 테스트 |
| Lombok (`lombok`) | 명세 예시 코드(`BaseEntity`의 `@Getter`)가 사용. 채택 여부 확인 |

정하지 않은 것: JWT 라이브러리(예: JJWT, Spring Security의 Nimbus JOSE), API 문서화 도구, Actuator 사용 여부.

## 4. 저장소 구조 [초기 설정안]

백엔드와 프론트엔드를 한 저장소에 둡니다. 경로는 `.github/labeler.yml`의 영역 라벨 규칙(백엔드 `src/main/**`·`build.gradle*`, 프론트엔드 `frontend/**`)과 맞춘 것입니다.

```
recall-learning/
├─ build.gradle.kts, settings.gradle.kts, gradle/, gradlew   백엔드 (Gradle)
├─ src/main/java/com/recall/...                              백엔드 코드 (ARCHITECTURE.md §2)
├─ src/main/resources/
│   ├─ application.yml                                       공통 설정 (비밀값 없음)
│   ├─ application-local.yml                                 local 프로필
│   └─ db/migration/                                         Flyway (V1__...sql)
├─ src/test/java/...
├─ frontend/                                                 React + TypeScript (Vite)
├─ docs/
└─ .env.example                                              환경 변수 이름만 (값 없음)
```

- 배포 프로필 이름(예: `prod`)과 Docker Compose 파일 위치는 배포 작업에서 정한다.
- Flyway 기본 경로 `classpath:db/migration`을 그대로 쓴다.

## 5. 환경 변수

비밀값은 저장소에 올리지 않고 환경 변수로 받습니다 ([CONVENTIONS.md §7](CONVENTIONS.md#7-민감정보), [AGENTS.md §8](../AGENTS.md#8-민감정보)). 저장소에는 값이 없는 `.env.example`만 둡니다. 이름은 **[초기 설정안]** 이며 초기화 PR에서 확정합니다.

| 변수 | 용도 | 근거 |
| --- | --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | MySQL 접속 | |
| `JWT_SECRET` | HS256 서명 키 | API 명세 0.2 |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google OAuth | API 명세 2장 |
| `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET` | Naver OAuth | API 명세 2장 (우선순위 미결정 10-2) |
| `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET` | Kakao OAuth | API 명세 2장 (우선순위 미결정 10-2) |
| `SPRING_PROFILES_ACTIVE` | `local` 등 | `/dev/login`은 `local`에서만 |
| `TZ` | `Asia/Seoul` (컨테이너) | API 명세 8.5 |

- 토큰 수명(Access 30분, Refresh 14일)은 미결정 10-1이다. 정해지면 설정값으로 둔다.
- 각 OAuth 제공자 콘솔에 돌아오는 주소를 등록해야 한다. 로컬 주소의 포트(8080 / 5173)는 [확인 필요 11-2](API_SPEC.md#11-문서-정리-중-발견한-확인-사항)이다.

## 6. 실행 방법

프로젝트 초기화 PR에서 실제로 실행해 확인한 명령만 적습니다. (아직 없음)

예정된 흐름:

1. MySQL 8.4를 Docker로 띄운다 (Compose 파일은 초기화 작업에서 추가).
2. `.env.example`을 복사해 로컬 값을 채운다. 이 파일은 커밋하지 않는다.
3. `local` 프로필로 백엔드를 실행한다. Flyway가 스키마를 만들고, Hibernate는 `validate`로 확인한다.
4. `frontend/`에서 Vite 개발 서버(5173)를 띄운다. `/api`, `/oauth2`, `/login/oauth2`, `/dev`는 8080으로 proxy한다 (**[제안, 미결정 10-9]**, [API_SPEC.md §0.3](API_SPEC.md#03-프론트엔드-연결)).
5. 테스트: Testcontainers가 MySQL 컨테이너를 띄우므로 Docker가 실행 중이어야 한다.
