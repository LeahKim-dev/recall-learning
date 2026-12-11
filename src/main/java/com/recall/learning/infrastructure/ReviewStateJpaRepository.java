package com.recall.learning.infrastructure;

import com.recall.learning.domain.ReviewState;
import com.recall.learning.domain.ReviewStateRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReviewStateJpaRepository extends JpaRepository<ReviewState, Long>, ReviewStateRepository {
}
