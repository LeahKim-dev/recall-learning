package com.recall.user.infrastructure.oauth;

import static org.assertj.core.api.Assertions.assertThat;

import com.recall.TestcontainersConfiguration;
import com.recall.user.domain.Provider;
import com.recall.user.domain.User;
import com.recall.user.domain.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 소셜 로그인 사용자 찾기·만들기를 실제 DB로 확인합니다 (docs/ERD.md §3.2, docs/API_SPEC.md §2). 트랜잭션 경계와 동시 첫
 * 로그인을 보려고 테스트 트랜잭션 없이 실행하고 끝나면 지웁니다.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CustomOAuth2UserServiceTest {

    @Autowired
    private CustomOAuth2UserService service;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<String> providerIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        for (String providerId : providerIds) {
            jdbcTemplate.update("DELETE FROM users WHERE provider = 'GOOGLE' AND provider_id = ?", providerId);
        }
    }

    @Test
    void firstLoginCreatesUserWithProfile() {
        String sub = newSub();

        long id = login(sub, "jiwoo@example.com", "지우");

        User user = userRepository.findById(id).orElseThrow();
        assertThat(user.getProvider()).isEqualTo(Provider.GOOGLE);
        assertThat(user.getProviderId()).isEqualTo(sub);
        assertThat(user.getEmail()).isEqualTo("jiwoo@example.com");
        assertThat(user.getNickname()).isEqualTo("지우");
    }

    @Test
    void secondLoginKeepsNicknameAndUpdatesEmail() {
        String sub = newSub();
        long id = login(sub, "old@example.com", "지우");

        long again = login(sub, "new@example.com", "바뀐 구글 이름");

        assertThat(again).isEqualTo(id);
        assertThat(countUsers(sub)).isEqualTo(1);
        User user = userRepository.findById(id).orElseThrow();
        assertThat(user.getNickname()).isEqualTo("지우");
        assertThat(user.getEmail()).isEqualTo("new@example.com");
    }

    @Test
    void missingNameGetsTemporaryNickname() {
        long id = login(newSub(), null, null);

        assertThat(userRepository.findById(id).orElseThrow().getNickname()).matches("사용자\\d{4}");
    }

    @Test
    void concurrentFirstLoginCreatesOneUser() throws Exception {
        String sub = newSub();
        int threads = 4;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Long>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(executor.submit(() -> {
                start.await();
                return login(sub, "same@example.com", "동시");
            }));
        }
        start.countDown();
        List<Long> ids = new ArrayList<>();
        for (Future<Long> result : results) {
            ids.add(result.get()); // 고유 제약 위반이 밖으로 새면 여기서 예외
        }
        executor.shutdown();

        assertThat(ids).containsOnly(ids.getFirst());
        assertThat(countUsers(sub)).isEqualTo(1);
    }

    private long login(String sub, String email, String name) {
        Map<String, Object> attributes = new java.util.HashMap<>();
        attributes.put("sub", sub);
        attributes.put("email", email);
        attributes.put("name", name);
        return Long.parseLong(service.login("google", attributes).getName());
    }

    private String newSub() {
        String sub = "oauth-test-" + UUID.randomUUID();
        providerIds.add(sub);
        return sub;
    }

    private int countUsers(String sub) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE provider = 'GOOGLE' AND provider_id = ?",
                Integer.class, sub);
    }
}
