package com.recall.study.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/**
 * 권한 오류 코드가 API 명세의 상태와 코드 문자열과 같은지 확인합니다 (docs/API_SPEC.md §0.4).
 */
class StudyErrorCodeTest {

    @Test
    void notStudyMemberIsForbidden() {
        assertThat(StudyErrorCode.NOT_STUDY_MEMBER.status()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(StudyErrorCode.NOT_STUDY_MEMBER.code()).isEqualTo("NOT_STUDY_MEMBER");
    }

    @Test
    void notStudyLeaderIsForbiddenWithSpecMessage() {
        assertThat(StudyErrorCode.NOT_STUDY_LEADER.status()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(StudyErrorCode.NOT_STUDY_LEADER.code()).isEqualTo("NOT_STUDY_LEADER");
        assertThat(StudyErrorCode.NOT_STUDY_LEADER.message()).isEqualTo("스터디장만 할 수 있습니다.");
    }
}
