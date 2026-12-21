package com.webkorps.platform.uspulse.repository;

import com.webkorps.platform.uspulse.entity.UsPulseQuizOption;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UsPulseQuizOptionRepository extends JpaRepository<UsPulseQuizOption, Long> {
    List<UsPulseQuizOption> findByQuestionIdOrderByIdAsc(Long questionId);
    List<UsPulseQuizOption> findByQuestionIdAndIdIn(Long questionId, List<Long> ids);
    List<UsPulseQuizOption> findByQuestionIdAndCorrectTrue(Long questionId);
}
