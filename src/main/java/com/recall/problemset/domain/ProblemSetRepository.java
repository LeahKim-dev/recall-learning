package com.recall.problemset.domain;

import java.util.List;
import java.util.Optional;

public interface ProblemSetRepository {

    ProblemSet save(ProblemSet problemSet);

    Optional<ProblemSet> findById(Long id);

    List<ProblemSet> findAllById(Iterable<Long> ids);

    /** 스터디 보관함의 문제집. 최근에 올린 것부터 돌려줍니다. */
    List<ProblemSet> findAllByStudyIdOrderByIdDesc(Long studyId);
}
