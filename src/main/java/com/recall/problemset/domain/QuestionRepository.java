package com.recall.problemset.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 문제 조회는 다른 도메인에 넘길 문제집 정보(스터디, 제목)가 함께 필요하므로 문제집을 함께 불러옵니다(fetch join).
 */
public interface QuestionRepository {

    Question save(Question question);

    Optional<Question> findWithProblemSetById(Long id);

    /** 순서는 보장하지 않습니다. 없는 id는 결과에 없습니다. */
    List<Question> findAllWithProblemSetByIdIn(Collection<Long> ids);

    /** 문제집 안 순서({@code orderNo})대로 돌려줍니다. */
    List<Question> findAllWithProblemSetByProblemSetId(Long problemSetId);

    /** 문제집별 문제 수. 문제가 없는 문제집은 결과에 없습니다. */
    List<QuestionCount> countByProblemSetIds(Collection<Long> problemSetIds);
}
