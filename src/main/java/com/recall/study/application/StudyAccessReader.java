package com.recall.study.application;

import com.recall.study.application.dto.MembershipInfo;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * 다른 도메인에 제공하는 study 계약: 구성원·스터디장 확인, 소속 스터디, 활동 중인 구성원 목록 (docs/ARCHITECTURE.md §6).
 *
 * <p>공통 규칙: 새 트랜잭션을 열지 않고 부르는 쪽 트랜잭션에 참여합니다. 결과가 없으면 예외 대신
 * {@link Optional#empty()} 또는 빈 목록을 돌려주며, 예외를 던지는 것은 {@code require~} 메서드뿐입니다.
 *
 * <p>아직 구현 전입니다. 시그니처를 먼저 두어 다른 도메인이 이 클래스를 주입받고, 테스트에서는
 * {@code @MockitoBean}으로 바꿔 넣어 개발할 수 있게 합니다. 구현 전에 부르면 {@link UnsupportedOperationException}이 납니다.
 */
@Component
public class StudyAccessReader {

    /**
     * {@code userId}가 {@code studyId}의 활동 중인 구성원인지 확인합니다.
     *
     * @throws com.recall.global.error.BusinessException 구성원이 아니면 403 {@code NOT_STUDY_MEMBER}
     */
    public void requireMember(Long userId, Long studyId) {
        throw notImplemented();
    }

    /**
     * {@code userId}가 {@code studyId}의 스터디장인지 확인합니다.
     *
     * @throws com.recall.global.error.BusinessException 스터디장이 아니면 403 {@code NOT_STUDY_LEADER}
     */
    public void requireLeader(Long userId, Long studyId) {
        throw notImplemented();
    }

    /** 사용자가 속한 스터디의 id. 경로에 studyId가 없는 API(예: {@code GET /api/learning/today})가 씁니다. 없으면 empty. */
    public Optional<Long> currentStudyId(Long userId) {
        throw notImplemented();
    }

    /** 사용자가 속한 스터디의 이름과 역할. {@code GET /api/users/me}가 씁니다. 없으면 empty. */
    public Optional<MembershipInfo> currentMembership(Long userId) {
        throw notImplemented();
    }

    /** 스터디의 활동 중인(ACTIVE) 구성원 id 목록. 없으면 빈 목록. */
    public List<Long> activeMemberIds(Long studyId) {
        throw notImplemented();
    }

    private UnsupportedOperationException notImplemented() {
        return new UnsupportedOperationException("StudyAccessReader는 아직 구현 전입니다.");
    }
}
