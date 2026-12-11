package com.recall.study.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.recall.TestcontainersConfiguration;
import com.recall.global.error.BusinessException;
import com.recall.study.application.dto.CreateStudyRequest;
import com.recall.study.application.dto.JoinStudyRequest;
import com.recall.study.domain.StudyErrorCode;
import com.recall.study.domain.StudyMemberRepository;
import com.recall.study.domain.StudyRepository;
import com.recall.study.infrastructure.StudyTestData;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 실제 MySQL(Testcontainers)에서 1인 1스터디가 동시 요청에도 지켜지고, 진 쪽이 400 {@code ALREADY_IN_STUDY}를 받는지 확인합니다.
 * 여러 커넥션이 필요해 클래스 수준 트랜잭션 없이 커밋하고, 테스트가 만든 사용자와 그 스터디만 지웁니다.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class StudyConcurrencyTest {

    private static final int THREADS = 2;
    private static final long TIMEOUT_SECONDS = 30;

    @Autowired
    private StudyService studyService;
    @Autowired
    private StudyRepository studyRepository;
    @Autowired
    private StudyMemberRepository studyMemberRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private StudyTestData data;
    private final List<Long> userIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        data = new StudyTestData(jdbcTemplate, studyRepository, studyMemberRepository);
    }

    @AfterEach
    void tearDown() {
        data.deleteUsersAndTheirStudies(userIds);
    }

    @Test
    void concurrentJoinsToTwoStudiesLetOnlyOneSucceed() throws Exception {
        String codeA = studyService.create(newUser(), new CreateStudyRequest("스터디 A")).inviteCode();
        String codeB = studyService.create(newUser(), new CreateStudyRequest("스터디 B")).inviteCode();
        long joiner = newUser();

        List<Throwable> failures = runConcurrently(List.of(
                () -> studyService.join(joiner, new JoinStudyRequest(codeA)),
                () -> studyService.join(joiner, new JoinStudyRequest(codeB))));

        assertOnlyOneSucceededWithAlreadyInStudy(failures);
        assertThat(activeMembershipCount(joiner)).isEqualTo(1);
    }

    @Test
    void concurrentCreatesLetOnlyOneSucceed() throws Exception {
        long creator = newUser();

        List<Throwable> failures = runConcurrently(List.of(
                () -> studyService.create(creator, new CreateStudyRequest("스터디 A")),
                () -> studyService.create(creator, new CreateStudyRequest("스터디 B"))));

        assertOnlyOneSucceededWithAlreadyInStudy(failures);
        assertThat(activeMembershipCount(creator)).isEqualTo(1);
    }

    private long newUser() {
        long id = data.insertUser();
        userIds.add(id);
        return id;
    }

    private int activeMembershipCount(long userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM study_member WHERE user_id = ? AND status = 'ACTIVE'", Integer.class, userId);
        return count;
    }

    private static void assertOnlyOneSucceededWithAlreadyInStudy(List<Throwable> failures) {
        assertThat(failures).hasSize(THREADS - 1);
        assertThat(failures.get(0)).isInstanceOf(BusinessException.class);
        assertThat(((BusinessException) failures.get(0)).getErrorCode()).isEqualTo(StudyErrorCode.ALREADY_IN_STUDY);
    }

    /**
     * 작업들을 동시에 시작하고 실패한 작업의 예외를 돌려줍니다. 앞의 확인에서 걸리든 DB 고유 제약에서 걸리든
     * 서비스가 {@link BusinessException}으로 바꿔야 하므로, 그 밖의 예외는 삼키지 않고 테스트를 실패시킵니다.
     */
    private static List<Throwable> runConcurrently(List<Callable<?>> tasks) throws Exception {
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<Throwable>> futures = new ArrayList<>();
            for (Callable<?> task : tasks) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    if (!go.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("시작 신호 대기 시간 초과");
                    }
                    try {
                        task.call();
                        return null;
                    } catch (BusinessException e) {
                        return e;
                    }
                }));
            }
            if (!ready.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("스레드 준비 대기 시간 초과");
            }
            go.countDown();
            List<Throwable> failures = new ArrayList<>();
            for (Future<Throwable> future : futures) {
                Throwable failure = future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                if (failure != null) {
                    failures.add(failure);
                }
            }
            return failures;
        } finally {
            pool.shutdownNow();
        }
    }
}
