#!/usr/bin/env bash
# 팀 공통 라벨을 만듭니다. 이미 있으면 색과 설명만 갱신하므로 여러 번 실행해도 안전합니다.
# 기존 라벨(GitHub 기본 라벨 포함)은 삭제하지 않습니다.
#
# 사용법: gh auth login 후 저장소 폴더에서
#   bash scripts/setup-labels.sh                     # 현재 폴더의 저장소
#   bash scripts/setup-labels.sh owner/repo          # 저장소 지정
set -euo pipefail

if ! command -v gh >/dev/null 2>&1; then
  echo "gh(GitHub CLI)가 필요합니다: https://cli.github.com" >&2
  exit 1
fi

repo_args=()
if [[ $# -ge 1 ]]; then
  repo_args=(--repo "$1")
fi

create() {
  gh label create "$1" --color "$2" --description "$3" --force ${repo_args[@]+"${repo_args[@]}"}
  echo "  ✔ $1"
}

# 종류: Issue Forms가 자동으로 붙임
create feature          "a2eeef" "새 기능"
create bug              "d73a4a" "버그"
create task             "c5def5" "리팩토링, 설정, 문서, 테스트 등 기능이 아닌 작업"

# 영역: labeler가 PR 파일 경로를 보고 자동으로 붙임
create backend          "0e8a16" "백엔드 변경"
create frontend         "1d76db" "프론트엔드 변경"
create test             "bfd4f2" "테스트 변경"
create docs             "0075ca" "문서 변경"
create infra            "5319e7" "CI, 빌드 스크립트, 배포·개발환경 변경"

# 판단: 사람이 직접 붙임
create needs-discussion "fbca04" "팀 논의가 필요함"
create blocked          "b60205" "다른 작업 때문에 진행 불가"

# 우선순위(P0/P1/P2)는 Organization Issue field로 관리하므로 라벨을 만들지 않습니다.
echo "✅ 라벨 설정 완료"
