package com.devconnect.DevConnect.dto.project;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Request DTO for full replacement of a project (PUT /api/v1/projects/{projectId}).
 * Required fields must be provided; optional fields (gitHubUrl, skills, techStack, members)
 * replace existing values when omitted or null.
 */
public class UpdateProjectRequest {

    @NotBlank(message = "Project title is required and must not be blank")
    private String projectTitle;

    @NotBlank(message = "Project description is required and must not be blank")
    private String projectDescription;

    @NotNull(message = "Owner developer ID is required")
    private Long ownerId;

    private List<String> skills;

    private List<String> techStack;

    @JsonAlias("githubUrl")
    private String gitHubUrl;

    @Valid
    private List<ProjectMemberRequest> members;

    public UpdateProjectRequest() {}

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getProjectDescription() {
        return projectDescription;
    }

    public void setProjectDescription(String projectDescription) {
        this.projectDescription = projectDescription;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
    }

    public List<ProjectMemberRequest> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequest> members) {
        this.members = members;
    }
}
