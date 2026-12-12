package com.recall.user.infrastructure.oauth;

import com.recall.user.application.UserService;
import com.recall.user.application.dto.OAuthProfile;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

/**
 * 제공자에서 프로필을 받아 우리 사용자를 찾거나 만듭니다 (docs/API_SPEC.md §2 로그인 흐름 ④, docs/ERD.md §3.2).
 *
 * <p>돌려주는 인증 정보에는 우리 사용자 id만 담습니다. {@link OAuth2SuccessHandler}가 {@code getName()}으로 꺼내 토큰을
 * 발급합니다. 이 클래스에는 트랜잭션이 없어서, 동시 첫 로그인의 고유 제약 위반을 저장 트랜잭션이 끝난 뒤 여기서 잡고 새
 * 트랜잭션으로 다시 부릅니다.
 */
@Component
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    static final String USER_ID = "userId";

    private final UserService userService;

    public CustomOAuth2UserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User providerUser = super.loadUser(userRequest);
        return login(userRequest.getClientRegistration().getRegistrationId(), providerUser.getAttributes());
    }

    /** 제공자 프로필로 로그인합니다. 제공자 호출(위)과 나눠 두어 테스트에서 프로필만 넣어 부를 수 있습니다. */
    OAuth2User login(String registrationId, Map<String, Object> attributes) {
        OAuthProfile profile = OAuthAttributes.of(registrationId, attributes);
        Long userId;
        try {
            userId = userService.registerOAuthUser(profile);
        } catch (DataIntegrityViolationException e) {
            // 같은 계정의 동시 첫 로그인: 먼저 만들어진 사용자를 새 트랜잭션에서 찾는다 (docs/API_SPEC.md §2)
            userId = userService.registerOAuthUser(profile);
        }
        return new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_USER")), Map.of(USER_ID, userId),
                USER_ID);
    }
}
