package com.recall.user.application.dto;

import com.recall.user.domain.Provider;

/**
 * 제공자 프로필에서 꺼낸 값. 제공자마다 다른 응답 모양은 {@code OAuthAttributes}가 이 모양으로 바꿉니다 (docs/ERD.md §3.2).
 *
 * @param email 제공자가 주지 않으면 {@code null}
 * @param name  닉네임 초기값. 없으면 {@code null}
 */
public record OAuthProfile(Provider provider, String providerId, String email, String name) {
}
