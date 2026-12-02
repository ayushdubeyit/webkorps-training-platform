package com.webkorps.platform.training.module.repository;

import com.webkorps.platform.training.module.entity.TrainingModuleFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TrainingModuleFileRepository extends JpaRepository<TrainingModuleFile, Long> {

    boolean existsByModuleIdAndSha256(Long moduleId, String sha256);

    Optional<TrainingModuleFile> findFirstByModuleIdOrderByCreatedAtDescIdDesc(Long moduleId);

    List<TrainingModuleFile> findAllByModuleId(Long moduleId);

    List<TrainingModuleFile> findAllByModuleIdOrderByCreatedAtDescIdDesc(Long moduleId);

    @Query("select count(file) from TrainingModuleFile file where file.module.id = :moduleId")
    long countByModuleId(@Param("moduleId") Long moduleId);

    @Query("select file from TrainingModuleFile file where file.id = :fileId and file.module.id = :moduleId")
    Optional<TrainingModuleFile> findByIdAndModuleId(@Param("fileId") Long fileId, @Param("moduleId") Long moduleId);
}
