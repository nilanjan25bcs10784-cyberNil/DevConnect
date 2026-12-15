package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.ProjectMemberSummary;
import com.devconnect.DevConnect.dto.project.ProjectOwnerSummary;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.Skill;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Maps Project persistence entities to bounded ProjectResponse DTOs.
 */
@Component
class ProjectMapper {

    ProjectResponse toResponse(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(project.getProjectId());
        response.setProjectTitle(project.getProjectTitle());
        response.setProjectDescription(project.getProjectDescription());
        response.setGitHubUrl(project.getGitHubUrl());
        response.setProjectCreatedAt(project.getProjectCreatedAt());

        response.setSkills(project.getSkills() == null ? List.of() : List.copyOf(project.getSkills()));

        List<String> techStackNames = project.getTechStack() == null
                ? List.of()
                : project.getTechStack().stream()
                        .map(Skill::getName)
                        .toList();
        response.setTechStack(techStackNames);

        Developer owner = project.getProjectOwner();
        if (owner != null) {
            response.setOwner(new ProjectOwnerSummary(owner.getId(), owner.getName(), owner.getEmail()));
        }

        List<ProjectMemberSummary> memberSummaries = project.getMembers() == null
                ? List.of()
                : project.getMembers().stream()
                        .map(this::toMemberSummary)
                        .toList();
        response.setMembers(memberSummaries);

        return response;
    }

    private ProjectMemberSummary toMemberSummary(ProjectMember member) {
        Developer dev = member.getDeveloper();
        return new ProjectMemberSummary(
                dev != null ? dev.getId() : null,
                dev != null ? dev.getName() : null,
                member.getRole(),
                member.getJoinedAt()
        );
    }
}
