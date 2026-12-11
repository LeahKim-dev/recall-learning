package com.recall.problemset.application;

import com.recall.problemset.application.dto.QuestionInfo;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * 다른 도메인에 제공하는 problemset 계약: 문제 읽기 (docs/ARCHITECTURE.md §6).
 *
 * <p>learning(오늘의 학습)과 meeting(토론 후보, 모임 범위 지정)이 부릅니다.
 *
 * <p>공통 규칙: 권한은 부르는 쪽이 먼저 확인하고, 이 계약은 다시 확인하지 않습니다. 새 트랜잭션을 열지 않고
 * 부르는 쪽 트랜잭션에 참여합니다. 결과가 없으면 예외 대신 {@link Optional#empty()} 또는 빈 목록을 돌려줍니다.
 *
 * <p>아직 구현 전입니다. 구현이 완성되기 전에는 부르는 쪽이 테스트에서 {@code @MockitoBean}으로 바꿔 넣고 개발합니다.
 * 구현 전에 부르면 {@link UnsupportedOperationException}이 납니다.
 */
@Component
public class QuestionReader {

    /** 문제 하나. 없으면 {@link Optional#empty()}입니다. */
    public Optional<QuestionInfo> getQuestion(Long questionId) {
        throw notImplemented();
    }

    /**
     * 여러 문제를 요청 순서대로 돌려줍니다. 없는 id는 예외 없이 결과에서 빠지므로, 부르는 쪽은 돌려받은 개수가 요청보다 적으면
     * 없는 문제가 섞였다고 판단합니다.
     */
    public List<QuestionInfo> getQuestions(List<Long> questionIds) {
        throw notImplemented();
    }

    /** 문제집 안의 문제를 문제집 안 순서대로 돌려줍니다. 없는 문제집이면 빈 목록입니다. */
    public List<QuestionInfo> questionsOf(Long problemSetId) {
        throw notImplemented();
    }

    private UnsupportedOperationException notImplemented() {
        return new UnsupportedOperationException("QuestionReader는 아직 구현 전입니다.");
    }
}
