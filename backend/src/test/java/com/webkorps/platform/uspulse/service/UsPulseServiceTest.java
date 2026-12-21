package com.webkorps.platform.uspulse.service;

import com.webkorps.platform.identity.entity.User;
import com.webkorps.platform.identity.repository.UserRepository;
import com.webkorps.platform.uspulse.dto.UsPulseQuizAttemptRequest;
import com.webkorps.platform.uspulse.entity.*;
import com.webkorps.platform.uspulse.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsPulseServiceTest {
    @Mock UsPulseCityRepository cityRepository;
    @Mock UsPulseFeedItemRepository feedRepository;
    @Mock UsPulseBookmarkRepository bookmarkRepository;
    @Mock UsPulseQuizQuestionRepository questionRepository;
    @Mock UsPulseQuizOptionRepository optionRepository;
    @Mock UsPulseQuizAttemptRepository attemptRepository;
    @Mock UserRepository userRepository;
    UsPulseService service;

    @BeforeEach
    void setUp() {
        service = new UsPulseService(cityRepository, feedRepository, bookmarkRepository, questionRepository,
                optionRepository, attemptRepository, userRepository,
                Clock.fixed(Instant.parse("2026-12-10T17:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void bookmarkUsesAuthenticatedEmailAndIsIdempotent() {
        User employee = user(24L, "employee@wtp.test");
        UsPulseFeedItem item = new UsPulseFeedItem();
        item.setId(93L);
        when(userRepository.findByEmail(employee.getEmail())).thenReturn(Optional.of(employee));
        when(feedRepository.findById(93L)).thenReturn(Optional.of(item));
        when(bookmarkRepository.existsByUserIdAndFeedItemId(24L, 93L)).thenReturn(false, true);

        service.bookmark(employee.getEmail(), 93L);
        service.bookmark(employee.getEmail(), 93L);

        ArgumentCaptor<UsPulseBookmark> captor = ArgumentCaptor.forClass(UsPulseBookmark.class);
        verify(bookmarkRepository).save(captor.capture());
        assertEquals(employee, captor.getValue().getUser());
        assertEquals(item, captor.getValue().getFeedItem());
        verify(bookmarkRepository, times(2)).existsByUserIdAndFeedItemId(24L, 93L);
    }

    @Test
    void quizAttemptStoresEmployeeAndScoresExactSetOfCorrectAnswers() {
        User employee = user(8L, "learner@wtp.test");
        UsPulseQuizQuestion question = new UsPulseQuizQuestion();
        question.setId(11L);
        question.setActive(true);
        question.setExplanation("The IANA identifier applies DST rules.");
        UsPulseQuizOption correct = option(101L, question, true);
        UsPulseQuizOption wrong = option(102L, question, false);
        UsPulseQuizAttempt persisted = new UsPulseQuizAttempt();
        persisted.setId(203L);
        when(userRepository.findByEmail(employee.getEmail())).thenReturn(Optional.of(employee));
        when(questionRepository.findById(11L)).thenReturn(Optional.of(question));
        when(optionRepository.findByQuestionIdAndIdIn(11L, List.of(101L))).thenReturn(List.of(correct));
        when(optionRepository.findByQuestionIdAndCorrectTrue(11L)).thenReturn(List.of(correct));
        when(attemptRepository.save(any())).thenAnswer(invocation -> {
            UsPulseQuizAttempt value = invocation.getArgument(0);
            persisted.setUser(value.getUser());
            persisted.setQuestion(value.getQuestion());
            persisted.setSelectedOptionIds(value.getSelectedOptionIds());
            persisted.setCorrect(value.isCorrect());
            return persisted;
        });

        var result = service.attempt(employee.getEmail(), 11L, new UsPulseQuizAttemptRequest(List.of(101L)));

        assertTrue(result.correct());
        assertEquals("The IANA identifier applies DST rules.", result.explanation());
        assertEquals(203L, result.attemptId());
        assertSame(employee, persisted.getUser());
        assertEquals("101", persisted.getSelectedOptionIds());
        assertFalse(wrong.isCorrect());
    }

    @Test
    void rejectsAnswerOptionThatDoesNotBelongToQuestion() {
        User employee = user(8L, "learner@wtp.test");
        UsPulseQuizQuestion question = new UsPulseQuizQuestion();
        question.setActive(true);
        when(userRepository.findByEmail(employee.getEmail())).thenReturn(Optional.of(employee));
        when(questionRepository.findById(11L)).thenReturn(Optional.of(question));
        when(optionRepository.findByQuestionIdAndIdIn(11L, List.of(999L))).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> service.attempt(employee.getEmail(), 11L,
                new UsPulseQuizAttemptRequest(List.of(999L))));
        verify(attemptRepository, never()).save(any());
    }

    private static User user(Long id, String email) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        return user;
    }

    private static UsPulseQuizOption option(Long id, UsPulseQuizQuestion question, boolean correct) {
        UsPulseQuizOption option = new UsPulseQuizOption();
        option.setId(id);
        option.setQuestion(question);
        option.setCorrect(correct);
        return option;
    }
}
