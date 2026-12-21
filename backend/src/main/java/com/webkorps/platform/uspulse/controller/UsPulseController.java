package com.webkorps.platform.uspulse.controller;

import com.webkorps.platform.uspulse.dto.*;
import com.webkorps.platform.uspulse.service.UsPulseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/us-pulse")
public class UsPulseController {
    private final UsPulseService service;
    public UsPulseController(UsPulseService service) { this.service = service; }

    @GetMapping("/cities")
    public List<UsPulseCityResponse> cities() { return service.cities(); }

    @GetMapping("/feed")
    public Page<UsPulseFeedItemResponse> feed(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long cityId,
            @RequestParam(defaultValue = "false") boolean bookmarked,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            org.springframework.security.core.Authentication authentication) {
        return service.feed(authentication.getName(), category, cityId, bookmarked, page, size);
    }

    @PostMapping("/bookmarks/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void bookmark(@PathVariable Long itemId, org.springframework.security.core.Authentication authentication) {
        service.bookmark(authentication.getName(), itemId);
    }

    @DeleteMapping("/bookmarks/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeBookmark(@PathVariable Long itemId, org.springframework.security.core.Authentication authentication) {
        service.removeBookmark(authentication.getName(), itemId);
    }

    @GetMapping("/quizzes/daily")
    public UsPulseQuizQuestionResponse dailyQuiz() { return service.dailyQuiz(); }

    @GetMapping("/quizzes")
    public Page<UsPulseQuizQuestionResponse> quizzes(@RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.quizzes(category, page, size);
    }

    @PostMapping("/quizzes/{questionId}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public UsPulseQuizResultResponse attempt(@PathVariable Long questionId,
            @Valid @RequestBody UsPulseQuizAttemptRequest request,
            org.springframework.security.core.Authentication authentication) {
        return service.attempt(authentication.getName(), questionId, request);
    }

    @GetMapping("/quizzes/attempts")
    public Page<UsPulseQuizAttemptHistoryResponse> history(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            org.springframework.security.core.Authentication authentication) {
        return service.history(authentication.getName(), page, size);
    }
}
