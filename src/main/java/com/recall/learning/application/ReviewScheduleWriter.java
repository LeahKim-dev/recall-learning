package com.recall.learning.application;

import java.time.LocalDate;
import org.springframework.stereotype.Component;

/**
 * meeting에 제공하는 learning 계약: 공동 복습 반영 (docs/ARCHITECTURE.md §6).
 *
 * <p>공통 규칙: 권한은 부르는 쪽이 먼저 확인하고, 이 계약은 다시 확인하지 않습니다. 새 트랜잭션을 열지 않고
 * 모임 완료 트랜잭션에 참여합니다. 그래야 일부 구성원에게만 반영되는 일이 없습니다.
 *
 * <p>아직 구현 전입니다. 구현이 완성되기 전에는 meeting이 테스트에서 {@code @MockitoBean}으로 바꿔 넣고 개발합니다.
 * 구현 전에 부르면 {@link UnsupportedOperationException}이 납니다.
 */
@Component
public class ReviewScheduleWriter {

    /**
     * 그 문제의 복습 상태가 있는 활동 중인(ACTIVE) 구성원의 다음 복습일을 {@code min(기존, latest)}로 바꿉니다. 단계는 유지합니다.
     *
     * @return 다음 복습일이 바뀐 인원 수
     */
    public int pullForwardReview(Long studyId, Long questionId, LocalDate latest) {
        throw notImplemented();
    }

    private UnsupportedOperationException notImplemented() {
        return new UnsupportedOperationException("ReviewScheduleWriter는 아직 구현 전입니다.");
    }
}
