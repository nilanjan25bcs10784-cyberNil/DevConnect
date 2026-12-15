package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.Skill;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Maps between Developer persistence entities and Developer DTOs.
 */
@Component
class DeveloperMapper {

    DeveloperResponse toResponse(Developer developer) {
        DeveloperResponse response = new DeveloperResponse();
        response.setId(developer.getId());
        response.setName(developer.getName());
        response.setPhoneNumber(developer.getPhoneNumber());
        response.setEmail(developer.getEmail());
        response.setBio(developer.getBio());
        response.setCity(developer.getCity());
        response.setYearsOfExperience(developer.getYearsOfExperience());
        response.setGithubUrl(developer.getGithubInURL());
        response.setLinkedInUrl(developer.getLinkedInURL());
        response.setCreatedAt(developer.getCreatedAt());
        response.setUpdatedAt(developer.getUpdatedAt());

        List<String> skillNames = developer.getSkills() == null
                ? List.of()
                : developer.getSkills().stream()
                        .map(Skill::getName)
                        .toList();
        response.setSkills(skillNames);

        List<Long> ownedIds = developer.getOwnedProjects() == null
                ? List.of()
                : developer.getOwnedProjects().stream()
                        .map(Project::getProjectId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();
        response.setOwnedProjectIds(ownedIds);

        List<Long> joinedIds = developer.getJoinedProjects() == null
                ? List.of()
                : developer.getJoinedProjects().stream()
                        .map(ProjectMember::getProject)
                        .filter(Objects::nonNull)
                        .map(Project::getProjectId)
                        .filter(Objects::nonNull)
                        .distinct()
                        .toList();
        response.setJoinedProjectIds(joinedIds);

        return response;
    }

    Developer toNewEntity(CreateDeveloperRequest request, List<Skill> resolvedSkills) {
        Developer developer = new Developer();
        developer.setName(request.getName().trim());
        developer.setPhoneNumber(request.getPhoneNumber().trim());
        developer.setEmail(request.getEmail().trim());
        developer.setBio(request.getBio().trim());
        developer.setCity(trimToNull(request.getCity()));
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubInURL(trimToNull(request.getGithubUrl()));
        developer.setLinkedInURL(trimToNull(request.getLinkedInUrl()));
        developer.setSkills(resolvedSkills);
        return developer;
    }

    void applyFullUpdate(Developer target, UpdateDeveloperRequest request, List<Skill> resolvedSkills) {
        target.setName(request.getName().trim());
        target.setPhoneNumber(request.getPhoneNumber().trim());
        target.setEmail(request.getEmail().trim());
        target.setBio(request.getBio().trim());
        target.setCity(trimToNull(request.getCity()));
        target.setYearsOfExperience(request.getYearsOfExperience());
        target.setGithubInURL(trimToNull(request.getGithubUrl()));
        target.setLinkedInURL(trimToNull(request.getLinkedInUrl()));
        target.setSkills(resolvedSkills);
    }

    void applyPartialUpdate(Developer target, PatchDeveloperRequest request, List<Skill> resolvedSkills) {
        if (request.getName() != null) {
            target.setName(request.getName().trim());
        }
        if (request.getPhoneNumber() != null) {
            target.setPhoneNumber(request.getPhoneNumber().trim());
        }
        if (request.getEmail() != null) {
            target.setEmail(request.getEmail().trim());
        }
        if (request.getBio() != null) {
            target.setBio(request.getBio().trim());
        }
        if (request.getCity() != null) {
            target.setCity(trimToNull(request.getCity()));
        }
        if (request.getYearsOfExperience() != null) {
            target.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getGithubUrl() != null) {
            target.setGithubInURL(trimToNull(request.getGithubUrl()));
        }
        if (request.getLinkedInUrl() != null) {
            target.setLinkedInURL(trimToNull(request.getLinkedInUrl()));
        }
        if (resolvedSkills != null) {
            target.setSkills(resolvedSkills);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
