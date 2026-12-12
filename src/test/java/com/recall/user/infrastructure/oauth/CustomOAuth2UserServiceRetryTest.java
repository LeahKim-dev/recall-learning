package com.recall.user.infrastructure.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.recall.user.application.UserService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** 동시 첫 로그인의 고유 제약 위반 뒤 다시 부르는 경로를 정해진 순서로 확인합니다. 실제 DB 동시성은 CustomOAuth2UserServiceTest. */
class CustomOAuth2UserServiceRetryTest {

    @Test
    void uniqueViolationIsRetriedOnceInNewCall() {
        UserService userService = mock(UserService.class);
        when(userService.registerOAuthUser(any()))
                .thenThrow(new DataIntegrityViolationException("uk_users_provider"))
                .thenReturn(7L);

        var principal = new CustomOAuth2UserService(userService).login("google", Map.of("sub", "1", "name", "지우"));

        assertThat(principal.getName()).isEqualTo("7");
        verify(userService, times(2)).registerOAuthUser(any());
    }
}
