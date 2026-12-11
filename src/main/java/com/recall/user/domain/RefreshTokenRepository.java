package com.recall.user.domain;

import java.time.LocalDateTime;

public interface RefreshTokenRepository {

    RefreshToken save(RefreshToken refreshToken);

    /**
     * 그 사용자의 토큰 중 {@code now}보다 먼저 만료된 것을 쿼리 한 번으로 지웁니다.
     *
     * <p>조회 후 한 건씩 지우면 같은 사용자의 로그인이 동시에 올 때 이미 지워진 행을 다시 지우려다 실패할 수 있습니다.
     */
    void purgeExpiredTokens(Long userId, LocalDateTime now);
}
