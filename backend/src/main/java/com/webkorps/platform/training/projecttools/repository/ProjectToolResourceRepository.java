package com.webkorps.platform.training.projecttools.repository;

import com.webkorps.platform.training.projecttools.entity.ProjectToolResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectToolResourceRepository extends JpaRepository<ProjectToolResource, Long> {
    List<ProjectToolResource> findAllByToolIdOrderByCreatedAtDescIdDesc(String toolId);

    List<ProjectToolResource> findAllByToolIdAndTypeOrderByCreatedAtDescIdDesc(String toolId, String type);
}
