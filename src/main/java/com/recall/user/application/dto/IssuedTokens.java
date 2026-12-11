package com.recall.user.application.dto;

import java.time.Duration;

/**
 * 로그인으로 발급한 토큰입니다. Access Token은 응답 본문으로, Refresh Token 원문은 쿠키로 보냅니다.
 *
 * @param accessTokenExpiresIn Access Token 수명(초). 응답의 {@code expiresIn}
 * @param refreshToken Refresh Token 원문. DB에는 해시만 있으므로 이 값은 쿠키로만 나갑니다
 * @param refreshTokenValidity 쿠키 {@code Max-Age}
 */
public record IssuedTokens(String accessToken, long accessTokenExpiresIn, String refreshToken,
                           Duration refreshTokenValidity) {
}
