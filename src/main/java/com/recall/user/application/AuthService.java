package com.recall.user.application;

import com.recall.global.error.BusinessException;
import com.recall.global.error.GlobalErrorCode;
import com.recall.user.application.dto.TokenIssueResult;
import com.recall.user.application.dto.TokenResponse;
import com.recall.user.domain.AccessTokenIssuer;
import com.recall.user.domain.RefreshToken;
import com.recall.user.domain.RefreshTokenRepository;
import com.recall.user.domain.User;
import com.recall.user.domain.UserErrorCode;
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
 * 로그인 토큰 발급·재발급·폐기를 맡습니다 (docs/API_SPEC.md §0.2, §2). 개발용 로그인과 OAuth 로그인이 같은 발급 로직을 씁니다.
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
        // 같은 사용자의 동시 로그인을 한 줄로 세운다. login()의 만료 토큰 삭제가 잡는 갭 락끼리 엇갈려 데드락이 나지 않게 한다
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new BusinessException(GlobalErrorCode.NOT_FOUND));
        return login(user);
    }

    /**
     * 소셜 로그인에 성공한 사용자에게 토큰을 발급합니다 ({@link OAuthLoginService}). 사용자는 바로 앞에서 찾거나 만들었습니다.
     *
     * @throws BusinessException 없는 사용자면 404 {@code NOT_FOUND}
     */
    @Transactional
    public TokenIssueResult oauthLogin(Long userId) {
        // 같은 사용자의 동시 로그인을 한 줄로 세운다. login()의 만료 토큰 삭제가 잡는 갭 락끼리 엇갈려 데드락이 나지 않게 한다
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new BusinessException(GlobalErrorCode.NOT_FOUND));
        return login(user);
    }

    /**
     * Refresh Token으로 새 Access Token을 발급합니다 ({@code POST /api/auth/refresh}).
     *
     * <p>Refresh Token은 바꾸지 않습니다. 회전(부를 때마다 새로 발급)은 P1입니다.
     *
     * @param refreshToken 쿠키의 Refresh Token 원문. 쿠키가 없으면 {@code null}
     * @throws BusinessException 쿠키가 없거나, DB에 없거나, 만료됐으면 401 {@code INVALID_REFRESH_TOKEN}
     */
    @Transactional(readOnly = true)
    public TokenResponse refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(UserErrorCode.INVALID_REFRESH_TOKEN);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .filter(token -> token.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new BusinessException(UserErrorCode.INVALID_REFRESH_TOKEN));

        Long userId = stored.getUser().getId();
        return new TokenResponse(accessTokenIssuer.createAccessToken(userId),
                accessTokenIssuer.accessTokenValiditySeconds());
    }

    /**
     * 로그인한 사용자의 Refresh Token을 지웁니다 ({@code POST /api/auth/logout}).
     *
     * <p>쿠키가 없거나 이미 지워진 토큰이어도 성공으로 봅니다. 다른 사용자의 토큰은 지우지 않습니다.
     * 이미 발급된 Access Token은 만료(30분)까지 유효합니다 (블랙리스트 없음).
     *
     * @param refreshToken 쿠키의 Refresh Token 원문. 쿠키가 없으면 {@code null}
     */
    @Transactional
    public void logout(Long userId, String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.revokeToken(userId, hash(refreshToken));
    }

    /**
     * 토큰을 발급합니다. 부르는 쪽이 사용자 행을 잠근 상태여야 합니다({@link UserRepository#findByIdForUpdate}).
     *
     * <p>만료 토큰 삭제({@code DELETE ... WHERE user_id = ?})는 지울 행이 없어도 그 사용자 구간에 갭 락을 잡습니다(MySQL
     * REPEATABLE READ). 갭 락끼리는 서로 막지 않아 같은 사용자의 두 로그인이 모두 잡은 뒤 서로의 구간에 새 토큰을 넣으려다
     * 데드락이 납니다. 사용자 행을 먼저 잠그면 같은 사용자의 로그인은 순서대로 실행되고, 다른 사용자끼리는 막지 않습니다.
     */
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
