package com.recall.meeting.application;

import com.recall.meeting.application.dto.CurrentRangeInfo;
import com.recall.meeting.application.dto.PreviousRangeQuestionInfo;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * learning에 제공하는 meeting 계약: 학습할 수 있는(열린) 범위 (docs/ARCHITECTURE.md §6).
 *
 * <p>공통 규칙: 권한은 부르는 쪽이 먼저 확인하고, 이 계약은 다시 확인하지 않습니다. 새 트랜잭션을 열지 않으며,
 * 결과가 없으면 예외 대신 {@link Optional#empty()} 또는 빈 목록을 돌려줍니다.
 *
 * <p>아직 구현 전입니다. 구현이 완성되기 전에는 learning이 테스트에서 {@code @MockitoBean}으로 바꿔 넣고 개발합니다.
 * 구현 전에 부르면 {@link UnsupportedOperationException}이 납니다.
 */
@Component
public class OpenRangeReader {

    /** 진행 중인 모임과 범위 문제(범위 순서). 진행 중인 모임이 없으면 empty. */
    public Optional<CurrentRangeInfo> currentRange(Long studyId) {
        throw notImplemented();
    }

    /** 이전(완료된) 모임 범위의 문제(범위 순서)와 그 모임. 없으면 빈 목록. */
    public List<PreviousRangeQuestionInfo> previousRangeQuestions(Long studyId) {
        throw notImplemented();
    }

    /** 현재·이전 범위에 들어간 문제인가. */
    public boolean isOpen(Long studyId, Long questionId) {
        throw notImplemented();
    }

    private UnsupportedOperationException notImplemented() {
        return new UnsupportedOperationException("OpenRangeReader는 아직 구현 전입니다.");
    }
}
