package com.webkorps.platform.uspulse.service;

import com.webkorps.platform.common.exception.ResourceNotFoundException;
import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.uspulse.dto.*;
import com.webkorps.platform.uspulse.entity.*;
import com.webkorps.platform.uspulse.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class UsPulseService {
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final Set<String> CATEGORIES = Set.of("CORPORATE", "TECHNOLOGY", "WEATHER",
            "EMERGENCIES", "TIME_ZONES", "CORPORATE_CULTURE", "QUIZZES");

    private final UsPulseCityRepository cityRepository;
    private final UsPulseFeedItemRepository feedRepository;
    private final UsPulseBookmarkRepository bookmarkRepository;
    private final UsPulseQuizQuestionRepository questionRepository;
    private final UsPulseQuizOptionRepository optionRepository;
    private final UsPulseQuizAttemptRepository attemptRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    @Autowired
    public UsPulseService(UsPulseCityRepository cityRepository, UsPulseFeedItemRepository feedRepository,
                         UsPulseBookmarkRepository bookmarkRepository,
                         UsPulseQuizQuestionRepository questionRepository,
                         UsPulseQuizOptionRepository optionRepository,
                         UsPulseQuizAttemptRepository attemptRepository,
                         UserRepository userRepository) {
        this(cityRepository, feedRepository, bookmarkRepository, questionRepository, optionRepository,
                attemptRepository, userRepository, Clock.systemUTC());
    }

    UsPulseService(UsPulseCityRepository cityRepository, UsPulseFeedItemRepository feedRepository,
                   UsPulseBookmarkRepository bookmarkRepository,
                   UsPulseQuizQuestionRepository questionRepository,
                   UsPulseQuizOptionRepository optionRepository,
                   UsPulseQuizAttemptRepository attemptRepository,
                   UserRepository userRepository, Clock clock) {
        this.cityRepository = cityRepository;
        this.feedRepository = feedRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.attemptRepository = attemptRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<UsPulseCityResponse> cities() {
        var indiaNow = clock.instant().atZone(INDIA);
        return cityRepository.findByActiveTrueOrderByDisplayNameAsc().stream().map(city -> {
            var localNow = clock.instant().atZone(ZoneId.of(city.getTimeZone()));
            return new UsPulseCityResponse(city.getId(), city.getCityKey(), city.getDisplayName(),
                    city.getLatitude(), city.getLongitude(), city.getTimeZone(),
                    DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(localNow),
                    DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(indiaNow));
        }).toList();
    }

    @Transactional(readOnly = true)
    public Page<UsPulseFeedItemResponse> feed(String email, String category, Long cityId,
                                              boolean bookmarkedOnly, int page, int size) {
        if (page < 0 || size < 1 || size > 50) throw new IllegalArgumentException("Invalid feed page or page size");
        String normalizedCategory = category == null || category.isBlank() || category.equalsIgnoreCase("FOR_YOU")
                ? null : category.trim().toUpperCase();
        if (normalizedCategory != null && !CATEGORIES.contains(normalizedCategory))
            throw new IllegalArgumentException("Unsupported US Pulse category");
        User user = user(email);
        List<Long> savedIds = bookmarkRepository.findFeedItemIdsByUserId(user.getId());
        List<Long> filterIds = savedIds.isEmpty() ? List.of(-1L) : savedIds;
        Page<UsPulseFeedItem> result = feedRepository.searchFeed(normalizedCategory, cityId,
                bookmarkedOnly, filterIds, LocalDateTime.now(clock), PageRequest.of(page, size));
        Set<Long> bookmarkedIds = new HashSet<>(bookmarkRepository.findFeedItemIdsByUserIdAndFeedItemIds(
                user.getId(), result.getContent().stream().map(UsPulseFeedItem::getId).toList()));
        return result.map(item -> response(item, bookmarkedIds.contains(item.getId())));
    }

    @Transactional
    public void bookmark(String email, Long itemId) {
        User user = user(email);
        UsPulseFeedItem item = feedRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("US Pulse item not found"));
        if (!bookmarkRepository.existsByUserIdAndFeedItemId(user.getId(), itemId)) {
            UsPulseBookmark bookmark = new UsPulseBookmark();
            bookmark.setUser(user);
            bookmark.setFeedItem(item);
            bookmarkRepository.save(bookmark);
        }
    }

    @Transactional
    public void removeBookmark(String email, Long itemId) {
        bookmarkRepository.deleteByUserIdAndFeedItemId(user(email).getId(), itemId);
    }

    @Transactional(readOnly = true)
    public UsPulseQuizQuestionResponse dailyQuiz() {
        List<UsPulseQuizQuestion> questions = questionRepository.findByActiveTrueOrderByIdAsc();
        if (questions.isEmpty()) throw new ResourceNotFoundException("No US Pulse quiz questions are available");
        long day = LocalDate.now(clock.withZone(INDIA)).toEpochDay();
        return question(questions.get((int) Math.floorMod(day, questions.size())));
    }

    @Transactional(readOnly = true)
    public Page<UsPulseQuizQuestionResponse> quizzes(String category, int page, int size) {
        validatePage(page, size);
        List<UsPulseQuizQuestion> questions = category == null || category.isBlank()
                ? questionRepository.findByActiveTrueOrderByIdAsc()
                : questionRepository.findByActiveTrueAndCategoryOrderByIdAsc(category.trim().toUpperCase());
        return org.springframework.data.support.PageableExecutionUtils.getPage(
                questions.stream().skip((long) page * size).limit(size).map(this::question).toList(),
                PageRequest.of(page, size), questions::size);
    }

    @Transactional
    public UsPulseQuizResultResponse attempt(String email, Long questionId, UsPulseQuizAttemptRequest request) {
        User user = user(email);
        UsPulseQuizQuestion question = questionRepository.findById(questionId)
                .filter(UsPulseQuizQuestion::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Quiz question not found"));
        List<Long> selected = request.optionIds().stream().distinct().sorted().toList();
        if (selected.size() != request.optionIds().size()) throw new IllegalArgumentException("Duplicate answers are not allowed");
        List<UsPulseQuizOption> selectedOptions = optionRepository.findByQuestionIdAndIdIn(questionId, selected);
        if (selectedOptions.size() != selected.size()) throw new IllegalArgumentException("Selected answer does not belong to this question");
        Set<Long> correctIds = optionRepository.findByQuestionIdAndCorrectTrue(questionId).stream()
                .map(UsPulseQuizOption::getId).collect(java.util.stream.Collectors.toSet());
        boolean correct = correctIds.equals(new HashSet<>(selected));
        UsPulseQuizAttempt attempt = new UsPulseQuizAttempt();
        attempt.setUser(user);
        attempt.setQuestion(question);
        attempt.setSelectedOptionIds(selected.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
        attempt.setCorrect(correct);
        attempt.setAttemptedAt(LocalDateTime.now(clock));
        attempt = attemptRepository.save(attempt);
        return new UsPulseQuizResultResponse(attempt.getId(), questionId, correct, correct ? 100 : 0,
                correct ? 1 : 0, 1, question.getExplanation(),
                correctIds.stream().sorted().toList(), attempt.getAttemptedAt());
    }

    @Transactional(readOnly = true)
    public Page<UsPulseQuizAttemptHistoryResponse> history(String email, int page, int size) {
        validatePage(page, size);
        return attemptRepository.findByUserIdOrderByAttemptedAtDesc(user(email).getId(), PageRequest.of(page, size))
                .map(attempt -> new UsPulseQuizAttemptHistoryResponse(attempt.getId(), attempt.getQuestion().getId(),
                        attempt.getQuestion().getCategory(), attempt.getQuestion().getQuestionText(), attempt.isCorrect(),
                        parseIds(attempt.getSelectedOptionIds()), attempt.getAttemptedAt()));
    }

    private UsPulseQuizQuestionResponse question(UsPulseQuizQuestion question) {
        return new UsPulseQuizQuestionResponse(question.getId(), question.getCategory(), question.getDifficulty(),
                question.getQuestionText(), optionRepository.findByQuestionIdOrderByIdAsc(question.getId()).stream()
                .map(option -> new UsPulseQuizOptionResponse(option.getId(), option.getOptionText())).toList());
    }

    private UsPulseFeedItemResponse response(UsPulseFeedItem item, boolean bookmarked) {
        boolean stale = ("WEATHER".equals(item.getCategory()) || "EMERGENCIES".equals(item.getCategory()))
                && item.getRetrievedAt() != null
                && Duration.between(item.getRetrievedAt(), LocalDateTime.now(clock)).toMinutes() > 90;
        return new UsPulseFeedItemResponse(item.getId(), item.getCategory(), item.getHeadline(), item.getSummary(),
                item.getRelatedCompany(),
                item.getSourceName(), item.getSourceUrl(), item.getExternalKey(),
                item.getCity() == null ? null : item.getCity().getId(),
                item.getCity() == null ? null : item.getCity().getDisplayName(), item.getSeverity(),
                item.getIssuedAt(), item.getExpiresAt(), item.getPublishedAt(), item.getRetrievedAt(),
                item.getDetailsJson(), bookmarked, stale);
    }

    private User user(String email) {
        return userRepository.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private static List<Long> parseIds(String value) {
        if (value == null || value.isBlank()) return List.of();
        return java.util.Arrays.stream(value.split(",")).map(Long::valueOf).toList();
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 50) throw new IllegalArgumentException("Invalid page or page size");
    }
}
