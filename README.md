# recall-learning
복습과 스터디 모임을 연결하는 인출 학습 서비스

> 개발 문서는 항목마다 **확정 / 제안 / 미결정**을 구분해 적습니다. 미결정 항목은 [API 명세 §10](docs/API_SPEC.md#10-정할-것)에 모아 둡니다.

## 개요

| 항목 | 내용 |
| --- | --- |
| 개발 기간 | 2026.12.09 ~ 2026.12.17 |
| 팀 | 백엔드 개발자 3명 |
| 기술 스택 | Java 21, Spring Boot, Spring Data JPA, MySQL, React ([상세](docs/DEVELOPMENT_SETUP.md#1-기술-스택)) |
| 작업 보드 | [GitHub Projects — Recall Learning](https://github.com/orgs/recall-dev-team/projects/1) |

## 정보는 어디에 있나요

같은 정보를 여러 곳에서 관리하지 않습니다. 아래 표에 적힌 곳이 해당 정보의 정본입니다.

| 위치 | 관리하는 정보 |
| --- | --- |
| Notion (팀 내부) | 서비스 기획, 팀 협의 및 의사결정, 팀원과 역할, 개발 일정, 회의록 |
| GitHub 저장소 | 확정된 개발 명세, 소스 코드, 코드·협업 컨벤션, AI 개발 지침 |
| GitHub Issue / PR | 작업 단위 정의, 코드 변경과 리뷰 기록 |
| GitHub Projects | 작업 상태, 담당자, 우선순위, 일정 |

이 저장소는 **공개 저장소**입니다. Notion 링크, 회의록 원문, 개인 연락처, 비밀번호·API 키 등 민감정보를 커밋하거나 Issue/PR에 적지 않습니다.

## 개발 문서

| 문서 | 내용 |
| --- | --- |
| [docs/DEVELOPMENT_SETUP.md](docs/DEVELOPMENT_SETUP.md) | 기술 스택, 초기 설정안, 환경 변수, 실행 방법, CI, 온보딩 (처음이라면 여기부터) |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 패키지 구조, 계층 규칙, 의존 방향, 도메인 간 계약 |
| [docs/CODE_CONVENTIONS.md](docs/CODE_CONVENTIONS.md) | 파일명 규칙, 도메인별 파일 구성, 테스트 |
| [docs/API_SPEC.md](docs/API_SPEC.md) | API 요청·응답, 오류 코드, 검증 계획, 미결정 목록 |
| [docs/ERD.md](docs/ERD.md) | 엔티티, ERD, 고유 제약, 인덱스 |

## 협업 문서

- [docs/CONVENTIONS.md](docs/CONVENTIONS.md) — 작업 흐름, 브랜치·커밋·PR 규칙, 라벨, 병합 정책
- [AGENTS.md](AGENTS.md) — AI 코딩 도구 공통 지침 (정본)
- [CLAUDE.md](CLAUDE.md) — Claude Code용 진입점 (`AGENTS.md`를 참조)
