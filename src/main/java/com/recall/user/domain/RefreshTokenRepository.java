package com.recall.user.domain;

import java.time.LocalDateTime;

public interface RefreshTokenRepository {

    RefreshToken save(RefreshToken refreshToken);

    /** 그 사용자의 토큰 중 {@code now}보다 먼저 만료된 것을 지웁니다. */
    void deleteByUserIdAndExpiresAtBefore(Long userId, LocalDateTime now);
}
