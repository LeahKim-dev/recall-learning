package com.recall.user.application;

import com.recall.global.error.BusinessException;
import com.recall.global.error.GlobalErrorCode;
import com.recall.study.application.StudyAccessReader;
import com.recall.user.application.dto.MeResponse;
import com.recall.user.domain.User;
import com.recall.user.domain.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 내 정보를 다룹니다 (docs/API_SPEC.md §2 "GET /api/users/me").
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final StudyAccessReader studyAccessReader;

    public UserService(UserRepository userRepository, StudyAccessReader studyAccessReader) {
        this.userRepository = userRepository;
        this.studyAccessReader = studyAccessReader;
    }

    /**
     * 내 정보와 소속 스터디. 소속 스터디는 study의 읽기 계약으로 채웁니다 (docs/ARCHITECTURE.md §6).
     *
     * @throws BusinessException 토큰의 사용자가 DB에 없으면 404 {@code NOT_FOUND}
     */
    @Transactional(readOnly = true)
    public MeResponse me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(GlobalErrorCode.NOT_FOUND));
        return MeResponse.of(user, studyAccessReader.currentMembership(userId).orElse(null));
    }
}
