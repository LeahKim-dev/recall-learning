package com.recall.learning.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AttemptRepository {

    Attempt save(Attempt attempt);

    Optional<Attempt> findById(Long id);

    /**
     * {@code userIds}의 첫 풀이 중 채점 완료만 문제별로 집계합니다. 푼 사람이 없는 문제는 결과에 없습니다.
     * answer 같은 TEXT 컬럼은 읽지 않습니다.
     */
    List<FirstAttemptCount> aggregateGradedFirstAttempts(Collection<Long> questionIds, Collection<Long> userIds);

    /** {@code userIds}의 첫 풀이 채점 완료 수를 사용자별로 셉니다. 한 건도 없는 사용자는 결과에 없습니다. */
    List<MemberCompletedCount> countGradedFirstAttemptsByUser(Collection<Long> questionIds, Collection<Long> userIds);

    /** 그 문제들에 제출 기록이 하나라도 있는지(채점 전·탈퇴자 포함). */
    boolean existsByQuestionIdIn(Collection<Long> questionIds);
}
