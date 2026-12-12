package com.recall.problemset.presentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.recall.TestcontainersConfiguration;
import com.recall.problemset.domain.ProblemSet;
import com.recall.problemset.domain.ProblemSetRepository;
import com.recall.problemset.domain.Question;
import com.recall.problemset.domain.QuestionRepository;
import com.recall.user.domain.Provider;
import com.recall.user.domain.User;
import com.recall.user.domain.UserRepository;
import com.recall.user.infrastructure.jwt.JwtProvider;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * 문제집 업로드·보관함 목록 API를 확인합니다 (docs/API_SPEC.md §4). 구성원 확인은 study의 실제 계약을 거치도록 스터디·구성원 행을
 * DB에 직접 넣습니다. 테스트마다 롤백됩니다.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProblemSetControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ProblemSetRepository problemSetRepository;
    @Autowired
    private QuestionRepository questionRepository;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private Clock clock;

    private User member;
    private long studyId;

    @BeforeEach
    void setUp() {
        member = newUser("준호");
        studyId = insertStudy();
        insertMember(studyId, member.getId());
    }

    @Test
    void uploadSavesQuestionsInRequestOrder() throws Exception {
        String body = json(Map.of("title", "운영체제 3장", "questions", List.of(
                question("프로세스와 스레드의 차이는?", "정답1", "기준1"),
                question("컨텍스트 스위칭이란?", "정답2", "기준2"))));

        String response = upload(member, studyId, body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("운영체제 3장"))
                .andExpect(jsonPath("$.questionCount").value(2))
                .andReturn().getResponse().getContentAsString();

        long id = jsonMapper.readTree(response).get("id").asLong();
        ProblemSet saved = problemSetRepository.findById(id).orElseThrow();
        assertThat(saved.getStudyId()).isEqualTo(studyId);
        assertThat(saved.getUploaderId()).isEqualTo(member.getId());
        assertThat(saved.isInUse()).isFalse();
        assertThat(questionRepository.findAllWithProblemSetByProblemSetId(id))
                .extracting(Question::getOrderNo, Question::getContent, Question::getModelAnswer, Question::getCriterion)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(1, "프로세스와 스레드의 차이는?", "정답1", "기준1"),
                        org.assertj.core.groups.Tuple.tuple(2, "컨텍스트 스위칭이란?", "정답2", "기준2"));
    }

    @Test
    void invalidProblemSetHasDetailsAndSavesNothing() throws Exception {
        String body = """
                { "title": "제목", "questions": [
                  { "question": "q1", "answer": "a1", "criterion": "c1" },
                  { "question": "q2", "answer": "a2", "criterion": " " },
                  { "question": "q3", "criterion": "c3" }
                ] }""";

        upload(member, studyId, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PROBLEM_SET"))
                .andExpect(jsonPath("$.message").value("문제집 형식이 올바르지 않습니다."))
                .andExpect(jsonPath("$.details", hasSize(2)))
                .andExpect(jsonPath("$.details[0].index").value(2))
                .andExpect(jsonPath("$.details[0].field").value("criterion"))
                .andExpect(jsonPath("$.details[0].reason").value("비어 있습니다."))
                .andExpect(jsonPath("$.details[1].index").value(3))
                .andExpect(jsonPath("$.details[1].field").value("answer"))
                .andExpect(jsonPath("$.details[1].reason").value("필수 항목입니다."));

        assertThat(countProblemSets(studyId)).isZero();
    }

    @Test
    void questionTextFitsMysqlTextUpTo65535Bytes() throws Exception {
        String max = "a".repeat(com.recall.problemset.domain.ProblemSetValidator.MAX_TEXT_BYTES);
        upload(member, studyId, json(Map.of("title", "긴 문제", "questions", List.of(question(max, max, max)))))
                .andExpect(status().isCreated());

        String over = "가".repeat(22_000); // 약 66KB: 1MB 제한에는 걸리지 않지만 TEXT에는 들어가지 않는다
        upload(member, studyId, json(Map.of("title", "너무 긴 문제", "questions", List.of(question(over, "정답", "기준")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PROBLEM_SET"))
                .andExpect(jsonPath("$.details[0].index").value(1))
                .andExpect(jsonPath("$.details[0].field").value("question"));
        assertThat(countProblemSets(studyId)).isEqualTo(1);
    }

    @Test
    void malformedJsonIsInvalidProblemSet() throws Exception {
        upload(member, studyId, "{ \"title\": \"제목\", \"questions\": [ ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PROBLEM_SET"));
        upload(member, studyId, "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PROBLEM_SET"));
    }

    @Test
    void nonJsonContentTypeIsUnsupportedMediaType() throws Exception {
        // 본문을 직접 읽어도 다른 API와 같이 415 (docs/API_SPEC.md §0.4)
        String body = json(Map.of("title", "제목", "questions", List.of(question("q", "a", "c"))));
        mockMvc.perform(post("/api/studies/{id}/problem-sets", studyId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(member))
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(body))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        mockMvc.perform(post("/api/studies/{id}/problem-sets", studyId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(member))
                        .content(body))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        mockMvc.perform(post("/api/studies/{id}/problem-sets", studyId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(member))
                        .contentType("application/json;charset=UTF-8")
                        .content(body))
                .andExpect(status().isCreated());

        assertThat(countProblemSets(studyId)).isEqualTo(1);
    }

    @Test
    void bodyOver1MbIsInvalidProblemSet() throws Exception {
        String padding = "가".repeat(ProblemSetController.MAX_UPLOAD_BYTES / 3 + 1); // UTF-8 한글 3바이트
        String body = json(Map.of("title", "큰 문제집", "questions", List.of(question(padding, "정답", "기준"))));
        assertThat(body.getBytes(java.nio.charset.StandardCharsets.UTF_8).length)
                .isGreaterThan(ProblemSetController.MAX_UPLOAD_BYTES);

        upload(member, studyId, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PROBLEM_SET"))
                .andExpect(jsonPath("$.details[0].reason").value("요청 크기는 1MB 이하여야 합니다."));
        assertThat(countProblemSets(studyId)).isZero();
    }

    @Test
    void nonMemberCannotUploadOrList() throws Exception {
        User outsider = newUser("외부인");
        String body = json(Map.of("title", "제목", "questions", List.of(question("q", "a", "c"))));

        upload(outsider, studyId, body)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_STUDY_MEMBER"));
        mockMvc.perform(get("/api/studies/{id}/problem-sets", studyId).header(HttpHeaders.AUTHORIZATION, bearer(outsider)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_STUDY_MEMBER"));
        assertThat(countProblemSets(studyId)).isZero();
    }

    @Test
    void withoutTokenIsUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/studies/{id}/problem-sets", studyId))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void listShowsOnlyThisStudyNewestFirst() throws Exception {
        User other = newUser("서연");
        insertMember(studyId, other.getId());
        ProblemSet older = saveProblemSet(studyId, member.getId(), "먼저 올린 문제집", 3);
        ProblemSet newer = saveProblemSet(studyId, other.getId(), "나중에 올린 문제집", 1);
        newer.markInUse();
        long otherStudy = insertStudy();
        saveProblemSet(otherStudy, member.getId(), "다른 스터디 문제집", 2);

        mockMvc.perform(get("/api/studies/{id}/problem-sets", studyId).header(HttpHeaders.AUTHORIZATION, bearer(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(newer.getId()))
                .andExpect(jsonPath("$[0].uploaderNickname").value("서연"))
                .andExpect(jsonPath("$[0].questionCount").value(1))
                .andExpect(jsonPath("$[0].inUse").value(true))
                .andExpect(jsonPath("$[1].id").value(older.getId()))
                .andExpect(jsonPath("$[1].title").value("먼저 올린 문제집"))
                .andExpect(jsonPath("$[1].uploaderNickname").value("준호"))
                .andExpect(jsonPath("$[1].questionCount").value(3))
                .andExpect(jsonPath("$[1].inUse").value(false))
                .andExpect(jsonPath("$[1].createdAt").value(org.hamcrest.Matchers.matchesPattern(
                        "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\+09:00")));
    }

    @Test
    void emptyLibraryIsEmptyList() throws Exception {
        mockMvc.perform(get("/api/studies/{id}/problem-sets", studyId).header(HttpHeaders.AUTHORIZATION, bearer(member)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private ResultActions upload(User user, long studyId, String body) throws Exception {
        return mockMvc.perform(post("/api/studies/{id}/problem-sets", studyId)
                .header(HttpHeaders.AUTHORIZATION, bearer(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String bearer(User user) {
        return "Bearer " + jwtProvider.createAccessToken(user.getId());
    }

    private String json(Object value) {
        return jsonMapper.writeValueAsString(value);
    }

    private static Map<String, String> question(String question, String answer, String criterion) {
        return Map.of("question", question, "answer", answer, "criterion", criterion);
    }

    private User newUser(String nickname) {
        return userRepository.save(User.create(Provider.GOOGLE, "ps-test-" + UUID.randomUUID(), null, nickname,
                LocalDateTime.now(clock)));
    }

    private ProblemSet saveProblemSet(long studyId, long uploaderId, String title, int questionCount) {
        ProblemSet problemSet = problemSetRepository.save(ProblemSet.create(studyId, uploaderId, title));
        for (int orderNo = 1; orderNo <= questionCount; orderNo++) {
            questionRepository.save(Question.create(problemSet, orderNo, "질문" + orderNo, "정답", "기준"));
        }
        return problemSet;
    }

    private long insertStudy() {
        String inviteCode = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        jdbcTemplate.update("INSERT INTO study (name, invite_code, created_at, updated_at) VALUES ('스터디', ?, NOW(6), NOW(6))",
                inviteCode);
        return jdbcTemplate.queryForObject("SELECT id FROM study WHERE invite_code = ?", Long.class, inviteCode);
    }

    private void insertMember(long studyId, long userId) {
        jdbcTemplate.update("""
                INSERT INTO study_member (study_id, user_id, role, status, active_flag, created_at, updated_at)
                VALUES (?, ?, 'MEMBER', 'ACTIVE', 1, NOW(6), NOW(6))
                """, studyId, userId);
    }

    private int countProblemSets(long studyId) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM problem_set WHERE study_id = ?", Integer.class, studyId);
    }
}
