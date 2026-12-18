package com.webkorps.platform.uspulse.repository;

import com.webkorps.platform.uspulse.entity.UsPulseQuizQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UsPulseQuizQuestionRepository extends JpaRepository<UsPulseQuizQuestion, Long> {
    List<UsPulseQuizQuestion> findByActiveTrueOrderByIdAsc();
    List<UsPulseQuizQuestion> findByActiveTrueAndCategoryOrderByIdAsc(String category);
}
