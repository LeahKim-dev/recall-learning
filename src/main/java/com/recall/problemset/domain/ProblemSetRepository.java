package com.recall.problemset.domain;

import java.util.List;
import java.util.Optional;

public interface ProblemSetRepository {

    ProblemSet save(ProblemSet problemSet);

    Optional<ProblemSet> findById(Long id);

    List<ProblemSet> findAllById(Iterable<Long> ids);
}
