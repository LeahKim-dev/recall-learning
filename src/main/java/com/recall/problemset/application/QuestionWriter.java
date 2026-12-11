package com.recall.problemset.application;

import org.springframework.stereotype.Component;

/**
 * meeting에 제공하는 problemset 계약: O 기준 변경 (docs/ARCHITECTURE.md §6).
 *
 * <p>공통 규칙: 권한은 부르는 쪽이 먼저 확인하고, 이 계약은 다시 확인하지 않습니다. 새 트랜잭션을 열지 않고
 * 부르는 쪽 트랜잭션에 참여합니다.
 *
 * <p>아직 구현 전입니다. 구현이 완성되기 전에는 meeting이 테스트에서 {@code @MockitoBean}으로 바꿔 넣고 개발합니다.
 * 구현 전에 부르면 {@link UnsupportedOperationException}이 납니다.
 */
@Component
public class QuestionWriter {

    /** 문제의 O 기준을 {@code newCriterion}으로 바꿉니다. */
    public void changeCriterion(Long questionId, String newCriterion) {
        throw notImplemented();
    }

    private UnsupportedOperationException notImplemented() {
        return new UnsupportedOperationException("QuestionWriter는 아직 구현 전입니다.");
    }
}
