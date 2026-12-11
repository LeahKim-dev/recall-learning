package com.recall.study.infrastructure;

import com.recall.study.domain.Study;
import com.recall.study.domain.StudyMember;
import com.recall.study.domain.StudyMemberRepository;
import com.recall.study.domain.StudyRepository;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

/**
 * study 통합 테스트용 선행 데이터 도우미입니다. 사용자는 다른 도메인 테이블이라 JDBC로 넣고,
 * 스터디와 구성원은 실제 Repository로 저장합니다. 테스트 트랜잭션 안에서 쓰고 롤백으로 정리합니다.
 */
public final class StudyTestData {

    private final JdbcTemplate jdbc;
    private final StudyRepository studyRepository;
    private final StudyMemberRepository studyMemberRepository;

    public StudyTestData(JdbcTemplate jdbc, StudyRepository studyRepository,
            StudyMemberRepository studyMemberRepository) {
        this.jdbc = jdbc;
        this.studyRepository = studyRepository;
        this.studyMemberRepository = studyMemberRepository;
    }

    public long insertUser() {
        String providerId = "study-" + UUID.randomUUID();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO users (provider, provider_id, nickname, last_login_at, created_at, updated_at) "
                            + "VALUES ('DEV', ?, '테스트', NOW(6), NOW(6), NOW(6))",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, providerId);
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("생성된 사용자 키가 없습니다.");
        }
        return key.longValue();
    }

    /** 겹치지 않는 초대 코드로 스터디를 만듭니다. */
    public Study saveStudy(String name) {
        String inviteCode = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return studyRepository.save(Study.create(name, inviteCode));
    }

    public StudyMember saveLeader(Study study, long userId) {
        return studyMemberRepository.save(StudyMember.leader(study, userId));
    }

    public StudyMember saveMember(Study study, long userId) {
        return studyMemberRepository.save(StudyMember.member(study, userId));
    }
}
