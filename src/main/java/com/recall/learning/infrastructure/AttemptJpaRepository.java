package com.recall.learning.infrastructure;

import com.recall.learning.domain.Attempt;
import com.recall.learning.domain.AttemptRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface AttemptJpaRepository extends JpaRepository<Attempt, Long>, AttemptRepository {
}
