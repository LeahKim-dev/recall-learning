# 협업 컨벤션

팀 공통 작업 규칙의 정본입니다. AI 코딩 도구 지침은 [AGENTS.md](../AGENTS.md)에 있으며, 형식 규칙은 이 문서를 따릅니다.
규칙을 바꾸려면 팀 협의 후 PR로 이 문서를 수정합니다.

## 1. 역할 분담

| 구분 | 사람 ✍️ | AI / 자동화 🤖 |
| --- | --- | --- |
| Issue | 범위·완료 조건 결정, 최종 등록 | 템플릿에 맞춘 초안 작성 |
| PR | "왜 이렇게 했나요 / 고민한 점" 작성, 최종 리뷰와 병합 | 실제 diff 기반 변경 사항, 테스트 방법, 관련 Issue 작성 |
| 라벨 | `needs-discussion`, `blocked` | 종류(Issue Forms), 영역(PR 파일 경로) |
| Projects | 우선순위, 일정 | 등록·상태 이동(Projects Workflows) |

## 2. 브랜치와 커밋

| 대상 | 형식 | 예시 |
| --- | --- | --- |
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

### 3-1. Issue 등록 — 사람이 등록

1. 팀이 정한 내용을 AI에게 주고 **초안만** 받습니다.
2. 범위와 완료 조건을 직접 확인·수정합니다.
3. GitHub에서 템플릿(기능 / 버그 / 작업)을 골라 등록합니다. 템플릿에 지정된 종류 라벨이 붙습니다. Projects 자동 등록 조건은 §6을 참고합니다.

팀원은 Write 이상 권한으로 빈 Issue를 만들 수 있어도 작업에 맞는 템플릿을 사용합니다(`blank_issues_enabled: false`).

AI 요청 예시:

```
아래 내용으로 .github/ISSUE_TEMPLATE/feature.yml 형식에 맞춘 Issue 초안을 써줘.
등록하지 말고 마크다운으로만 보여줘. 범위나 완료 조건이 애매하면 추측하지 말고 질문해.

[정리된 요구사항]
-
```

> 공개 저장소이므로 회의록 원문이나 개인정보를 그대로 붙여넣지 말고, 작업에 필요한 내용만 정리해서 전달합니다.

### 3-2. 작업

AI 요청 예시:

```
이슈 #12 작업을 시작할 거야. gh issue view 12 로 내용을 읽고 작업 계획만 먼저 알려줘.
브랜치는 feat/12-<짧은-설명> 형식으로 만들어줘.
```

### 3-3. PR 생성 — AI 초안 + 사람 마무리

1. AI가 `gh pr create`로 PR을 만들고 **관련 Issue, 변경 사항, 테스트 방법 및 실행 결과**를 채웁니다.
2. **"왜 이렇게 했나요 / 고민한 점"은 작성자가 직접 씁니다.**
3. 작성자는 AI가 쓴 내용이 실제 diff·실행 결과와 맞는지 확인하고 체크리스트를 채웁니다.

AI 요청 예시:

```
현재 브랜치 변경 사항으로 PR을 만들어줘. (gh pr create)
- .github/PULL_REQUEST_TEMPLATE.md 형식 유지
- "관련 이슈", "변경 사항", "테스트 방법 및 실행 결과"만 채우고
- "왜 이렇게 했나요 / 고민한 점"은 비워둬. 만든 뒤 나한테 써달라고 알려줘.
- 실행하지 않은 테스트는 통과했다고 쓰지 마.
```

### 3-4. Issue 연결 키워드

| 상황 | 키워드 | 병합 시 |
| --- | --- | --- |
| Issue의 **완료 조건을 모두** 충족 | `Closes #12` | 기본 브랜치에 병합하면 Issue 종료 |
| 일부만 구현 | `Refs #12` | 자동 종료 연결이 없으면 Issue 유지 |

부분 구현 PR을 병합하기 전에 본문과 병합될 커밋 메시지에 해당 Issue의 종료 키워드가 없는지, PR의 **Development**에 해당 Issue가 종료 대상으로 연결되어 있지 않은지 확인합니다. 이미 연결했다면 연결을 해제합니다. 본문을 `Refs`로 바꿔도 별도로 만든 연결은 남을 수 있습니다.

### 3-5. 리뷰와 병합

