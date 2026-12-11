package com.recall.user.application;

import java.util.Collection;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 다른 도메인에 제공하는 user 계약: 닉네임 조회 (docs/ARCHITECTURE.md §6).
 *
 * <p>study(구성원 목록), problemset(보관함 {@code uploaderNickname}), meeting(학습 현황 {@code members[].nickname})이 부릅니다.
 *
 * <p>공통 규칙: 권한은 부르는 쪽이 먼저 확인하고, 이 계약은 다시 확인하지 않습니다. 새 트랜잭션을 열지 않고
 * 부르는 쪽 트랜잭션에 참여합니다. 결과가 없으면 예외 대신 빈 결과를 돌려줍니다.
 *
 * <p>아직 구현 전입니다. 구현이 완성되기 전에는 부르는 쪽이 테스트에서 {@code @MockitoBean}으로 바꿔 넣고 개발합니다.
 * 구현 전에 부르면 {@link UnsupportedOperationException}이 납니다.
 */
@Component
public class UserProfileReader {

    /** userId → 닉네임. 없는 id는 결과에서 빠집니다. */
    public Map<Long, String> nicknames(Collection<Long> userIds) {
        throw notImplemented();
    }

    private UnsupportedOperationException notImplemented() {
        return new UnsupportedOperationException("UserProfileReader는 아직 구현 전입니다.");
    }
}
