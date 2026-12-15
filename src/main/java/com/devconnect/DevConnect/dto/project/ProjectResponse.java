package com.devconnect.DevConnect.dto.project;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for Project single-object and list endpoints.
 * Related owner and members are represented via bounded summary DTOs.
 */
public class ProjectResponse {

    private Long projectId;
    private String projectTitle;
    private String projectDescription;
    private List<String> skills;
    private List<String> techStack;
    private ProjectOwnerSummary owner;
    private List<ProjectMemberSummary> members;
    private String gitHubUrl;
    private LocalDateTime projectCreatedAt;

    public ProjectResponse() {}

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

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

    public ProjectOwnerSummary getOwner() {
        return owner;
    }

    public void setOwner(ProjectOwnerSummary owner) {
        this.owner = owner;
    }

    public List<ProjectMemberSummary> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberSummary> members) {
        this.members = members;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
    }

    public LocalDateTime getProjectCreatedAt() {
        return projectCreatedAt;
    }

    public void setProjectCreatedAt(LocalDateTime projectCreatedAt) {
        this.projectCreatedAt = projectCreatedAt;
    }
}
