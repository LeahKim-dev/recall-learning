package com.recall.learning.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReviewStateRepository {

    ReviewState save(ReviewState reviewState);

    Optional<ReviewState> findByUserIdAndQuestionId(Long userId, Long questionId);

    /**
     * 채점하려고 읽습니다. 낙관적 락 {@code OPTIMISTIC_FORCE_INCREMENT}로 읽어, 값이 안 바뀌는 채점(같은 날 X를 또 채점 등)도
     * 커밋할 때 {@code version}이 올라갑니다. 같은 풀이를 동시에 채점하면 한쪽은 낙관적 락 충돌로 실패합니다.
     * 트랜잭션 안에서 불러야 합니다. {@link #findByUserIdAndQuestionId}의 동작은 그대로입니다.
     */
    Optional<ReviewState> findForGrading(Long userId, Long questionId);

    /** 그 문제에 대해 {@code userIds}가 가진 복습 상태. 상태가 없는 사용자는 결과에 없습니다. */
    List<ReviewState> findByQuestionIdAndUserIdIn(Long questionId, Collection<Long> userIds);
}
