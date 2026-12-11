package com.recall.learning.application;

import com.recall.learning.application.dto.FirstAttemptStatInfo;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * meeting에 제공하는 learning 계약: 첫 풀이 통계, 범위 진행 현황, 학습 시작 여부 (docs/ARCHITECTURE.md §6).
 *
 * <p>공통 규칙: 권한은 부르는 쪽이 먼저 확인하고, 이 계약은 다시 확인하지 않습니다. 새 트랜잭션을 열지 않고
 * 부르는 쪽 트랜잭션에 참여합니다. 통계는 활동 중인(ACTIVE) 구성원의 기록만 세며, {@link #hasAnyAttempt}만 예외입니다.
 *
 * <p>아직 구현 전입니다. 구현이 완성되기 전에는 meeting이 테스트에서 {@code @MockitoBean}으로 바꿔 넣고 개발합니다.
 * 구현 전에 부르면 {@link UnsupportedOperationException}이 납니다.
 */
@Component
public class LearningStatReader {

    /** 문제별 첫 풀이 집계({@code questionIds} 순서). 푼 사람이 없는 문제도 0으로 포함합니다. */
    public List<FirstAttemptStatInfo> firstAttemptStats(Long studyId, List<Long> questionIds) {
        throw notImplemented();
    }

    /** 구성원별 첫 풀이 채점 완료 수(userId → 완료 수). 활동 중인 구성원은 0이어도 모두 포함합니다. */
    public Map<Long, Integer> completedCountByMember(Long studyId, List<Long> questionIds) {
        throw notImplemented();
    }

    /**
     * 제출 기록이 하나라도 있는지. 모임 범위 변경·취소의 {@code LEARNING_STARTED} 판단에 씁니다.
     * 채점 전 풀이와 탈퇴한 사람의 풀이도 셉니다.
     */
    public boolean hasAnyAttempt(List<Long> questionIds) {
        throw notImplemented();
    }

    private UnsupportedOperationException notImplemented() {
        return new UnsupportedOperationException("LearningStatReader는 아직 구현 전입니다.");
    }
}
