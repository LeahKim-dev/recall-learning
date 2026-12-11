package com.recall.learning.infrastructure;

import java.sql.PreparedStatement;
import java.sql.Statement;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

/** learning 통합 테스트용 선행 데이터(사용자, 스터디, 문제집, 문제) 삽입·정리 도우미입니다. */
final class LearningTestData {

    /** 한 테스트가 만든 행의 id 묶음. 커밋되는 테스트가 이 id로만 정리합니다. */
    record Fixture(long userId, long studyId, long problemSetId, long questionId) {
    }

    private final JdbcTemplate jdbc;

    LearningTestData(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    long insertUser(String providerId) {
        return insert("INSERT INTO users (provider, provider_id, nickname, last_login_at, created_at, updated_at) "
                + "VALUES ('DEV', ?, '테스트', NOW(6), NOW(6), NOW(6))", providerId);
    }

    /** 문제집과 스터디를 함께 만들고 문제 id를 돌려줍니다. */
    long insertQuestion(long uploaderId, String inviteCode) {
        return insertFixtureFor(uploaderId, inviteCode).questionId();
    }

    /** 사용자부터 문제까지 한 벌을 만들고 생성된 id를 모두 돌려줍니다. */
    Fixture insertFixture(String providerId, String inviteCode) {
        long userId = insertUser(providerId);
        return insertFixtureFor(userId, inviteCode);
    }

    private Fixture insertFixtureFor(long userId, String inviteCode) {
        long studyId = insert("INSERT INTO study (name, invite_code, created_at, updated_at) "
                + "VALUES ('테스트 스터디', ?, NOW(6), NOW(6))", inviteCode);
        long problemSetId = insert("INSERT INTO problem_set (study_id, uploader_id, title, created_at, updated_at) "
                + "VALUES (?, ?, '테스트 문제집', NOW(6), NOW(6))", studyId, userId);
        long questionId = insert("INSERT INTO question (problem_set_id, order_no, content, model_answer, criterion, "
                + "created_at, updated_at) VALUES (?, 1, '문제', '모범 답안', 'O 기준', NOW(6), NOW(6))",
                problemSetId);
        return new Fixture(userId, studyId, problemSetId, questionId);
    }

    /** 커밋된 테스트 데이터를 그 테스트가 만든 id로만 지웁니다. */
    void delete(Fixture f) {
        jdbc.update("DELETE FROM attempt WHERE user_id = ? AND question_id = ?", f.userId(), f.questionId());
        jdbc.update("DELETE FROM review_state WHERE user_id = ? AND question_id = ?", f.userId(), f.questionId());
        jdbc.update("DELETE FROM question WHERE id = ?", f.questionId());
        jdbc.update("DELETE FROM problem_set WHERE id = ?", f.problemSetId());
        jdbc.update("DELETE FROM study WHERE id = ?", f.studyId());
        jdbc.update("DELETE FROM users WHERE id = ?", f.userId());
    }

    private long insert(String sql, Object... args) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("생성된 키가 없습니다: " + sql);
        }
        return key.longValue();
    }
}
