package com.recall.problemset.application;

import com.recall.global.config.ClockConfig;
import com.recall.global.error.BusinessException;
import com.recall.problemset.application.dto.ProblemSetResponse;
import com.recall.problemset.application.dto.ProblemSetSummaryResponse;
import com.recall.problemset.application.dto.QuestionRequest;
import com.recall.problemset.application.dto.UploadProblemSetRequest;
import com.recall.problemset.domain.ProblemSet;
import com.recall.problemset.domain.ProblemSetErrorCode;
import com.recall.problemset.domain.ProblemSetRepository;
import com.recall.problemset.domain.ProblemSetValidator;
import com.recall.problemset.domain.Question;
import com.recall.problemset.domain.QuestionCount;
import com.recall.problemset.domain.QuestionRepository;
import com.recall.study.application.StudyAccessReader;
import com.recall.user.application.UserProfileReader;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 문제집 보관함 API: 업로드, 목록 (docs/API_SPEC.md §4).
 *
 * <p>스터디 구성원 확인은 study의 계약, 올린 사람 닉네임은 user의 계약으로 받습니다 (docs/ARCHITECTURE.md §6).
 */
@Service
public class ProblemSetService {

    private final ProblemSetRepository problemSetRepository;
    private final QuestionRepository questionRepository;
    private final StudyAccessReader studyAccessReader;
    private final UserProfileReader userProfileReader;

    public ProblemSetService(ProblemSetRepository problemSetRepository, QuestionRepository questionRepository,
                             StudyAccessReader studyAccessReader, UserProfileReader userProfileReader) {
        this.problemSetRepository = problemSetRepository;
        this.questionRepository = questionRepository;
        this.studyAccessReader = studyAccessReader;
        this.userProfileReader = userProfileReader;
    }

    /** 업로드만으로는 아무에게도 학습 문제가 열리지 않습니다. 문제 순서는 요청의 순서(1부터)입니다. */
    @Transactional
    public ProblemSetResponse upload(Long userId, Long studyId, UploadProblemSetRequest request) {
        studyAccessReader.requireMember(userId, studyId);
        List<ProblemSetValidator.Violation> violations =
                ProblemSetValidator.validate(request.title(), request.questions());
        if (!violations.isEmpty()) {
            throw new BusinessException(ProblemSetErrorCode.INVALID_PROBLEM_SET, violations);
        }

        ProblemSet problemSet = problemSetRepository.save(ProblemSet.create(studyId, userId, request.title()));
        List<QuestionRequest> questions = request.questions();
        for (int i = 0; i < questions.size(); i++) {
            QuestionRequest q = questions.get(i);
            questionRepository.save(Question.create(problemSet, i + 1, q.question(), q.answer(), q.criterion()));
        }
        return new ProblemSetResponse(problemSet.getId(), problemSet.getTitle(), questions.size());
    }

    @Transactional(readOnly = true)
    public List<ProblemSetSummaryResponse> list(Long userId, Long studyId) {
        studyAccessReader.requireMember(userId, studyId);
        List<ProblemSet> problemSets = problemSetRepository.findAllByStudyIdOrderByIdDesc(studyId);
        if (problemSets.isEmpty()) {
            return List.of();
        }

        Map<Long, Long> counts = questionRepository.countByProblemSetIds(
                        problemSets.stream().map(ProblemSet::getId).toList()).stream()
                .collect(Collectors.toMap(QuestionCount::problemSetId, QuestionCount::count));
        Map<Long, String> nicknames = userProfileReader.nicknames(
                problemSets.stream().map(ProblemSet::getUploaderId).toList());

        return problemSets.stream()
                .map(ps -> new ProblemSetSummaryResponse(ps.getId(), ps.getTitle(),
                        nicknames.get(ps.getUploaderId()), counts.getOrDefault(ps.getId(), 0L), ps.isInUse(),
                        // 명세 형식(초까지)으로 자른다. DB는 DATETIME(6) 그대로 (docs/API_SPEC.md §0)
                        ps.getCreatedAt().truncatedTo(ChronoUnit.SECONDS).atZone(ClockConfig.SERVICE_ZONE)
                                .toOffsetDateTime()))
                .toList();
    }
}
