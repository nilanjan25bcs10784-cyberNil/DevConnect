package com.devconnect.DevConnect.dto.project;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.List;

/**
 * Request DTO for partial update of a project (PATCH /api/v1/projects/{projectId}).
 * Omitted fields remain unchanged. Explicit null values are also treated as unchanged
 * (use PUT full update to clear optional fields).
 */
public class PatchProjectRequest {

    private String projectTitle;
    private String projectDescription;
    private Long ownerId;
    private List<String> skills;
    private List<String> techStack;

    @JsonAlias("githubUrl")
    private String gitHubUrl;

    private List<ProjectMemberRequest> members;

    public PatchProjectRequest() {}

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
