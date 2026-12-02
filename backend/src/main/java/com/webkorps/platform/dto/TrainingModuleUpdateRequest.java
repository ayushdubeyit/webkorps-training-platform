package com.webkorps.platform.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class TrainingModuleUpdateRequest {

    @Positive(message = "Domain ID must be positive")
    private Long domainId;

    @Size(max = 200, message = "Title must be at most 200 characters")
    private String title;

    @Size(max = 5000, message = "Description must be at most 5000 characters")
    private String description;

    private boolean domainIdProvided;

    public TrainingModuleUpdateRequest() {
    }

    /** Retains the service-test convenience constructor; null represents an omitted field. */
    public TrainingModuleUpdateRequest(Long domainId, String title, String description) {
        if (domainId != null) {
            setDomainId(domainId);
        }
        this.title = title;
        this.description = description;
    }

    @JsonSetter("domainId")
    public void setDomainId(Long domainId) {
        this.domainId = domainId;
        this.domainIdProvided = true;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long domainId() {
        return domainId;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    @JsonIgnore
    public boolean domainIdProvided() {
        return domainIdProvided;
    }
}
