package com.recall.learning.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReviewStateRepository {

    ReviewState save(ReviewState reviewState);

    Optional<ReviewState> findByUserIdAndQuestionId(Long userId, Long questionId);

    /** 그 문제에 대해 {@code userIds}가 가진 복습 상태. 상태가 없는 사용자는 결과에 없습니다. */
    List<ReviewState> findByQuestionIdAndUserIdIn(Long questionId, Collection<Long> userIds);
}
