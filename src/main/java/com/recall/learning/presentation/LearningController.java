package com.recall.learning.presentation;

import com.recall.learning.application.AttemptService;
import com.recall.learning.application.dto.QuestionToSolveResponse;
import com.recall.learning.application.dto.SubmitAttemptRequest;
import com.recall.learning.application.dto.SubmitAttemptResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 학습 API 중 문제 보기와 풀이 제출입니다 (docs/API_SPEC.md §6). */
@RestController
@RequestMapping("/api/learning")
public class LearningController {

    private final AttemptService attemptService;

    public LearningController(AttemptService attemptService) {
        this.attemptService = attemptService;
    }

    /** 정답과 O 기준은 내려주지 않습니다. */
    @GetMapping("/questions/{questionId}")
    public QuestionToSolveResponse getQuestion(@AuthenticationPrincipal Long userId, @PathVariable Long questionId) {
        return attemptService.getQuestionToSolve(userId, questionId);
    }

    @PostMapping("/questions/{questionId}/attempts")
    public ResponseEntity<SubmitAttemptResponse> submit(@AuthenticationPrincipal Long userId,
            @PathVariable Long questionId, @Valid @RequestBody SubmitAttemptRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attemptService.submit(userId, questionId, request));
    }
}
