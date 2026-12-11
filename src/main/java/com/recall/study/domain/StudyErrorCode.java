package com.recall.study.domain;

import com.recall.global.error.ErrorCode;
import org.springframework.http.HttpStatus;

/**
 * study 도메인의 오류 코드입니다 (docs/API_SPEC.md §0.4).
 *
 * <p>지금은 {@link com.recall.study.application.StudyAccessReader}가 던지는 권한 오류만 있습니다.
 * 스터디 API의 오류 코드는 구현하면서 추가합니다.
 */
public enum StudyErrorCode implements ErrorCode {

    NOT_STUDY_MEMBER(HttpStatus.FORBIDDEN, "스터디 구성원만 할 수 있습니다."),
    NOT_STUDY_LEADER(HttpStatus.FORBIDDEN, "스터디장만 할 수 있습니다.");

    private final HttpStatus status;
    private final String message;

    StudyErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    @Override
    public HttpStatus status() {
        return status;
    }

    @Override
    public String message() {
        return message;
    }
}
