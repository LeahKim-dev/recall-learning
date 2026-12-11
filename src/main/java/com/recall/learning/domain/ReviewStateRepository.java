package com.recall.learning.domain;

import java.util.Optional;

public interface ReviewStateRepository {

    ReviewState save(ReviewState reviewState);

    Optional<ReviewState> findByUserIdAndQuestionId(Long userId, Long questionId);
}
