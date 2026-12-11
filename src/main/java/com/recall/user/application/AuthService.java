package com.recall.user.application;

import com.recall.global.error.BusinessException;
import com.recall.global.error.GlobalErrorCode;
import com.recall.user.application.dto.TokenIssueResult;
import com.recall.user.domain.AccessTokenIssuer;
import com.recall.user.domain.RefreshToken;
import com.recall.user.domain.RefreshTokenRepository;
import com.recall.user.domain.User;
import com.recall.user.domain.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 로그인 토큰 발급을 맡습니다 (docs/API_SPEC.md §0.2, §2). 개발용 로그인과 OAuth 로그인이 같은 발급 로직을 씁니다.
 */
@Service
public class AuthService {

    /** Refresh Token 원문 길이(바이트). 256비트라 추측할 수 없습니다. */
    private static final int REFRESH_TOKEN_BYTES = 32;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AccessTokenIssuer accessTokenIssuer;
    private final Clock clock;
    private final Duration refreshTokenValidity;
    // 일반 Random은 다음 값을 예측할 수 있어 토큰에 쓰지 않는다
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       AccessTokenIssuer accessTokenIssuer,
                       Clock clock,
                       @Value("${jwt.refresh-token-validity}") Duration refreshTokenValidity) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.accessTokenIssuer = accessTokenIssuer;
        this.clock = clock;
        this.refreshTokenValidity = refreshTokenValidity;
    }

    /**
     * 개발용 로그인입니다. 있는 사용자로 바로 토큰을 발급합니다 (local 프로필 전용 {@code /dev/login}).
     *
     * @throws BusinessException 없는 사용자면 404 {@code NOT_FOUND}
     */
    @Transactional
    public TokenIssueResult devLogin(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(GlobalErrorCode.NOT_FOUND));
        return login(user);
    }

    private TokenIssueResult login(User user) {
        LocalDateTime now = LocalDateTime.now(clock);
        user.recordLogin(now);
        // 만료된 토큰이 쌓이지 않도록 로그인할 때 그 사용자 것을 함께 지운다 (docs/ERD.md §3.1)
        refreshTokenRepository.purgeExpiredTokens(user.getId(), now);

        String refreshToken = newRefreshToken();
        refreshTokenRepository.save(RefreshToken.issue(user, hash(refreshToken), now.plus(refreshTokenValidity)));

        return new TokenIssueResult(accessTokenIssuer.createAccessToken(user.getId()),
                accessTokenIssuer.accessTokenValiditySeconds(), refreshToken, refreshTokenValidity);
    }

    private String newRefreshToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Refresh Token 원문의 SHA-256 해시(16진수 64자). DB에는 이 값만 저장합니다. */
    static String hash(String refreshToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(refreshToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            // 모든 Java 구현은 SHA-256을 제공해야 하므로 여기에 오지 않는다
            throw new IllegalStateException(e);
        }
    }
}
