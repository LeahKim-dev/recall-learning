# API 명세

복습과 스터디 모임을 연결하는 인출 학습 서비스의 REST API 명세입니다.

## 표기와 관련 문서

| 표기 | 뜻 |
| --- | --- |
| **[확정]** | 팀 결정(DEC-00x, 12/9 회의)이거나, 명세에서 제안·미정 표시 없이 정한 설계 |
| **[제안]** | 명세가 제안으로 표시한 값이나 방식. 회의에서 확정해야 함 |
| **[미결정 10-n]** | 아래 [§10 정할 것](#10-정할-것)의 n번 항목 |
| **[확인 필요 11-n]** | 문서 정리 중 발견한 불일치·누락. [§11](#11-문서-정리-중-발견한-확인-사항) 참고 |

- 원본: 팀 API 명세 최신본. 원본의 8장(도메인 구조와 데이터)은 아래 문서로 나눠 옮겼습니다. 원본의 절 번호(예: 8.4, 8.6)는 [§8 대응표](#8-도메인-구조와-데이터-다른-문서로-이동)로 찾을 수 있습니다.
  - 패키지 구조, 계층 규칙, 의존 방향, 도메인 간 계약: [ARCHITECTURE.md](ARCHITECTURE.md)
  - 파일명 규칙, 도메인별 파일: [CODE_CONVENTIONS.md](CODE_CONVENTIONS.md)
  - 엔티티, ERD, 고유 제약, 인덱스: [ERD.md](ERD.md)
  - 기술 스택, 실행 환경: [DEVELOPMENT_SETUP.md](DEVELOPMENT_SETUP.md)
- "기획서 n.n"은 Notion의 서비스 기획서 절 번호입니다.
- 역할은 A(회원·문제집), B(개인 학습·복습), C(스터디·모임)로 적습니다. 담당자는 Notion "팀원 및 역할 분담"을 따릅니다.

## 0. 공통 규칙

### 0.1 기본

| 항목 | 규칙 |
| --- | --- |
| 형식 | REST, JSON (`Content-Type: application/json`) |
| 경로 | `/api/...` |
| 인증 | **[확정] DEC-001** OAuth 2.0 소셜 로그인 + **JWT**. 로그인에 성공하면 서버가 토큰을 발급하고, 이후 요청은 `Authorization: Bearer {accessToken}` 헤더로 인증한다. 서버는 세션을 쓰지 않는다 (STATELESS). `/api/**`는 `/api/auth/refresh`를 빼고 모두 로그인 필요 |
| 날짜 | 날짜는 `2026-12-16`, 시각은 `2026-12-16T21:30:00+09:00`. 하루의 기준은 한국 시간 자정 |
| 오늘 | 서버 코드는 `LocalDate.now()`를 직접 부르지 않고, 주입받은 `Clock`(Asia/Seoul)으로 오늘을 구한다. 테스트는 고정된 `Clock`을 넣어 자정 전후, 남은 일수 0 같은 경우를 확인한다 (기획서 14.3 날짜 제어 테스트) |
| 남은 일수 | `daysLeft` = 모임일 − 오늘. **오늘은 포함, 모임 당일은 제외**한다. 예: 12/13에 12/16 모임이면 13·14·15일로 3. 0 이하이면 모임 당일이거나 지난 것 |
| 식별자 | 숫자 id |
| 성공 응답 | 데이터를 그대로 돌려준다 (감싸는 객체 없음) |
| 목록 | MVP에서는 페이지 나누기 없음 (스터디 규모가 작음) |

### 0.2 토큰

| 토큰 | 담는 곳 (10-10) | 수명 (10-1) | 쓰임 |
| --- | --- | --- | --- |
| Access Token (JWT) | 응답 본문 → 프론트엔드 **메모리** | 30분 | 모든 API 요청의 `Authorization` 헤더 |
| Refresh Token | **HttpOnly 쿠키** (`Path=/api/auth`, `SameSite=Lax`, 배포 시 `Secure`) | 14일 | Access Token이 만료되면 새로 받기 |

- **Access Token 내용:** `sub`(User id), `iat`, `exp`만 담는다. 닉네임이나 스터디 역할은 넣지 않는다. 스터디 역할은 바뀔 수 있으므로 요청마다 DB에서 확인한다.
- **서명:** HS256. 비밀키는 환경 변수로 받고 저장소에 올리지 않는다.
- **Refresh Token 저장:** DB의 `refresh_token` 테이블에 **해시값**으로 저장한다 ([ERD.md §3](ERD.md#3-엔티티)). 로그아웃하면 지운다. Redis는 쓰지 않는다 (기획서 11번).
- **왜 이렇게 나누나:**
  - Access Token을 `localStorage`에 두면 XSS로 탈취될 수 있다. 메모리에 두면 새로고침 때 사라지지만, 쿠키의 Refresh Token으로 바로 다시 받으면 된다.
  - Refresh Token은 자바스크립트가 읽을 수 없는 HttpOnly 쿠키에 둔다. 이 쿠키는 `/api/auth` 경로에만 붙어 다닌다.
- **CSRF:** 일반 API는 쿠키가 아니라 헤더로 인증하므로 CSRF 대상이 아니다. 쿠키를 쓰는 `/api/auth/refresh`, `/api/auth/logout`은 `SameSite=Lax`와 CORS 허용 주소 제한으로 막는다. Spring Security의 CSRF 기능은 끈다.
- **CORS:** 아래 0.3처럼 같은 주소로 묶으면 필요 없다. 다른 주소로 띄울 때만 프론트엔드 주소를 허용하고 `allowCredentials(true)`를 켠다.

### 0.3 프론트엔드 연결

- **[확정] DEC-002** React 사용.
- 아래 연결 방식(Vite 개발 서버 proxy, 배포 시 Nginx)을 쓴다 (10-9).

**원칙: 브라우저가 보기에 React와 API가 같은 주소에 있게 한다.** 그러면 CORS 설정이 필요 없고, Refresh Token 쿠키도 `SameSite=Lax` 그대로 붙는다.

| 환경 | 브라우저가 여는 주소 | 묶는 방법 |
| --- | --- | --- |
| 개발 | `http://localhost:5173` (Vite) | Vite 개발 서버의 proxy로 `/api`, `/oauth2`, `/login/oauth2`, `/dev`를 `http://localhost:8080`으로 넘긴다 |
| 배포 | `https://(서비스 주소)` | Nginx가 `/`는 React 빌드 결과(정적 파일), `/api`·`/oauth2`·`/login/oauth2`는 Spring으로 넘긴다. Docker Compose에 nginx, app, mysql 세 컨테이너 |

```js
// vite.config.js (개발)
server: {
  proxy: {
    '/api': 'http://localhost:8080',
    '/oauth2': 'http://localhost:8080',
    '/login/oauth2': 'http://localhost:8080',
    '/dev': 'http://localhost:8080',
  },
},
```

- **`/oauth2`, `/login/oauth2`를 proxy에 빼먹으면 로그인이 안 된다.** 로그인 버튼은 `<a href="/oauth2/authorization/google">`처럼 **페이지 이동**으로 연다 (`fetch`로 부르지 않음).
- 제공자 콘솔에 등록하는 돌아오는 주소는 브라우저가 보는 주소 기준이다: 개발 `http://localhost:5173/login/oauth2/code/{provider}`, 배포 `https://(서비스 주소)/login/oauth2/code/{provider}`. Spring에 `server.forward-headers-strategy=framework`를 켜서 proxy 뒤에서도 이 주소를 올바르게 만들게 한다.
- 로그인 성공 후 Spring은 React의 `/login/success` 화면으로 보낸다 (10-1). 이 화면이 `POST /api/auth/refresh`를 불러 Access Token을 받는다.
- **공통 API 호출 모듈** (axios 인스턴스 하나):
  - Access Token을 메모리(React 상태 또는 모듈 변수)에 두고 요청마다 `Authorization` 헤더를 붙인다.
  - 응답이 401 `TOKEN_EXPIRED`이면 `/api/auth/refresh`를 부르고 원래 요청을 **한 번만** 다시 보낸다. 여러 요청이 동시에 만료되면 갱신 요청은 하나만 보내고 나머지는 기다리게 한다.
  - 그 밖의 401이면 로그인 화면으로 보낸다.
  - 앱이 처음 열릴 때(새로고침 포함) `/api/auth/refresh`를 먼저 부른다.

### 0.4 오류 응답

```json
{
  "code": "NOT_STUDY_LEADER",
  "message": "스터디장만 할 수 있습니다.",
  "details": []
}
```

- **비즈니스 규칙 위반**(예: 학습이 시작된 범위를 바꾸려 함)과 **저장된 현재 상태와 맞지 않는 요청**(예: 이미 채점한 풀이를 다시 채점)은 400으로 응답한다. 409는 쓰지 않는다.
- 400은 요청 형식 오류(`VALIDATION_ERROR`, `INVALID_PROBLEM_SET`)와 비즈니스 규칙 위반을 함께 가리킨다. 클라이언트는 HTTP 상태가 아니라 `code`로 무엇이 잘못됐는지 구분한다.
- 동시 요청 때문에 DB 고유 제약 위반이 나면 그 규칙의 `code`(400)로 바꿔 응답한다 ([ERD.md §5](ERD.md#5-고유-제약)). 단 `users (provider, provider_id)`는 예외로, 코드로 응답하지 않고 사용자를 다시 조회해 로그인을 이어 간다 ([§2](#2-회원-oauth-로그인)).
- 낙관적 락 충돌(`Meeting.version`, `ReviewState.version`)과, [ERD.md §5](ERD.md#5-고유-제약) 표에 **일반 코드**로 적은 제약(지금은 `uk_review_state_user_id_question_id` 하나. 같은 풀이를 동시에 처음 채점할 때)의 위반은 **일반 코드 하나**(400)로 응답한다. 다시 시도하면 풀리는 동시성 충돌에만 쓴다. `message`는 "다른 요청이 먼저 처리되었습니다. 다시 시도해 주세요"라는 뜻을 드러낸다. 코드는 `CONCURRENT_MODIFICATION`이고 `global/error`의 공통 오류 코드에 둔다.
- ERD §5 표에 응답이 적힌 제약만 위반을 응답 코드로 바꾼다. 그 밖의 DB 오류(외래 키, `NOT NULL` 위반 등)는 코드 버그이므로 일반 코드로 감추지 않고 500으로 둔다.
- 낙관적 락 예외는 커밋 시점에 나오므로 서버가 다시 읽어 다른 `code`로 바꾸지 않는다. 클라이언트가 다시 시도하면 서비스의 상태 검사가 맞는 `code`(`MEETING_COMPLETED`, `ALREADY_GRADED` 등)를 낸다.
- 같은 요청이 다시 와서 나가는 `ALREADY_GRADED`, `ATTEMPT_IN_PROGRESS`는 `message`에 이미 처리된 요청이라는 뜻을 드러낸다. 예: "이미 채점한 풀이입니다.", "채점하지 않은 풀이가 이미 있습니다." (문구는 B가 정한다)

| HTTP | code | 언제 |
| --- | --- | --- |
| 400 | VALIDATION_ERROR | 요청 값이 잘못됨. `details`에 항목별 이유 |
| 400 | INVALID_PROBLEM_SET | 문제집 JSON 검증 실패. `details`에 몇 번째 문제의 어느 항목인지 |
| 400 | ALREADY_IN_STUDY | 이미 스터디에 속해 있음 (MVP는 1인 1스터디) |
| 400 | ACTIVE_MEETING_EXISTS | 진행 중인 모임이 이미 있음 |
| 400 | LEARNING_STARTED | 학습이 시작된 범위를 바꾸려 함 |
| 400 | PROBLEM_SET_IN_USE | 학습 범위에 쓰인 문제집을 지우려 함 |
| 400 | QUESTION_ALREADY_IN_RANGE | 이미 다른 모임의 범위에 들어간 문제를 범위로 고름. `details`에 문제 id |
| 400 | ATTEMPT_IN_PROGRESS | 채점을 끝내지 않은 풀이가 있음. `details`에 attemptId |
| 400 | ALREADY_GRADED | 이미 채점한 풀이 |
| 400 | MEETING_COMPLETED | 이미 완료된 모임 |
| 400 | AGENDA_NOT_CONFIRMED | 안건을 확정하지 않고 모임을 완료하려 함 |
| 400 | CONCURRENT_MODIFICATION | 다른 요청이 먼저 처리됨(낙관적 락 충돌, 일반 코드로 적은 고유 제약 위반). 다시 시도하면 풀린다 |
| 401 | UNAUTHENTICATED | 토큰이 없음 |
| 401 | TOKEN_EXPIRED | Access Token 만료. 화면은 `/api/auth/refresh`를 부른 뒤 다시 요청 |
| 401 | INVALID_TOKEN | 서명이 틀리거나 형식이 잘못된 토큰 |
| 401 | INVALID_REFRESH_TOKEN | Refresh Token이 없거나, 만료되었거나, DB에 없음. 다시 로그인 |
| 403 | NOT_STUDY_MEMBER | 다른 스터디의 자료에 접근 |
| 403 | NOT_STUDY_LEADER | 스터디장 권한이 필요한 작업 |
| 403 | NOT_UPLOADER | 올린 사람만 할 수 있는 작업 |
| 403 | QUESTION_NOT_OPEN | 아직 학습 범위에 들어가지 않은 문제 |
| 403 | OWN_GRADING_REQUIRED | 자기 채점을 끝내기 전에 남의 답을 보려 함 |
| 404 | NOT_FOUND | 없는 대상 |
| 404 | INVALID_INVITE_CODE | 초대 코드가 틀림 |
| 405 | METHOD_NOT_ALLOWED | 경로가 지원하지 않는 HTTP 메서드. `Allow` 헤더에 지원하는 메서드 |
| 415 | UNSUPPORTED_MEDIA_TYPE | 지원하지 않는 `Content-Type` (예: JSON 본문을 `text/plain`으로 보냄) |
| 500 | INTERNAL_ERROR | 처리하지 못한 서버 오류(DB 오류 포함). 예외 내용은 응답에 넣지 않고 서버 로그에만 남긴다 |

코드 문자열과 Java enum 상수 이름은 같게 둡니다 ([CODE_CONVENTIONS.md §4](CODE_CONVENTIONS.md#4-dto와-오류-코드)).

## 1. 전체 목록

"도메인" 열은 패키지를 뜻합니다: 회원 = `user`, 스터디 = `study`, 문제집 = `problemset`, 학습 = `learning`, 모임 = `meeting`. 토론은 `meeting`에 둡니다.

| 도메인 | 메서드 | 경로 | 하는 일 | 권한 | 우선순위 |
| --- | --- | --- | --- | --- | --- |
| 회원 | GET | /oauth2/authorization/{provider} | 소셜 로그인 시작 (Spring Security 기본 제공) | 누구나 | P0 |
| 회원 | GET | /login/oauth2/code/{provider} | 제공자에서 돌아오는 주소 (Spring Security 기본 제공) | 누구나 | P0 |
| 회원 | POST | /api/auth/refresh | Access Token 다시 받기 | Refresh Token 쿠키 | P0 |
| 회원 | POST | /api/auth/logout | 로그아웃 (Refresh Token 폐기) | 로그인 | P0 |
| 회원 | GET | /api/users/me | 내 정보와 소속 스터디 | 로그인 | P0 |
| 회원 | PATCH | /api/users/me | 닉네임 바꾸기 | 로그인 | P1 |
| 회원 | POST | /dev/login | 개발·시연용 로그인 (local 프로필에서만) | 개발 환경 | P0 |
| 스터디 | POST | /api/studies | 스터디 만들기 | 로그인, 스터디 없음 | P0 |
| 스터디 | POST | /api/studies/join | 초대 코드로 가입 | 로그인, 스터디 없음 | P0 |
| 스터디 | GET | /api/studies/{studyId} | 스터디 정보와 구성원 | 구성원 | P0 |
| 스터디 | POST | /api/studies/{studyId}/invite-code | 초대 코드 재발급 | 스터디장 | P1 |
| 스터디 | DELETE | /api/studies/{studyId}/members/me | 스터디 탈퇴 | 구성원 | P1 |
| 문제집 | GET | /api/guides/problem-set | 프롬프트와 JSON 형식 안내 | 로그인 | P0 |
| 문제집 | POST | /api/studies/{studyId}/problem-sets | 문제집 업로드 | 구성원 | P0 |
| 문제집 | GET | /api/studies/{studyId}/problem-sets | 보관함 목록 | 구성원 | P0 |
| 문제집 | GET | /api/problem-sets/{setId} | 문제집 상세 | 구성원 | P0 |
| 문제집 | DELETE | /api/problem-sets/{setId} | 문제집 삭제 (범위에 쓰이기 전만) | 올린 사람 | P0 |
| 모임 | GET | /api/studies/{studyId}/meetings/range-options | 범위로 고를 수 있는 남은 문제 | 구성원 | P0 |
| 모임 | POST | /api/studies/{studyId}/meetings | 모임과 학습 범위 지정 | 스터디장 | P0 |
| 모임 | GET | /api/studies/{studyId}/meetings/current | 진행 중인 모임 | 구성원 | P0 |
| 모임 | PATCH | /api/meetings/{meetingId} | 모임 날짜·범위 변경 | 스터디장 | P0 |
| 모임 | GET | /api/meetings/{meetingId}/progress | 학습 현황 | 구성원 | P0 |
| 모임 | GET | /api/studies/{studyId}/meetings | 지난 모임 목록 | 구성원 | P1 |
| 모임 | GET | /api/meetings/{meetingId} | 모임 상세 (안건, 결과) | 구성원 | P1 |
| 모임 | DELETE | /api/meetings/{meetingId} | 모임 취소 (학습 시작 전만) | 스터디장 | P1 |
| 학습 | GET | /api/learning/today | 오늘의 학습 | 구성원 | P0 |
| 학습 | GET | /api/learning/questions/{questionId} | 풀 문제 보기 (정답 없음) | 구성원, 열린 문제 | P0 |
| 학습 | POST | /api/learning/questions/{questionId}/attempts | 답안과 확신도 제출 | 구성원, 열린 문제 | P0 |
| 학습 | GET | /api/attempts/{attemptId} | 내 풀이 이어서 보기 | 본인 | P0 |
| 학습 | POST | /api/attempts/{attemptId}/grade | O/X 자기 채점 | 본인 | P0 |
| 모임 | GET | /api/meetings/{meetingId}/question-stats | 문제별 첫 풀이 통계 | 구성원 | P0 |
| 모임 | GET | /api/meetings/{meetingId}/candidates | 토론 후보 | 구성원 | P0 |
| 학습 | GET | /api/learning/questions/{questionId}/first-answers | 구성원 첫 풀이 답변 비교 | 구성원, 내 채점 완료 | P0 |
| 모임 | PUT | /api/meetings/{meetingId}/agenda | 토론 안건 확정 | 스터디장 | P0 |
| 모임 | GET | /api/meetings/{meetingId}/agenda | 안건 목록 | 구성원 | P0 |
| 모임 | PUT | /api/meetings/{meetingId}/agenda/{questionId}/result | 토론 결과와 O 기준 개선 | 스터디장 | P0 |
| 모임 | POST | /api/meetings/{meetingId}/complete | 모임 완료와 공동 복습 반영 | 스터디장 | P0 |

P0 31개(Spring Security 기본 제공 2개 포함), P1 6개, 전체 37개입니다.

## 2. 회원 (OAuth 로그인)

### 로그인 흐름

```
① 화면의 "OO로 로그인" 버튼 → GET /oauth2/authorization/{provider}
② 서버가 제공자 로그인 페이지로 보냄 → 사용자가 로그인·동의
③ 제공자가 GET /login/oauth2/code/{provider}로 돌려보냄 (Spring Security가 처리)
④ 서버가 (provider, providerId)로 사용자를 찾고, 없으면 새로 만든다 = 가입
⑤ 성공 핸들러: Refresh Token을 만들어 DB에 저장하고 HttpOnly 쿠키로 심은 뒤, 프론트엔드 주소로 보냄
   (Access Token은 주소에 붙이지 않는다)
⑥ 화면이 POST /api/auth/refresh 를 불러 Access Token을 받음
⑦ 화면이 Authorization 헤더를 붙여 GET /api/users/me 를 불러 스터디 여부를 확인
```

- **가입 API가 따로 없다.** 처음 로그인하면 사용자가 자동으로 만들어진다.
  - 같은 계정이 동시에 처음 로그인해 `users (provider, provider_id)` 고유 제약 위반이 나면, 먼저 만들어진 사용자를 다시 찾아 로그인을 이어 간다. 위반을 응답 코드로 바꾸지 않는다.
  - 유니크 위반이 나면 그 트랜잭션은 롤백되므로, 위반은 사용자 저장 트랜잭션 밖에서 잡고 새 트랜잭션으로 `(provider, providerId)` 사용자를 다시 조회한다. 같은 트랜잭션 안에서 `save` 뒤에 catch해서 조회하지 않는다.
- **⑤에서 Access Token을 주소(`?token=...`)에 붙이지 않는 이유:** 주소는 브라우저 기록, 서버 로그, 다른 사이트로 넘어가는 Referer에 남는다. 쿠키로 Refresh Token만 넘기고, 화면이 ⑥에서 본문으로 Access Token을 받으면 토큰이 주소에 드러나지 않는다.
- **OAuth 진행 중의 상태 저장:** Spring Security는 ①~③ 사이의 `state` 값을 기본적으로 세션에 저장한다. 서버를 세션 없이(STATELESS) 운영하므로, 이 값은 **쿠키에 저장하는 `AuthorizationRequestRepository`** 를 직접 구현해 바꾼다.
- `{provider}`: **[확정] DEC-003** `google`, `naver`, `kakao`. 화면에는 로그인 버튼 세 개를 둔다.
- **우선순위 (10-2):** P0는 Google + `/dev/login`, Naver와 Kakao는 P1. 주소가 `{provider}` 하나로 같아서 API 개수는 바뀌지 않고, 설정과 변환 클래스만 나중에 더한다. 개발 기간이 8일이라 제공자 콘솔 설정과 배포 주소 등록을 세 번 할 여유가 부족하다.

| 제공자 | Spring 설정 | 돌아오는 주소 (제공자 콘솔에 등록) | 사용자 번호 위치 | 주의 |
| --- | --- | --- | --- | --- |
| Google | 기본 제공. `client-id`, `client-secret`, `scope`만 적으면 됨 | `/login/oauth2/code/google` | `sub` | |
| Naver | **직접 등록** (`authorization-uri`, `token-uri`, `user-info-uri`, `user-name-attribute: response`) | `/login/oauth2/code/naver` | `response.id` (한 단계 안쪽) | 앱이 "개발 중" 상태면 콘솔에 등록한 사용자만 로그인할 수 있다. 다른 교육생을 초대하려면 테스터로 미리 등록하거나 검수를 받아야 한다 (기획서 14.2 실제 스터디 검증과 관련) |
| Kakao | **직접 등록** (위와 같음, `user-name-attribute: id`, `client-authentication-method: client_secret_post`) | `/login/oauth2/code/kakao` | `id` (숫자) | 이메일은 동의 항목 설정에 따라 받지 못할 수 있다 |

- 돌아오는 주소는 **개발(`http://localhost:5173/...`)과 배포 주소를 둘 다** 각 제공자 콘솔에 등록한다. 개발 주소는 Vite proxy를 거쳐 브라우저가 보는 5173 기준이다 ([§0.3](#03-프론트엔드-연결)). 배포 직전에 가장 많이 막히는 부분이다.
- 제공자 콘솔 앱 등록(돌아오는 주소, Naver 테스터, Kakao 동의 항목)과 `client-secret` 관리는 회원·인증 담당(A)이 한다 (10-2). 값은 저장소에 올리지 않고 각자 `.env`로 받는다. 공유 방법은 아직 정하지 않았다.
- 세 제공자의 `client-id`, `client-secret`은 모두 환경 변수로 받고 저장소에 올리지 않는다.
- 구현 순서 [제안]: Google(설정이 가장 짧음)로 전체 흐름(⑤~⑦, JWT)을 먼저 완성하고, Kakao와 Naver는 설정과 변환 클래스만 추가한다.
- 닉네임은 제공자 프로필의 이름으로 채운다. 스터디 구성원 목록에 보이므로 P1에서 바꿀 수 있게 한다.
- 로그인 실패 시 프론트엔드의 로그인 화면으로 `?error`를 붙여 돌려보낸다.
- 사용자 식별과 제공자별 프로필 변환 규칙: [ERD.md §3.2 User와 OAuth](ERD.md#32-user와-oauth).

### 로그인하지 않은 API 요청

- 요청마다 JWT 필터(`OncePerRequestFilter`)가 `Authorization` 헤더의 Access Token을 검증하고, 통과하면 User id를 인증 정보로 넣는다. 컨트롤러는 `@AuthenticationPrincipal`로 로그인 사용자 id를 받는다.
- Spring Security는 기본적으로 로그인 안 된 요청을 로그인 페이지로 **302 리다이렉트**한다. `/api/**`는 리다이렉트 대신 **401 JSON**을 돌려주도록 설정한다 (`authenticationEntryPoint`).
- 401의 `code`로 화면이 할 일을 구분한다.
  - `TOKEN_EXPIRED` → `/api/auth/refresh`를 부르고, 받은 새 토큰으로 원래 요청을 한 번 다시 보낸다.
  - `UNAUTHENTICATED`, `INVALID_TOKEN`, `INVALID_REFRESH_TOKEN` → 로그인 화면으로 보낸다.

### POST /api/auth/refresh

```json
// 요청: 본문 없음. Refresh Token 쿠키가 자동으로 붙는다
// 200
{ "accessToken": "eyJhbGciOiJIUzI1NiJ9...", "expiresIn": 1800 }
```

- 쿠키의 Refresh Token을 해시해 DB에서 찾고, 만료 전이면 새 Access Token을 발급한다.
- 없거나 만료되었으면 401 `INVALID_REFRESH_TOKEN`.
- 화면은 **새로고침했을 때**와 **`TOKEN_EXPIRED`를 받았을 때** 이 API를 부른다.
- Refresh Token 회전(부를 때마다 Refresh Token도 새로 바꾸기)은 P1. MVP에서는 14일 동안 같은 Refresh Token을 쓴다.

### POST /api/auth/logout

- DB의 Refresh Token을 지우고, 쿠키를 만료시킨다. 200 응답 후 화면은 메모리의 Access Token을 버리고 로그인 화면으로 이동한다.
- 이미 발급된 Access Token은 만료(30분)까지 유효하다. 수명을 짧게 둔 이유다. 블랙리스트는 두지 않는다.

### GET /api/users/me

```json
{
  "id": 3,
  "nickname": "지우",
  "provider": "google",
  "study": { "id": 1, "name": "CS 면접 스터디", "role": "MEMBER" }
}
```

- 스터디가 없으면 `"study": null`. 화면은 이 값으로 "스터디 만들기/가입" 화면을 보여 준다.
- `study`는 user의 application이 study의 `StudyAccessReader.currentMembership(userId)`를 불러 채운다. 읽기 계약은 방향 제한이 없다 ([ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약)).
- `provider`는 제공자 이름의 소문자다(`google`, `naver`, `kakao`, 개발용 사용자는 `dev`). 토큰의 사용자가 없으면 404 `NOT_FOUND`.

### PATCH /api/users/me (P1)

```json
{ "nickname": "지우" }
```

- 1~20자.

### POST /dev/login (개발·시연용)

```json
// 요청
{ "userId": 2 }
// 200: OAuth 로그인과 똑같이 Refresh Token 쿠키를 심고, Access Token을 본문으로 준다
{ "accessToken": "eyJhbGciOiJIUzI1NiJ9...", "expiresIn": 1800 }
```

- **`local` 프로필에서만** 켜지는 컨트롤러다 (`@Profile("local")`). 배포 환경에는 존재하지 않는다.
- 이유: OAuth만 있으면 토론 후보, 익명 답변처럼 **여러 사람이 필요한 기능**을 혼자 테스트하려면 계정을 여러 개 만들어야 한다. 시드 데이터의 가상 구성원(`provider = DEV`)으로 바로 로그인해 확인하기 위한 것이다.
- 배포 환경에 실수로 켜지지 않았는지 [§9](#9-검증-계획과-연결) 검증 항목에 넣는다.

## 3. 스터디 (기획서 6.2)

### POST /api/studies

```json
// 요청
{ "name": "CS 면접 스터디" }
// 201
{ "id": 1, "name": "CS 면접 스터디", "inviteCode": "K7Q2MX", "role": "LEADER" }
```

- `name`은 1~50자 (`study.name` VARCHAR(50), [ERD.md](ERD.md)). 비어 있거나 공백만 있거나 50자를 넘으면 400 `VALIDATION_ERROR`.
- 이미 스터디에 속해 있으면 400 `ALREADY_IN_STUDY`.

### POST /api/studies/join

```json
{ "inviteCode": "K7Q2MX" }
```

- 200: `GET /api/studies/{studyId}`와 같은 응답.
- 404 `INVALID_INVITE_CODE`, 400 `ALREADY_IN_STUDY`.
- 초대 코드는 앞뒤 공백을 지우고 대문자로 바꿔 찾는다. 소문자로 입력해도 가입된다.
- 소속 여부를 초대 코드보다 먼저 확인한다. 이미 스터디에 속해 있으면 코드가 틀려도 400 `ALREADY_IN_STUDY`다.

### GET /api/studies/{studyId}

```json
{
  "id": 1,
  "name": "CS 면접 스터디",
  "inviteCode": "K7Q2MX",
  "members": [
    { "nickname": "하은", "role": "LEADER" },
    { "nickname": "지우", "role": "MEMBER" }
  ]
}
```

- `inviteCode`는 스터디장에게만 내려준다. 구성원에게는 `null`.
- 구성원이 아니면 403 `NOT_STUDY_MEMBER`. 없는 `studyId`도 같은 403이다. 다른 스터디가 있는지 드러내지 않으려고 "구성원이 아님"과 같게 다룬다.

### POST /api/studies/{studyId}/invite-code (P1), DELETE /api/studies/{studyId}/members/me (P1)

- 원본 명세에 요청·응답 본문이 없습니다. **[확인 필요 11-6]**

## 4. 문제집 보관함 (기획서 6.3)

### GET /api/guides/problem-set

- 문제 생성 프롬프트와 JSON 형식, 예시를 돌려준다. 내용이 고정이면 프론트엔드의 정적 페이지로 대신할 수 있다.

### POST /api/studies/{studyId}/problem-sets

```json
// 요청
{
  "title": "운영체제 3장: 프로세스와 스레드",
  "questions": [
    {
      "question": "프로세스와 스레드의 차이는 무엇인가?",
      "answer": "프로세스는 독립된 메모리 공간을 가진 실행 단위이며, 스레드는 프로세스 내부의 자원을 공유하는 실행 흐름이다.",
      "criterion": "실행 단위와 메모리 공유 여부의 차이를 모두 설명하면 O"
    }
  ]
}
// 201
{ "id": 10, "title": "운영체제 3장: 프로세스와 스레드", "questionCount": 1 }
```

- 화면에서 JSON 파일을 읽어 본문으로 보낸다 (파일 업로드 방식은 쓰지 않음).
- 검증: JSON 형식, 필수 항목(`title`, `question`, `answer`, `criterion`), 빈 값, 문제 수 1~200개, 요청 크기 1MB 이하 (10-3).

```json
// 400 INVALID_PROBLEM_SET
{
  "code": "INVALID_PROBLEM_SET",
  "message": "문제집 형식이 올바르지 않습니다.",
  "details": [
    { "index": 3, "field": "criterion", "reason": "비어 있습니다." },
    { "index": 7, "field": "answer", "reason": "필수 항목입니다." }
  ]
}
```

- 업로드만으로는 아무에게도 학습 문제가 열리지 않는다.

### GET /api/studies/{studyId}/problem-sets

```json
[
  {
    "id": 10,
    "title": "운영체제 3장: 프로세스와 스레드",
    "uploaderNickname": "준호",
    "questionCount": 20,
    "inUse": true,
    "createdAt": "2026-12-10T20:00:00+09:00"
  }
]
```

- `inUse`: 이 문제집의 문제가 하나라도 모임의 학습 범위에 들어갔는지 (`problem_set.in_use`). true면 삭제할 수 없다.
- `in_use`는 A(problemset)가 스스로 계산하지 않는다. 어느 문제가 어느 범위에 들었는지는 C(meeting)의 `meeting_question`에만 있으므로, problemset이 목록을 보여 줄 때마다 meeting을 부르지 않도록 **meeting이 모임 범위를 정할 때 problemset의 계약 `ProblemSetWriter.markInUse`를 불러 켜 둔다.** problemset은 자기 열만 본다 ([ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약)). **[확정]** 정본(명세 최신본)의 설계

### GET /api/problem-sets/{setId}

```json
{
  "id": 10,
  "title": "운영체제 3장: 프로세스와 스레드",
  "uploaderNickname": "준호",
  "questions": [
    { "id": 101, "order": 1, "question": "프로세스와 스레드의 차이는 무엇인가?" }
  ]
}
```

- **질문만 보여 주고 정답과 O 기준은 내려주지 않는다.** 보관함에서 정답을 미리 볼 수 있으면 기획서 6.6의 "답안 제출 전에는 정답을 제공하지 않는다"가 깨진다.
- 올린 사람에게만 `answer`, `criterion`을 함께 내려줄지 정한다 **[미결정 10-4]** (본인이 만든 문제라 문제는 없음).

### DELETE /api/problem-sets/{setId}

- 올린 사람만 (아니면 403 `NOT_UPLOADER`). `in_use`가 true인 문제집은 400 `PROBLEM_SET_IN_USE`.
- P0로 둔 이유: 질문과 모범 답안은 고칠 수 없으므로(기획서 6.3), 오타나 잘못된 문제가 든 문제집을 올렸을 때 범위에 넣기 전에 지우고 다시 올리는 방법이 필요하다.
- 범위에 쓰이기 전이라 풀이 기록이 없으므로, 문제집과 문제를 실제로 지워도 된다.

## 5. 모임과 학습 범위 (기획서 6.4, 6.8)

### POST /api/studies/{studyId}/meetings

```json
// 요청
{ "title": "12/16 운영체제 모임", "meetingDate": "2026-12-16", "questionIds": [101, 102, 103, 201, 202] }
// 201
{
  "id": 5,
  "title": "12/16 운영체제 모임",
  "meetingDate": "2026-12-16",
  "status": "IN_PROGRESS",
  "problemSets": [
    { "id": 10, "title": "운영체제 3장", "questionCount": 3 },
    { "id": 11, "title": "운영체제 4장", "questionCount": 2 }
  ],
  "totalQuestions": 5
}
```

- 스터디장만. 진행 중인 모임이 있으면 400 `ACTIVE_MEETING_EXISTS`.
- 범위는 **문제 단위**로 고른다. 범위 안 순서는 `questionIds`의 순서다.
- 화면은 문제집과 개수를 고르게 하고, `range-options`의 `remainingQuestionIds` 앞에서부터 그 개수만큼 담아 보낸다. 개수를 비우면 남은 문제 전체다. 문제를 빼거나 더하는 수동 선택은 나중에 화면에만 붙이면 되고, 이 API는 바뀌지 않는다.
- 응답의 `problemSets`는 범위에 든 문제의 문제집별 요약이고, `questionCount`는 그 문제집에서 범위에 든 문제 수다.
- `meetingDate`는 오늘 이후여야 한다. **[확인 필요 11-5]** 오늘 포함 여부와 위반 시 오류 코드
- `questionIds`는 1~200개이고 같은 id가 두 번 있으면 안 된다 (아니면 400 `VALIDATION_ERROR`). 200은 문제집 하나의 업로드 상한(10-3)과 같다.
- 이 스터디 문제집의 문제가 아닌 id(없는 문제, 다른 스터디의 문제)가 있으면 404 `NOT_FOUND`. 다른 스터디 자료가 있는지 드러내지 않으려고 "없는 대상"과 같게 다룬다. 문제의 스터디는 `QuestionInfo.studyId`로 확인한다.
- 같은 트랜잭션에서 고른 문제가 속한 문제집에 `ProblemSetWriter.markInUse(problemSetIds)`를 부른다 (4장 `inUse`).
- **문제집은 다시 고를 수 있다.** 이전 모임에서 그 문제집의 일부만 썼다면, 다음 모임에서 남은 문제를 이어서 고른다.
- **같은 문제는 두 모임의 범위에 들어갈 수 없다** (400 `QUESTION_ALREADY_IN_RANGE`, `details`에 겹친 문제 id). 이미 푼 문제가 `totalQuestions`, 진행률, 토론 후보에 섞이지 않게 해서 기획서 6.4의 "이미 학습한 문제는 신규 문제로 중복 등록하지 않는다"를 지킨다. 동시에 두 모임이 같은 문제를 고르면 DB 고유 제약이 하나만 통과시킨다 ([ERD.md §5](ERD.md#5-고유-제약)). 이전 범위에서 못 푼 문제는 `carryOver`로 계속 나온다.

### GET /api/studies/{studyId}/meetings/range-options

```json
// GET /api/studies/3/meetings/range-options?problemSetIds=10,11
[
  { "problemSetId": 10, "title": "운영체제 3장", "questionCount": 100, "remainingQuestionIds": [111, 112, 113] },
  { "problemSetId": 11, "title": "운영체제 4장", "questionCount": 20, "remainingQuestionIds": [] }
]
```

- 구성원. 스터디장이 범위를 고르는 화면에서 쓰고, 구성원도 다음에 남은 문제를 볼 수 있다.
- `problemSetIds`에 이 스터디의 문제집이 아닌 id가 있으면 404 `NOT_FOUND`.
- `remainingQuestionIds`: 그 문제집에서 아직 어느 모임의 범위에도 들어가지 않은 문제를 **문제집 안 순서**로 준다. 남은 문제 수는 이 배열의 길이다.
- 범위를 바꾸는 중(PATCH)이면 화면은 지금 모임의 범위에 든 문제를 이 목록과 따로 보여 준다. 지금 모임의 문제는 "이미 들어간 문제"라 이 목록에 나오지 않는다.
- meeting은 문제집별 문제 목록을 problemset(A)의 계약 `QuestionReader.questionsOf(problemSetId)`로 받고, 자기 `meeting_question`에 있는 문제를 뺀다 ([ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약)).

### GET /api/studies/{studyId}/meetings/current

- 진행 중인 모임. 없으면 `null`. 응답은 위 201과 같은 모양.

### PATCH /api/meetings/{meetingId}

```json
{ "title": "12/17 운영체제 모임", "meetingDate": "2026-12-17", "questionIds": [101, 102, 103, 104] }
```

- 스터디장만. 바꿀 항목만 보낸다.
- 완료된 모임이면 400 `MEETING_COMPLETED`. 날짜와 제목도 바꿀 수 없다.
- 범위 안의 문제를 **한 명이라도 풀기 시작했으면** 범위(`questionIds`)를 바꾸는 요청은 400 `LEARNING_STARTED`. 보낸 `questionIds`가 지금 범위와 **순서까지 같으면** 범위를 바꾸지 않은 것으로 보고 통과시킨다 (날짜만 바꾸는 화면이 기존 범위를 같이 보내는 경우). 순서만 달라도 범위 변경이다.
- "풀기 시작했는지"는 learning의 `LearningStatReader.hasAnyAttempt(questionIds)`로 판단한다. `questionIds`를 보낸 요청에서만 부르고, 지금 모임의 범위를 넘긴다. 채점 전 풀이와 탈퇴한 구성원의 풀이도 센다 ([ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약)). 새로 고른 문제는 다른 범위에 든 적이 없어 풀이 기록이 있을 수 없으므로 넘기지 않는다.
- **날짜와 제목은 완료 전이면 언제든 바꿀 수 있다** (모임 연기). 날짜는 POST의 `meetingDate` 규칙을 따른다.
- 날짜를 바꾸면 `daysLeft`가 바뀐다. 오늘의 학습의 `recommendedToday`는 요청마다 `daysLeft`로 계산하므로 같은 날 안에서도 바로 달라진다 ([§6](#get-apilearningtoday)).
- `questionIds`를 보내면 범위 전체를 그 목록으로 바꾼다. 규칙은 POST와 같고, 지금 모임에 이미 든 문제는 다시 보내도 된다.
- 범위를 바꾸면 새로 들어간 문제의 문제집은 `markInUse`, 빠진 문제의 문제집 중 **그 문제집의 문제가 어느 모임의 범위에도 남아 있지 않은 것**만 `ProblemSetWriter.unmarkInUse`를 같은 트랜잭션에서 부른다. 다른 모임 범위에 그 문제집의 문제가 남아 있으면 `in_use`는 그대로 true다. 아직 아무도 풀지 않았을 때만 범위를 바꿀 수 있으므로, 빠진 문제는 쓰인 적이 없는 것과 같다.

### GET /api/meetings/{meetingId}/progress

```json
{
  "meetingId": 5,
  "meetingDate": "2026-12-16",
  "daysLeft": 3,
  "totalQuestions": 40,
  "me": { "completed": 22, "remainingNew": 18 },
  "members": [
    { "nickname": "하은", "completed": 30, "rate": 0.75 },
    { "nickname": "지우", "completed": 22, "rate": 0.55 }
  ]
}
```

- `daysLeft`: 0.1의 정의를 따른다 (오늘 포함, 모임 당일 제외). `GET /api/learning/today`와 같은 값이어야 한다.
- `completed`: 범위 문제 중 첫 풀이 채점을 끝낸 수.
- 구성원별로는 **진행률만** 보여 준다. 누가 무엇을 틀렸는지는 없다.

### DELETE /api/meetings/{meetingId} (P1)

- 잘못 만든 모임을 지운다. 스터디장만.
- 범위 안의 문제를 **한 명이라도 풀기 시작했으면** 400 `LEARNING_STARTED`(판단은 PATCH와 같이 `hasAnyAttempt`에 지금 범위를 넘긴다), 완료된 모임이면 400 `MEETING_COMPLETED`. 학습이 시작된 모임은 날짜·제목만 바꾸거나(PATCH) 완료한다.
- 아직 아무도 풀지 않았으므로 기록은 남기지 않고 실제로 지운다. 같은 트랜잭션에서 모임, 그 범위(`meeting_question`), 안건을 지우고, 범위에서 빠진 문제의 문제집에 PATCH와 같은 규칙으로 `ProblemSetWriter.unmarkInUse`를 부른다. 그 문제들은 다른 모임의 범위로 다시 고를 수 있다.
- 204, 본문 없음.

### GET /api/studies/{studyId}/meetings (P1), GET /api/meetings/{meetingId} (P1)

- 원본 명세에 요청·응답 본문이 없습니다. **[확인 필요 11-6]**

## 6. 개인 학습 (기획서 6.5, 6.6, 6.7)

### GET /api/learning/today

```json
{
  "date": "2026-12-13",
  "meeting": { "id": 5, "title": "12/16 운영체제 모임", "meetingDate": "2026-12-16", "daysLeft": 3 },
  "newLearning": {
    "remaining": 18,
    "recommendedToday": 6,
    "doneToday": 0,
    "items": [ { "questionId": 123, "problemSetTitle": "운영체제 4장", "order": 23 } ]
  },
  "carryOver": {
    "remaining": 3,
    "items": [ { "questionId": 88, "problemSetTitle": "운영체제 2장", "meetingTitle": "12/9 운영체제 모임" } ]
  },
  "review": {
    "dueCount": 4,
    "limit": 50,
    "items": [
      { "questionId": 101, "reason": "CONFIDENT_WRONG", "dueDate": "2026-12-13" },
      { "questionId": 105, "reason": "OVERDUE", "dueDate": "2026-12-11" }
    ]
  },
  "unfinishedAttempts": [ { "attemptId": 77, "questionId": 110 } ]
}
```

- 요청할 때마다 계산한다 (자정 일괄 갱신 없음, 기획서 8.2).
- 경로에 스터디 id가 없어 요청한 사람이 속한 스터디로 계산한다. 속한 스터디가 없으면 403 `NOT_STUDY_MEMBER`.
- `newLearning`은 **현재 범위만** 다룬다. 진행 중인 모임이 없으면 `meeting`과 `newLearning`은 `null`.
- 여기서 "풀었다"는 **첫 답안을 제출했다**(풀이 기록이 생겼다)는 뜻이다. 채점 전인 풀이는 `unfinishedAttempts`로 따로 나오므로 신규 문제로 다시 나오지 않는다.
- `remaining`: 현재 범위에서 아직 풀지 않은 문제 수 (지금 시점).
- `items[].order`: 그 문제의 **문제집 안 번호**(`question.order_no`)다. 화면은 "운영체제 4장 · 23번"처럼 보여 준다. 범위 안 순서가 아니다.
- **권장량은 하루 동안 바뀌지 않게 계산한다.** 요청할 때마다 "지금 남은 수"로 다시 나누면, 권장량만큼 풀고 다시 열었을 때 새 권장량이 또 나와서 오늘 할 일이 끝나지 않는다.

```
startRemaining   = 범위 문제 수 − 오늘 이전에 풀기 시작한 범위 문제 수   (오늘 아침 기준 남은 수)
recommendedToday = 올림(startRemaining ÷ daysLeft)                   (daysLeft는 0.1 참고)
doneToday        = 오늘 풀기 시작한 범위 문제 수
items            = 범위 순서대로 아직 안 푼 문제 중 앞에서 max(recommendedToday − doneToday, 0)개
```

- `daysLeft`가 0 이하(모임 당일 또는 지남)이면 `recommendedToday`는 `null`이고 `remaining`만 보여 준다. 이때 `items`는 기본 20개까지 보여 준다.
- 더 풀고 싶으면 `?newLimit=20`처럼 개수를 정해 요청한다. 이때는 위 계산 대신 아직 안 푼 문제 중 앞에서 `newLimit`개를 준다. `newLimit`과 아래 `carryOverLimit`은 1~100이고, 벗어나면 400 `VALIDATION_ERROR`.
- `carryOver`: 이전 범위에서 아직 한 번도 풀지 않은 문제 (기획서 6.4). 권장량 계산에는 넣지 않고 따로 보여 준다. 기본 20개까지, `?carryOverLimit=`로 조절한다.
- `review`: 복습 예정일이 오늘이거나 지난 문제. 채점 전 풀이가 있는 문제는 `unfinishedAttempts`로만 나오고 여기서는 빠진다(`dueCount`에도 넣지 않는다). `dueCount`는 전체 수, `items`는 최대 50개.
- `review.items` 순서: 확신 오답 → 오래 지난 문제 → 문제 id 순.
- `review.items[].reason`: `CONFIDENT_WRONG`(마지막 채점이 확신 오답) / `OVERDUE`(예정일이 지남) / `DUE_TODAY`(예정일이 오늘). 확신 오답이면 날짜와 상관없이 `CONFIDENT_WRONG`이다.
- `unfinishedAttempts`: 답안은 냈지만 채점하지 않은 풀이를 제출한 순서로. 화면은 이것부터 이어서 하게 한다.

### GET /api/learning/questions/{questionId}

```json
{ "questionId": 101, "question": "프로세스와 스레드의 차이는 무엇인가?", "type": "REVIEW", "unfinishedAttemptId": null }
```

- **정답과 O 기준은 없다.**
- 열린 문제(현재·이전 학습 범위의 문제)가 아니면 403 `QUESTION_NOT_OPEN`.
- `type`: `NEW`(내가 이 문제에 답을 낸 적이 없음) / `REVIEW`(답을 낸 적이 있음. 채점 전인 풀이도 포함). 이전 범위에서 아직 안 푼 문제도 `NEW`다. 채점 전인 풀이가 있으면 `unfinishedAttemptId`에 그 id를 준다.

### POST /api/learning/questions/{questionId}/attempts

```json
// 요청
{ "answer": "프로세스는 메모리를 따로 쓰고 스레드는 공유한다", "confidence": "CONFIDENT" }
// 201
{
  "attemptId": 78,
  "status": "SUBMITTED",
  "isFirst": true,
  "modelAnswer": "프로세스는 독립된 메모리 공간을 가진 실행 단위이며 ...",
  "criterion": "실행 단위와 메모리 공유 여부의 차이를 모두 설명하면 O"
}
```

- `answer`는 1,000자까지다. 넘으면 400 `VALIDATION_ERROR`.
- `confidence`: `CONFIDENT`(확신해요) / `UNSURE`(헷갈려요).
- 이 응답에서 처음으로 정답과 O 기준을 내려준다. 서버는 이때의 O 기준을 풀이 기록에 **복사해 저장**한다 (기획서 6.12).
- 같은 문제에 채점하지 않은 풀이가 있으면 400 `ATTEMPT_IN_PROGRESS`. `details`는 `[{ "attemptId": 78 }]` 모양이다. 동시에 제출하는 사이 앞의 풀이가 채점되면 드물게 빈 목록일 수 있다.
- 같은 요청이 동시에 두 번 와도 첫 풀이는 하나만 생겨야 한다. 서비스의 확인만으로는 막지 못하므로 DB 고유 제약으로 막는다 ([ERD.md §5](ERD.md#5-고유-제약)의 `first_flag`, `open_flag` 고유 제약). 제약 위반은 400 `ATTEMPT_IN_PROGRESS`로 바꿔 응답한다.
- 답안과 확신도는 이후 바꿀 수 없다.
- "제출한 답은 스터디 안에서 이름 없이 공유될 수 있다"는 안내는 답안 입력 화면에서 보여 준다 (기획서 6.10).

### GET /api/attempts/{attemptId}

- 본인만. 제출한 답, 확신도, 정답, 저장된 O 기준, 상태(`SUBMITTED` / `GRADED`), 채점 결과.
- 남의 풀이면 404 `NOT_FOUND`. 풀이는 개인 자료라서, 남의 풀이가 있는지 드러내지 않으려고 "없는 대상"과 같게 다룬다.

### POST /api/attempts/{attemptId}/grade

```json
// 요청
{ "result": "O" }
// 200
{ "attemptId": 78, "result": "O", "step": 1, "nextReviewDate": "2026-12-16" }
```

- 본인만. 이미 채점했으면 400 `ALREADY_GRADED` (같은 요청이 두 번 와도 한 번만 반영).
- 남의 풀이면 404 `NOT_FOUND`. 풀이는 개인 자료라서, 남의 풀이가 있는지 드러내지 않으려고 "없는 대상"과 같게 다룬다.
- 채점 저장과 복습 일정 갱신은 **한 트랜잭션** (기획서 8.1).
- `ReviewState`는 **첫 채점 때** 만든다. 제출 때는 다음 복습일이 정해지지 않았기 때문이다. 같은 풀이를 동시에 처음 채점하면 둘째는 `ReviewState (user_id, question_id)` 고유 제약에, 이미 상태가 있는 문제의 채점이 모임 완료의 공동 복습 반영과 겹치면 `version`에 걸려 일반 코드(0.4)로 실패한다. 다시 시도하면 `ALREADY_GRADED`가 나오거나 채점이 반영된다.
- 간격: 첫 O 3일 → 7 → 14 → 30 → 60일, X는 1일 뒤이고 단계 초기화.

## 7. 토론 (기획서 6.9 ~ 6.13)

> 첫 답변 비교는 풀이 기록의 주인인 **학습 도메인(learning)** 이 제공하고, 나머지는 **모임 도메인(meeting)** 이 제공한다.

### GET /api/meetings/{meetingId}/question-stats

```json
[
  { "questionId": 101, "question": "프로세스와 스레드의 차이는?", "firstAttempts": 4, "oCount": 3, "xCount": 1, "correctRate": 0.75, "confidentWrong": 0 }
]
```

- 범위 문제별 첫 풀이 통계. 각 구성원의 **최초 채점 완료 기록만** 센다.

### GET /api/meetings/{meetingId}/candidates

```json
[
  {
    "questionId": 102,
    "question": "교착 상태의 네 가지 조건은?",
    "firstAttempts": 4,
    "oCount": 2,
    "xCount": 2,
    "correctRate": 0.5,
    "confidentWrong": 2,
    "reasons": ["CONFIDENT_WRONG", "SPLIT"]
  }
]
```

- 대상: 범위 문제 중 첫 풀이 인원이 **구성원 절반 이상이면서 2명 이상**인 문제.
- `reasons`: `CONFIDENT_WRONG`(확신 오답), `SPLIT`(O/X가 갈림), `LOW_CORRECT_RATE`(정답률 낮음, 기준값 **[제안 0.5 이하, 미결정 10-5]**).
- 정렬: 확신 오답 인원 많은 순 → 정답률 낮은 순.
- 요청 시점의 기록으로 계산한다.

### GET /api/learning/questions/{questionId}/first-answers

```json
{
  "questionId": 101,
  "currentCriterion": "실행 단위와 메모리 공유 여부의 차이를 모두 설명하면 O",
  "answers": [
    { "answer": "프로세스는 독립된 메모리, 스레드는 공유", "confidence": "CONFIDENT", "result": "O", "criterionAtThatTime": "..." },
    { "answer": "스레드가 더 가볍다", "confidence": "CONFIDENT", "result": "O", "criterionAtThatTime": "..." }
  ]
}
```

- 같은 스터디 구성원의 첫 풀이만. **이름, 사용자 id, 제출 시각은 내려주지 않고 순서를 섞는다.**
- 요청한 사람이 그 문제의 첫 풀이 채점을 끝내지 않았으면 403 `OWN_GRADING_REQUIRED`. 스터디장도 같다.
- 내 답도 목록에 섞여 나온다. 화면에서 구분하려면 `"mine": true`를 붙일지 정한다 **[미결정 10-6]**.

### PUT /api/meetings/{meetingId}/agenda

```json
// 요청
{ "questionIds": [101, 102] }
// 200
[
  { "questionId": 101, "snapshot": { "firstAttempts": 4, "correctRate": 0.75, "confidentWrong": 0, "reasons": ["SPLIT"] }, "result": null }
]
```

- 스터디장만. 후보에 없어도 **현재 범위 안의 문제**면 고를 수 있다.
- 확정할 때의 통계를 `snapshot`으로 저장한다. 모임 완료 전까지는 다시 보내 바꿀 수 있다.

### GET /api/meetings/{meetingId}/agenda

- 위 200과 같은 모양. 결과가 저장된 안건은 `result`가 채워져 있다.

### PUT /api/meetings/{meetingId}/agenda/{questionId}/result

```json
// 요청
{ "conclusion": "메모리 공유 범위를 언급하지 않으면 X로 본다.", "newCriterion": "실행 단위, 메모리 공유 범위를 모두 설명하면 O" }
// 200
{ "questionId": 101, "conclusion": "...", "criterionChanged": true, "criterion": "실행 단위, 메모리 공유 범위를 모두 설명하면 O" }
```

- 스터디장만. 완료된 모임이면 400 `MEETING_COMPLETED`.
- `newCriterion`이 없거나 `null`이면 결론만 저장한다.
- 바뀐 O 기준은 **이후 제출하는 풀이부터** 적용된다. 이미 낸 풀이(채점 전 포함)는 저장된 당시 기준을 쓴다.
- 질문과 모범 답안은 바꿀 수 없다.

### POST /api/meetings/{meetingId}/complete

```json
// 200
{
  "meetingId": 5,
  "status": "COMPLETED",
  "completedAt": "2026-12-16T22:00:00+09:00",
  "rescheduled": [ { "questionId": 101, "affectedMembers": 3 } ]
}
```

- 스터디장만. 안건이 없으면 400 `AGENDA_NOT_CONFIRMED` (안건 필수·결과 선택은 초안, **[미결정 10-7]**). 이미 완료면 400 `MEETING_COMPLETED`.
- 한 트랜잭션에서: 모임 상태 완료 → 안건 문제마다, 그 문제를 푼 구성원의 다음 복습일을 **min(기존 예정일, 완료일 + 3일)** 로 바꾼다. 복습 단계는 유지한다.
- 아직 한 번도 풀지 않은 구성원은 바꾸지 않는다. 복습 상태는 첫 채점 때 만들어지므로, 제출만 하고 채점 전인 구성원도 바뀌지 않는다 (MVP에서는 받아들인다).
- **완료 시점에 스터디에 남아 있는 구성원(`StudyMember.status = ACTIVE`)만** 바꾼다. 탈퇴한 사람의 복습 일정은 그대로 둔다 (기획서 6.13 "모임 완료 시점에 해당 스터디에 소속된 구성원").
- 동시에 두 번 요청이 와도 한 번만 반영되어야 한다. `Meeting.version` 낙관적 락으로 막는다 ([ERD.md §3.1](ERD.md#31-엔티티-목록)). 충돌하면 일반 코드(0.4)로 응답하고, 다시 시도하면 모임이 이미 `COMPLETED`라 `MEETING_COMPLETED`가 나온다. 일반 코드는 `CONCURRENT_MODIFICATION`이다. 공동 복습 반영은 구성원별로 `ReviewState` 엔티티를 고쳐서 하며([ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약)), 같은 시점의 채점과 `version`이 부딪히면 완료 전체가 롤백되고 일반 코드로 응답한다. 스터디장이 다시 요청하면 된다.

## 8. 도메인 구조와 데이터 (다른 문서로 이동)

원본 8장은 중복을 피하기 위해 아래 문서로 옮겼습니다.

| 원본 절 | 내용 | 옮긴 곳 |
| --- | --- | --- |
| 8.1 | 패키지 구조, 역할별 소유 데이터, 계층 규칙, Entity 방식 | [ARCHITECTURE.md §2~5](ARCHITECTURE.md) |
| 8.2 | 파일명 규칙 | [CODE_CONVENTIONS.md §3](CODE_CONVENTIONS.md#3-파일명-규칙) |
| 8.3 | 도메인별 파일 | [CODE_CONVENTIONS.md §5](CODE_CONVENTIONS.md#5-도메인별-파일-제안) |
| 8.4 | 의존 방향과 도메인 간 계약 | [ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약) |
| 8.5 | 엔티티, 공통 필드, User와 OAuth | [ERD.md §2~3](ERD.md#2-공통-필드) |
| 8.6 | ERD, 고유 제약, 인덱스 | [ERD.md §4~6](ERD.md#4-erd) |

## 9. 검증 계획과 연결

기획서 13번의 검증 항목이 어느 API에서 확인되는지.

| 검증 항목 | API | 기대 |
| --- | --- | --- |
| 토큰 없이 API 요청 | GET /api/users/me 등 | 302가 아니라 401 UNAUTHENTICATED |
| 만료된 Access Token | GET /api/users/me | 401 TOKEN_EXPIRED |
| 서명이 틀린 토큰 | GET /api/users/me | 401 INVALID_TOKEN |
| 만료된 Access Token → 갱신 | POST /api/auth/refresh | 새 Access Token 발급 |
| 로그아웃 뒤 갱신 | POST /api/auth/logout → POST /api/auth/refresh | 401 INVALID_REFRESH_TOKEN |
| 로그인 후 주소에 토큰 노출 | OAuth 로그인 후 리다이렉트 주소 | 주소에 토큰 없음 |
| 배포 환경의 개발용 로그인 | POST /dev/login (토큰 없이) | 401 UNAUTHENTICATED (컨트롤러가 없어 토큰이 발급되지 않음) |
| 같은 계정 두 번째 로그인 | OAuth 로그인 반복 (제공자 셋 각각) | 사용자가 새로 생기지 않음 |
| 같은 이메일, 다른 제공자 | Google 로그인 후 Kakao 로그인 | 서로 다른 사용자 |
| 이메일을 주지 않는 계정 | Kakao 이메일 동의 안 함 | 로그인 성공, email은 NULL |
| 타 스터디 자료 조회 | GET /api/problem-sets/{setId} 등 | 403 NOT_STUDY_MEMBER |
| 일반 구성원의 모임 변경 | PATCH /api/meetings/{id} | 403 NOT_STUDY_LEADER |
| 범위 확정 전 문제 노출 | GET /api/learning/questions/{id} | 403 QUESTION_NOT_OPEN |
| 답안 제출 전 정답 조회 | GET /api/learning/questions/{id}, GET /api/problem-sets/{id} | 정답 필드 없음 |
| 자기 채점 전 타인 답변 조회 | GET /api/learning/questions/{id}/first-answers | 403 OWN_GRADING_REQUIRED |
| 동일 풀이 중복 채점 | POST /api/attempts/{id}/grade 두 번 | 두 번째 400 `ALREADY_GRADED`, 일정 한 번만 변경 |
| 채점 처리 중 오류 | POST /api/attempts/{id}/grade | 채점과 일정 모두 롤백 |
| 반복 풀이 | GET /api/meetings/{id}/question-stats | 사람당 한 번만 셈 |
| 같은 문제 동시 제출 | POST /api/learning/questions/{id}/attempts 동시 두 번 | 풀이 하나만 생기고 나머지는 400 `ATTEMPT_IN_PROGRESS` |
| 최소 인원 미달 | GET /api/meetings/{id}/candidates | 후보에서 제외 |
| 자정 전후 | GET /api/learning/today | 한국 시간 기준 날짜 |
| 남은 일수 0 | GET /api/learning/today | recommendedToday null, 오류 없음 |
| 권장량만큼 푼 뒤 다시 요청 | 권장량만큼 제출 → GET /api/learning/today | recommendedToday 그대로, doneToday = recommendedToday, newLearning.items 비어 있음 |
| 다음 날 권장량 | 다음 날로 고정한 Clock → GET /api/learning/today | 새 startRemaining과 daysLeft로 다시 계산, doneToday 0 |
| 모임 범위 지정 후 사용 표시 | POST /api/studies/{id}/meetings → GET /api/studies/{id}/problem-sets | 고른 문제의 문제집 inUse가 true |
| 학습 시작 전 범위에서 뺀 문제 | PATCH /api/meetings/{id} (범위 변경) → GET 보관함 | 그 문제집의 문제가 어느 범위에도 없으면 inUse false·삭제 가능, 남아 있으면 true |
| 학습 시작 후 범위 변경 | 풀이 제출 → PATCH /api/meetings/{id} (범위 변경) | 400 LEARNING_STARTED |
| 채점 전 풀이만 있는 범위 변경 | 풀이 제출(채점 안 함) → PATCH /api/meetings/{id} (범위 변경) | 400 LEARNING_STARTED |
| 탈퇴한 구성원만 푼 범위 변경 | 풀이 제출 → 탈퇴 → PATCH /api/meetings/{id} (범위 변경) | 400 LEARNING_STARTED |
| 같은 풀이 동시 첫 채점 | POST /api/attempts/{id}/grade 동시 두 번 | 한 번만 반영, 나머지는 400 CONCURRENT_MODIFICATION. 다시 요청하면 400 ALREADY_GRADED |
| 채점과 모임 완료가 겹침 | 같은 문제의 채점과 POST /api/meetings/{id}/complete 동시 | 한쪽만 400 CONCURRENT_MODIFICATION으로 실패하고, 다시 시도하면 성공 |
| 학습 시작 후 날짜 변경 | 풀이 제출 → PATCH /api/meetings/{id} (날짜 변경) → GET /api/learning/today | 성공, 새 날짜의 daysLeft로 recommendedToday 계산 |
| 학습 시작 후 같은 범위와 날짜 변경 | 풀이 제출 → PATCH /api/meetings/{id} (지금 범위를 같은 순서로 + 새 날짜) | 성공 |
| 완료된 모임 수정 | 모임 완료 → PATCH /api/meetings/{id} (날짜 변경) | 400 MEETING_COMPLETED |
| 범위에 쓰인 문제집 삭제 | DELETE /api/problem-sets/{id} | 400 PROBLEM_SET_IN_USE |
| 모임 만들기 중 오류 | POST /api/studies/{id}/meetings | 모임과 inUse 표시 모두 롤백 |
| 쓰였던 문제집의 남은 문제로 범위 | POST /api/studies/{id}/meetings | 성공, range-options의 남은 문제가 줄어듦 |
| 이미 범위에 든 문제를 다시 범위로 | POST /api/studies/{id}/meetings | 400 QUESTION_ALREADY_IN_RANGE |
| 두 모임이 같은 문제를 동시에 고름 | 범위 지정 요청 동시 두 번 | 하나만 성공 |
| 탈퇴한 구성원의 공동 복습 | 탈퇴 → POST /api/meetings/{id}/complete | 탈퇴한 사람의 복습일은 그대로 |
| O 기준 변경 후 기존 기록 | PUT .../result → GET /api/attempts/{id} | 당시 기준 그대로 |
| 풀이 중 O 기준 변경 | 제출 → 기준 변경 → 채점 | 제출 당시 기준 유지 |
| 중복 모임 완료 | POST /api/meetings/{id}/complete 동시 두 번 | 한 번만 반영 |
| 학습 시작 전 모임 취소 | DELETE /api/meetings/{id} → GET /api/studies/{id}/meetings/range-options | 그 모임의 문제가 다시 남은 문제로 나옴, 다른 범위에 없는 문제집은 inUse false |
| 학습 시작 후 모임 취소 | DELETE /api/meetings/{id} | 400 LEARNING_STARTED |
| 기존 복습일이 더 빠름 | POST /api/meetings/{id}/complete | 기존 날짜 유지 |

## 10. 정할 것

원본 명세의 미결정 목록입니다(다음 회의 12/11). 이 문서에서 임의로 확정하지 않습니다. 결정되면 관련 문서 본문에 반영하고 이 표에서 뺍니다.

결정되어 반영한 항목: 10-1 토큰 수명은 Access 30분·Refresh 14일, 로그인 성공 화면은 `/login/success` ([§0.2](#02-토큰), [§0.3](#03-프론트엔드-연결)), 10-9 개발은 Vite proxy·배포는 Nginx로 한 주소 ([§0.3](#03-프론트엔드-연결)), 10-10 Access Token은 프론트엔드 메모리·Refresh Token은 HttpOnly 쿠키 ([§0.2](#02-토큰)), 10-3 문제집 업로드 제한은 명세 제안(문제 1~200개, 1MB 이하) 그대로 ([§4](#4-문제집-보관함-기획서-63)), 10-8 모임 범위는 문제 단위이고 문제집은 다시 고를 수 있으며 같은 문제만 두 범위에 못 들어감 ([§5](#5-모임과-학습-범위-기획서-64-68)), 10-12 base package `com.recall` ([ARCHITECTURE.md §2](ARCHITECTURE.md#2-패키지-구조)), 10-2 소셜 로그인은 P0 Google + `/dev/login`, Naver·Kakao는 P1이고 제공자 콘솔 앱 등록은 A ([§2](#2-회원-oauth-로그인)), 10-11 Entity는 합쳐 쓰기 ([ARCHITECTURE.md §5](ARCHITECTURE.md#5-entity-방식)), 10-13 파일명 규칙 ([CODE_CONVENTIONS.md §3](CODE_CONVENTIONS.md#3-파일명-규칙)), 10-14 문제집 보관 관계는 A가 `problem_set.study_id`로 관리 ([ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약)).

| 번호 | 정할 것 | 명세의 제안 | 상태 |
| --- | --- | --- | --- |
| 10-4 | 올린 사람에게 보관함에서 정답을 보여 줄지 | 없음 | 미결정 |
| 10-5 | 공통 취약 문제의 정답률 기준값 | 0.5 이하 | 미결정 |
| 10-6 | 첫 답변 목록에 내 답 표시(`mine`) 여부 | 없음 | 미결정 |
| 10-7 | 모임 완료 시 안건마다 결과가 꼭 있어야 하는지. 기획서에는 "안건 없이 완료 불가" 조건이 없으므로, 정해지면 기획서 6.13에도 반영 | 결과는 선택, 안건은 필수 | 미결정 |

## 11. 문서 정리 중 발견한 확인 사항

공식 문서로 옮기면서 찾은 불일치와 누락입니다. 임의로 고치지 않고 표시만 하며, 정해지면 본문에 반영하고 이 표에서 뺍니다.

| 번호 | 내용 | 관련 위치 |
| --- | --- | --- |
| 11-5 | `meetingDate`는 "오늘 이후" — 오늘 포함 여부와 위반 시 오류 코드(`VALIDATION_ERROR`로 볼지)가 없다 | §5 |
| 11-6 | P1 API 4개(`invite-code`, `members/me` 탈퇴, 지난 모임 목록, 모임 상세)의 요청·응답 본문이 없다 | §3, §5 |
