package com.recall.user.infrastructure.oauth;

import com.recall.user.application.AuthService;
import com.recall.user.application.dto.TokenIssueResult;
import com.recall.user.presentation.RefreshTokenCookies;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * 소셜 로그인 성공 처리 (docs/API_SPEC.md §2 로그인 흐름 ⑤).
 *
 * <p>Refresh Token을 HttpOnly 쿠키로 심고 프론트엔드의 {@code /login/success}로 보냅니다. Access Token은 주소에 붙이지 않습니다.
 * 주소는 브라우저 기록·서버 로그·Referer에 남기 때문입니다. 화면이 {@code POST /api/auth/refresh}로 Access Token을 받습니다.
 */
@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    /** 프론트엔드의 로그인 성공 화면 (10-1). 같은 주소(Vite proxy, Nginx)라 경로만 씁니다. */
    static final String SUCCESS_PATH = "/login/success";

    private final AuthService authService;

    public OAuth2SuccessHandler(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        // CustomOAuth2UserService가 이름을 우리 사용자 id로 정해 두었다
        Long userId = Long.valueOf(authentication.getName());
        TokenIssueResult tokens = authService.oauthLogin(userId);
        response.addHeader(HttpHeaders.SET_COOKIE, RefreshTokenCookies.issue(tokens, request).toString());
        response.sendRedirect(SUCCESS_PATH);
    }
}
