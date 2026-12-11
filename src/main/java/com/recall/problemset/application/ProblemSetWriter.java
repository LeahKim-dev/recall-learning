package com.recall.problemset.application;

import java.util.Collection;
import org.springframework.stereotype.Component;

/**
 * meeting에 제공하는 problemset 계약: 문제집 사용 표시({@code problem_set.in_use}) (docs/ARCHITECTURE.md §6).
 *
 * <p>meeting이 모임 범위를 정하거나 바꾸거나 모임을 취소할 때 부릅니다. 범위는 문제 단위이므로 범위에 든 문제의 문제집을 켜고,
 * 그 문제집의 문제가 어느 범위에도 남지 않았을 때만 끕니다. 어느 범위에 남았는지는 meeting만 알므로 그 판단은 부르는 쪽이 합니다
 * (docs/API_SPEC.md §5).
 *
 * <p>공통 규칙: 권한은 부르는 쪽이 먼저 확인하고, 이 계약은 다시 확인하지 않습니다. 새 트랜잭션을 열지 않고
 * 부르는 쪽 트랜잭션에 참여합니다.
 *
 * <p>아직 구현 전입니다. 구현이 완성되기 전에는 meeting이 테스트에서 {@code @MockitoBean}으로 바꿔 넣고 개발합니다.
 * 구현 전에 부르면 {@link UnsupportedOperationException}이 납니다.
 */
@Component
public class ProblemSetWriter {

    /** 문제집들을 사용 중으로 표시합니다. */
    public void markInUse(Collection<Long> problemSetIds) {
        throw notImplemented();
    }

    /** 문제집들의 사용 중 표시를 끕니다. */
    public void unmarkInUse(Collection<Long> problemSetIds) {
        throw notImplemented();
    }

    private UnsupportedOperationException notImplemented() {
        return new UnsupportedOperationException("ProblemSetWriter는 아직 구현 전입니다.");
    }
}
