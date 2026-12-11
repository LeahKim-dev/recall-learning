package com.recall.learning.infrastructure;

import com.recall.learning.domain.ReviewState;
import com.recall.learning.domain.ReviewStateRepository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ReviewStateJpaRepository extends JpaRepository<ReviewState, Long>, ReviewStateRepository {

    @Override
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select r from ReviewState r where r.userId = :userId and r.questionId = :questionId")
    Optional<ReviewState> findForGrading(@Param("userId") Long userId, @Param("questionId") Long questionId);
}
