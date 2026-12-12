# 협업 컨벤션

팀 공통 작업 규칙의 정본입니다. AI 코딩 도구 지침은 [AGENTS.md](../AGENTS.md)에 있으며, 형식 규칙은 이 문서를 따릅니다.
규칙을 바꾸려면 팀 협의 후 PR로 이 문서를 수정합니다.

## 1. 역할 분담

사람은 무엇을 할지 결정하고 결과를 검토·책임지며, AI는 승인된 작업을 실행합니다. 구체적인 작업 요청은 다음 멈춤 지점(Issue 등록 뒤, 커밋 전)까지의 실행 승인으로 봅니다.
AI가 승인 없이 하는 일과 사람이 판단하는 일의 전체 목록은 [AGENTS.md §4](../AGENTS.md#4-작업-권한)가 정본입니다.

| 구분 | 사람 ✍️ | AI / 자동화 🤖 |
| --- | --- | --- |
| Issue | 작업 요청·승인, 범위·완료 조건 결정 | 중복 확인, 템플릿 형식으로 생성·수정 |
| PR | "왜 이렇게 했나요 / 고민한 점" 검토·수정, 체크리스트 확인, 최종 리뷰와 병합 | PR 생성, 본문 작성("고민한 점"은 초안), 리뷰 의견 반영 |
| Issue Type·라벨 | `needs-discussion`, `blocked` 해제 판단 | Issue Type(템플릿·AI), 영역 라벨(PR 파일 경로), 자동화 실패 시 보완 |
| Projects | 일정 결정, 우선순위 지정·변경(사람이 정한 값이 우선) | Issue 생성 시 우선순위 판단·지정(§6), 등록·상태 이동(Projects Workflows·AI) |

## 2. 브랜치와 커밋

| 대상 | 형식 | 예시 |
| --- | --- | --- |
| Issue 제목 | 접두사 없이 할 일을 적습니다. 종류는 Issue Type으로 구분합니다 ([§5](#5-issue-type과-라벨)) | `로그인 API 구현` |
| 브랜치 | `<type>/<이슈번호>-<짧은-설명>` | `feat/12-login-api` |
| 커밋 | `<type>: <요약> (#<이슈번호>)` | `feat: 로그인 API 추가 (#12)` |
| PR 제목 | 커밋 형식과 동일 | `feat: 로그인 API 추가 (#12)` |

허용 type:

| type | 용도 |
| --- | --- |
| `feat` | 기능 추가 |
| `fix` | 버그 수정 |
| `refactor` | 동작 변화 없는 구조 개선 |
| `test` | 테스트 추가·수정 |
| `docs` | 문서 |
| `chore` | 빌드, 설정, CI 등 기타 작업 |

- 브랜치 설명은 영어 소문자와 `-`만 사용합니다.
- Issue의 완료 조건을 한 PR에서 모두 충족할 때만 **Development → Create a branch**를 사용합니다. 여기서 만든 브랜치의 PR은 Issue와 자동 연결됩니다. 부분 구현 브랜치는 아래 예시처럼 `git switch -c`로 만들고 Development에 연결하지 않습니다.
- 모든 작업은 Issue에서 시작합니다. 단, 초기 협업 환경 구성 작업은 예외로 이슈 번호 없이 진행했습니다.

```bash
git switch -c feat/12-login-api
git commit -m "feat: 로그인 API 추가 (#12)"
```

## 3. 작업 흐름

### 3-1. Issue 등록 — 사람이 요청, AI가 등록

1. 사람이 할 일과 완료 조건을 AI에게 요청합니다. 우선순위를 정했다면 함께 적습니다. 이 요청이 Issue 등록 승인입니다.
2. AI는 기존 Issue와 공식 문서를 확인해 중복이 없으면 템플릿(기능 / 버그 / 작업) 형식으로 Issue를 만들고, 템플릿에 맞는 Issue Type·담당자와 우선순위(§6 기준)를 지정한 뒤, 우선순위가 실제로 설정됐는지 조회해 확인하고 링크와 우선순위 근거를 보고합니다.
3. 사람은 등록된 범위와 완료 조건이 요청과 맞는지 확인하고, 다르면 고치도록 요청합니다. 사람이 확인하고 진행을 요청하기 전까지 AI는 구현을 시작하지 않습니다.

사람이 GitHub 화면에서 직접 등록할 때도 작업에 맞는 템플릿을 사용합니다(`blank_issues_enabled: false`). CLI로 만든 Issue에는 템플릿의 Issue Type이 자동으로 지정되지 않으므로 AI가 같은 Type을 지정합니다. Projects 자동 등록 조건은 §6을 참고합니다.

AI 요청 예시:

```
로그인 API 작업 Issue를 만들어줘. 우선순위는 P0.
완료 조건: Google 로그인 후 Refresh Token 쿠키 발급, /api/auth/refresh 동작, 테스트 통과
범위나 완료 조건이 애매해서 결과가 달라지는 부분만 질문해.
```

> 공개 저장소이므로 회의록 원문이나 개인정보를 그대로 붙여넣지 말고, 작업에 필요한 내용만 정리해서 전달합니다.

### 3-2. 작업

AI는 구현과 테스트를 마치면 커밋하기 전에 멈추고 변경 내용과 테스트 결과를 보고합니다. 사람이 확인한 뒤 커밋·Push·PR로 넘어갑니다.

AI 요청 예시:

```
이슈 #12 작업을 진행해줘. 구현과 테스트까지 하고, 커밋 전에 변경 내용을 보고해줘.
```

확인한 뒤:

```
확인했어. 커밋하고 PR까지 만들어줘.
```

급한 작업처럼 멈추지 않고 이어서 진행하려면 요청에 그렇게 적습니다.

```
이슈 #12 작업을 PR까지 한 번에 진행해줘.
```

### 3-3. PR 생성 — AI 작성 + 담당 개발자 확인

1. 사람이 구현 결과를 확인하면(이어서 진행하라는 요청이 있었다면 바로) AI가 커밋·Push하고 `gh pr create`로 PR을 만듭니다. 템플릿의 모든 항목을 채우되, **"왜 이렇게 했나요 / 고민한 점"은 초안**입니다.
2. 담당 개발자는 "고민한 점" 초안을 읽고 자신의 판단과 맞는지 확인·수정합니다. 이해하지 못한 내용이 남은 PR은 리뷰 요청 전에 AI에게 설명을 요청합니다.
3. 담당 개발자는 본문이 실제 diff·실행 결과와 맞는지 확인하고 체크리스트를 직접 체크합니다. AI는 체크리스트를 체크하지 않습니다.

### 3-4. Issue 연결 키워드

| 상황 | 키워드 | 병합 시 |
| --- | --- | --- |
| Issue의 **완료 조건을 모두** 충족 | `Closes #12` | 기본 브랜치에 병합하면 Issue 종료 |
| 일부만 구현 | `Refs #12` | 자동 종료 연결이 없으면 Issue 유지 |

부분 구현 PR을 병합하기 전에 본문과 병합될 커밋 메시지에 해당 Issue의 종료 키워드가 없는지, PR의 **Development**에 해당 Issue가 종료 대상으로 연결되어 있지 않은지 확인합니다. 이미 연결했다면 연결을 해제합니다. 본문을 `Refs`로 바꿔도 별도로 만든 연결은 남을 수 있습니다.

### 3-5. 리뷰와 병합

- 같은 저장소의 브랜치에서 PR을 열면 영역 라벨과 담당자(작성자, 담당자가 없을 때)가 자동으로 지정됩니다. 외부 Fork PR과 Bot PR에는 자동화가 실행되지 않으므로 필요하면 리뷰어가 직접 지정합니다.
- 작업에 필요한 검증 명령과 실제 결과를 PR에 적습니다. 미실행 항목은 이유와 함께 기록하고 통과로 표시하지 않습니다. 필요한 테스트가 실패하면 병합을 보류합니다. 작성자 외 팀원 1명 이상이 승인하고 필요한 검증을 통과한 뒤 **Squash merge**합니다.
- AI가 리뷰 의견을 반영할 때 바로 커밋할지, 커밋 전에 멈출지는 [AGENTS.md §4 진행 방식](../AGENTS.md#진행-방식)을 따릅니다.
- 병합은 사람이 합니다. AI는 PR을 병합하지 않습니다.

## 4. 병합 정책과 강제 수준

기본 브랜치(`main`)에는 저장소 Ruleset **Protect main**이 적용되어 있습니다(Active, 우회 허용 대상: Organization 관리자, PR을 통한 병합만).
아래 표의 "강제"는 GitHub 설정이 막는 규칙, "수동 준수"는 팀원이 직접 지키는 규칙입니다.

| 규칙 | 현재 상태 | 적용 위치 |
| --- | --- | --- |
| PR 없이 main에 Push 금지 | ✅ 강제 | Ruleset: Require a pull request before merging |
| 작성자 외 1명 이상 승인 | ✅ 강제 | Ruleset: 필수 승인 1명 (작성자 본인 승인은 인정되지 않음) |
| 새 커밋 Push 시 기존 승인 무효화 | ✅ 강제 | Ruleset: Dismiss stale approvals |
| 리뷰 대화 모두 해결 후 병합 | ✅ 강제 | Ruleset: Require conversation resolution |
| Squash merge만 허용 | ✅ 강제 | Ruleset 허용 병합 방식 + 저장소 설정 |
| 선형 이력 유지 | ✅ 강제 | Ruleset: Require linear history |
| main 강제 Push·삭제 금지 | ✅ 강제 | Ruleset: Block force pushes / Restrict deletions |
| 병합 후 브랜치 자동 삭제 | ✅ 강제 | 저장소 설정 |
| 테스트 통과 후 병합 | ✅ 강제 | Ruleset: Require status checks — `빌드와 테스트` (Backend CI, [DEVELOPMENT_SETUP.md §7](DEVELOPMENT_SETUP.md#7-ci)) |
| main 병합 후 CI 실행 | ✅ 자동 | Backend CI가 `main` Push마다 실행 |
| 병합 전 최신 main 반영 | ⚠️ 수동 준수 (공통 변경만) | Ruleset의 Require branches to be up to date는 끔. 아래 "병합 전후 확인"에 해당하는 PR만 반영 |
| main CI 실패 시 수정 우선 | ⚠️ 수동 준수 | 아래 "병합 전후 확인" |

Ruleset 변경은 팀 협의 대상([AGENTS.md §7](../AGENTS.md#7-중요-정책-변경은-팀-협의))이며, 바뀌면 이 표도 함께 수정합니다.
우회 허용 대상(Organization 관리자)은 필수 승인과 CI 없이도 병합할 수 있으므로, 긴급한 경우가 아니면 쓰지 않습니다.

### 병합 전후 확인

- **공통 변경은 병합 전에 최신 `main`을 반영하고 다시 검증합니다.** 공통 변경은 다음 파일을 바꾸는 PR입니다.
  - 공통 코드: `global/`, `build.gradle.kts`, `src/main/resources/application*.yml`
  - API 계약: 다른 도메인이 부르는 계약(application의 `*Reader`·`*Writer`·`OpenRangeReader`), [API_SPEC.md](API_SPEC.md)의 요청·응답·오류 코드
  - DB 스키마: `src/main/resources/db/migration/`
- 반영은 `git merge origin/main` 또는 PR 화면의 **Update branch**로 합니다. rebase와 강제 Push는 하지 않습니다.
- 재검증은 반영한 커밋에서 CI(`빌드와 테스트`)가 다시 통과하는 것으로 확인하고, PR에 반영 사실을 적습니다. 리뷰 승인 뒤에 반영해 새 커밋이 생기면 승인이 무효화되므로 다시 승인을 받습니다.
- **`main` 병합 뒤에도 CI가 실행됩니다.** `main`의 CI가 실패하면 다른 PR 병합보다 오류 해결을 먼저 합니다.
  - 실패를 일으킨 PR 작성자가 바로 수정 PR을 올리고, 빨리 고칠 수 없으면 원인 PR을 되돌리는(revert) PR을 올립니다.
  - 수정이 병합되어 `main` CI가 다시 통과할 때까지 다른 PR은 병합하지 않습니다.

## 5. Issue Type과 라벨

작업 종류는 Organization Issue Type으로, 작업 영역과 특성은 라벨로 관리합니다.

| Issue Type | 용도 | 템플릿 |
| --- | --- | --- |
| `Feature` | 기능 개발 | ✨ 기능 |
| `Bug` | 오류 수정 | 🐛 버그 |
| `Task` | 일반 작업, 문서, 환경 설정 | 🔧 작업 |

템플릿으로 등록하면 Type이 자동으로 지정됩니다.

| 라벨 | 붙이는 주체 | 언제 |
| --- | --- | --- |
| `backend` `frontend` `test` `docs` `infra` | labeler (자동) | PR에서 해당 경로 파일이 바뀌면 |
| `needs-discussion` | 사람 또는 AI | 팀 논의가 필요할 때 ([AGENTS.md §7](../AGENTS.md#7-중요-정책-변경은-팀-협의)에 해당하는 변경 포함) |
| `blocked` | 사람 또는 AI | 다른 작업 때문에 진행이 막혔을 때 |

- 작업 종류와 우선순위는 라벨로 만들지 않습니다. 종류는 Issue Type으로, 우선순위는 Organization Issue field / Projects의 Priority로 관리합니다.
- 담당 도메인 라벨은 기획 확정 후 정합니다.
- 라벨 정의는 [`scripts/setup-labels.sh`](../scripts/setup-labels.sh)가 정본입니다. 다시 실행해도 안전합니다(있으면 색·설명만 갱신).
- 영역 라벨 경로([`.github/labeler.yml`](../.github/labeler.yml))는 확정된 패키지 구조([ARCHITECTURE.md §2](ARCHITECTURE.md#2-패키지-구조))와 실제 파일 기준입니다.

## 6. GitHub Projects

[Recall Learning 보드](https://github.com/orgs/recall-dev-team/projects/1)에서 작업 상태·담당자·우선순위·일정을 관리합니다.

- Status: `Backlog` → `Ready` → `In progress` → `In review` → `Done`
- AI는 작업을 시작하면 `In progress`, PR을 만들면 `In review`로 옮깁니다. 토큰에 Project 쓰기 권한이 없으면 옮기지 않고 보고합니다.
- 자동 추가 워크플로는 활성화되어 있습니다. 지정된 저장소에서 필터에 맞는 Issue나 PR이 생성·갱신될 때 등록 대상이 됩니다.
- 자동 상태 변경은 이 Project에 등록된 항목이 해당 워크플로의 조건을 충족할 때 적용됩니다. 등록 시 `Backlog`, 종료·병합 시 `Done`으로 이동하는지는 Project의 **Workflows** 화면에서 대상 항목·조건·목표 상태를 확인하고 실제 항목으로 검증합니다.
- Issue와 PR은 같은 Project에 등록하고 `Issues` / `Pull Requests` View로 나누어 봅니다.
- Priority는 Organization Issue field `Priority`로 관리합니다. Project의 Priority는 이 필드와 연결되어 있어 같은 값을 보여 줍니다.

| Priority | 기준 | 예 |
| --- | --- | --- |
| P0 | MVP 필수 기능, 다른 작업이 기다리는 선행 작업 | API 명세 §1에서 P0인 API, 공통 오류 응답, 마이그레이션, 도메인 간 계약 |
| P1 | 중요하지만 핵심 개발 흐름을 막지 않는 작업 | API 명세 §1에서 P1인 API, 문서 보완 |
| P2 | 추가 기능, 개선 작업 | 리팩터링, 편의 기능, 협업 도구 개선 |

- Issue를 만들 때 AI가 공식 MVP 범위([API_SPEC.md §1](API_SPEC.md#1-전체-목록)의 우선순위 열), 개발 일정, 선행 작업과 의존 관계([ARCHITECTURE.md §6](ARCHITECTURE.md#6-의존-방향과-도메인-간-계약))를 보고 판단해 지정합니다.
- 요청에 Priority가 있으면 그 값을 씁니다. 팀원이 지정한 Priority는 AI가 바꾸지 않습니다.
- 판단 근거가 부족하면(예: 일정이나 MVP 포함 여부를 문서에서 알 수 없을 때) AI는 지정하기 전에 확인을 요청합니다.
- 지정한 뒤 실제 값을 조회해 확인합니다.

## 7. 민감정보

공개 저장소이므로 아래 내용은 커밋, Issue, PR, 커밋 메시지 어디에도 남기지 않습니다.

- 비밀번호, 토큰, API 키, DB 접속 정보 → 환경변수로 주입하고 `.env` 등은 커밋하지 않습니다.
- 개인 연락처(전화번호, 개인 이메일 등)
- Notion 내부 문서 원문
- 회의에서 누가 무슨 말을 했는지, 개인 일정·사정, 사람에 대한 평가
- 로그를 붙일 때는 토큰·개인정보를 지우고 붙입니다.

실수로 커밋했다면 즉시 팀에 알리고 해당 비밀값을 폐기(교체)합니다. 커밋을 지우는 것만으로는 충분하지 않습니다.

회의에서 정한 내용 중 공개해도 되는 것은 **무엇을 정했는지, 기술적인 이유, 결정한 역할(A/B/C)**만 요약해 Issue·PR에 적을 수 있습니다.

## 8. 기록

- 선택지와 결정, 이유는 Issue 댓글과 PR 본문의 "왜 이렇게 했나요 / 고민한 점"에 적습니다.
- AI의 제안·수행 결과와 사람의 결정을 구분해서 적습니다.
- 일일 개발 로그는 따로 쓰지 않아도 됩니다. 프로젝트가 끝나면 Issue와 PR을 모아 정리합니다.
- 회의에서 정한 내용은 [§7](#7-민감정보)의 기준에 맞게 적습니다.
