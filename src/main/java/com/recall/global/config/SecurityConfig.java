package com.recall.global.config;

import com.recall.user.infrastructure.jwt.JwtAuthenticationEntryPoint;
import com.recall.user.infrastructure.jwt.JwtAuthenticationFilter;
import com.recall.user.infrastructure.jwt.JwtProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * 보안 설정입니다 (docs/API_SPEC.md §0.2, §2).
 *
 * <ul>
 *   <li>세션을 쓰지 않고(STATELESS) 요청마다 JWT로 인증합니다. 쿠키가 아닌 헤더로 인증하므로 CSRF는 끕니다.</li>
 *   <li>허용: {@code /api/auth/refresh}(Refresh Token 쿠키로 인증), OAuth 로그인 경로, {@code /error},
 *       {@code /dev/**}({@code local} 프로필에서만). 나머지는 로그인이 필요합니다.</li>
 *   <li>로그인하지 않은 요청은 {@link JwtAuthenticationEntryPoint}가 401 JSON으로 응답합니다.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
            "/api/auth/refresh",
            "/oauth2/**",
            "/login/oauth2/**",
            "/error",
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtProvider jwtProvider,
                                                   JwtAuthenticationEntryPoint authenticationEntryPoint,
                                                   Environment environment) throws Exception {
        boolean localProfile = environment.matchesProfiles("local");

        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                // 기본 /logout(세션 로그아웃 후 리다이렉트)은 쓰지 않는다. 로그아웃은 POST /api/auth/logout
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception.authenticationEntryPoint(authenticationEntryPoint))
                .authorizeHttpRequests(authorize -> {
                    authorize.requestMatchers(PUBLIC_PATHS).permitAll();
                    if (localProfile) {
                        authorize.requestMatchers("/dev/**").permitAll();
                    }
                    authorize.anyRequest().authenticated();
                })
                .addFilterBefore(new JwtAuthenticationFilter(jwtProvider), UsernamePasswordAuthenticationFilter.class);

        // TODO(소셜 로그인 작업): oauth2Login 설정
        //  - authorizationEndpoint: 쿠키에 저장하는 HttpCookieOAuth2AuthorizationRequestRepository (STATELESS라 세션 대신)
        //  - userInfoEndpoint: CustomOAuth2UserService
        //  - successHandler: OAuth2SuccessHandler (Refresh Token 쿠키를 심고 /login/success로 보냄)
        //  - failureHandler: OAuth2FailureHandler (로그인 화면으로 ?error)
        // TODO(토큰 API 작업): POST /api/auth/refresh, POST /api/auth/logout (AuthController, AuthService)
        return http.build();
    }
}
