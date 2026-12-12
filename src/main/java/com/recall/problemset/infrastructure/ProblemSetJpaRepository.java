package com.recall.problemset.infrastructure;

import com.recall.problemset.domain.ProblemSet;
import com.recall.problemset.domain.ProblemSetRepository;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProblemSetJpaRepository extends JpaRepository<ProblemSet, Long>, ProblemSetRepository {
}