- 같은 저장소의 브랜치에서 PR을 열면 영역 라벨과 담당자(작성자, 담당자가 없을 때)가 자동으로 지정됩니다. 외부 Fork PR과 Bot PR에는 자동화가 실행되지 않으므로 필요하면 리뷰어가 직접 지정합니다.
- 작업에 필요한 검증 명령과 실제 결과를 PR에 적습니다. 미실행 항목은 이유와 함께 기록하고 통과로 표시하지 않습니다. 필요한 테스트가 실패하면 병합을 보류합니다. 작성자 외 팀원 1명 이상이 승인하고 필요한 검증을 통과한 뒤 **Squash merge**합니다.
- 병합은 사람이 합니다. AI는 PR을 병합하지 않습니다.

## 4. 병합 정책과 강제 수준

기본 브랜치(`main`)에는 저장소 Ruleset **Protect main**이 적용되어 있습니다(Active, 우회 허용 대상 없음).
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
| 테스트 통과 후 병합 | ⚠️ 수동 준수 | 테스트 CI가 없어 필수 상태 체크 미설정. CI 도입 후 Ruleset에 추가 가능 |

Ruleset 변경은 팀 협의 대상([AGENTS.md §7](../AGENTS.md#7-중요-정책-변경은-팀-협의))이며, 바뀌면 이 표도 함께 수정합니다.

## 5. 라벨

| 라벨 | 붙이는 주체 | 언제 |
| --- | --- | --- |
| `feature` `bug` `task` | Issue Forms (자동) | 템플릿을 고르면 |
| `backend` `frontend` `test` `docs` `infra` | labeler (자동) | PR에서 해당 경로 파일이 바뀌면 |
| `needs-discussion` | 사람 | 팀 논의가 필요할 때 |
| `blocked` | 사람 | 다른 작업 때문에 진행이 막혔을 때 |

- 우선순위는 라벨로 만들지 않습니다. Organization Issue field / Projects의 Priority로 관리합니다.
- 담당 도메인 라벨은 기획 확정 후 정합니다.
- 라벨 정의는 [`scripts/setup-labels.sh`](../scripts/setup-labels.sh)가 정본입니다. 다시 실행해도 안전합니다(있으면 색·설명만 갱신).
- 영역 라벨 경로([`.github/labeler.yml`](../.github/labeler.yml))는 **예상 구조 기준**입니다. 패키지 구조가 확정되면 다시 검토합니다.

## 6. GitHub Projects

[Recall Learning 보드](https://github.com/orgs/recall-dev-team/projects/1)에서 작업 상태·담당자·우선순위·일정을 관리합니다.

- Status: `Backlog` → `Ready` → `In progress` → `In review` → `Done`
- 자동 추가 워크플로는 활성화되어 있습니다. 지정된 저장소에서 필터에 맞는 Issue나 PR이 생성·갱신될 때 등록 대상이 됩니다.
- 자동 상태 변경은 이 Project에 등록된 항목이 해당 워크플로의 조건을 충족할 때 적용됩니다. 등록 시 `Backlog`, 종료·병합 시 `Done`으로 이동하는지는 Project의 **Workflows** 화면에서 대상 항목·조건·목표 상태를 확인하고 실제 항목으로 검증합니다.
- Issue와 PR은 같은 Project에 등록하고 `Issues` / `Pull Requests` View로 나누어 봅니다.
- Priority는 Organization Issue field `Priority`의 P0(필수·선행) / P1(중요) / P2(선택)로 관리합니다. Project의 Priority는 이 필드와 연결되어 있어 같은 값을 보여 줍니다.

## 7. 민감정보

공개 저장소이므로 아래 내용은 커밋, Issue, PR, 커밋 메시지 어디에도 남기지 않습니다.

- 비밀번호, 토큰, API 키, DB 접속 정보 → 환경변수로 주입하고 `.env` 등은 커밋하지 않습니다.
- 개인 연락처(전화번호, 개인 이메일 등)
- 비공개 회의 내용, Notion 내부 문서 원문
- 로그를 붙일 때는 토큰·개인정보를 지우고 붙입니다.

실수로 커밋했다면 즉시 팀에 알리고 해당 비밀값을 폐기(교체)합니다. 커밋을 지우는 것만으로는 충분하지 않습니다.
