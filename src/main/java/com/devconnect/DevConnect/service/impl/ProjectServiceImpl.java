package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.PatchProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.DuplicateResourceException;
import com.devconnect.DevConnect.service.InvalidRequestException;
import com.devconnect.DevConnect.service.ProjectService;
import com.devconnect.DevConnect.service.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;
    private final ProjectMapper projectMapper;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillResolver skillResolver,
            ProjectMapper projectMapper
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
        this.projectMapper = projectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(projectMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProjectResponse> getProjectById(Long projectId) {
        return projectRepository.findById(projectId)
                .map(projectMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return projectRepository.findBySkillIgnoreCase(skill.trim()).stream()
                .map(projectMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        return projectRepository.findByDeveloperId(developerId).stream()
                .map(projectMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        requireNonBlank(request.getProjectTitle(), "projectTitle");
        requireNonBlank(request.getProjectDescription(), "projectDescription");
        if (request.getOwnerId() == null) {
            throw new InvalidRequestException("ownerId is required");
        }

        String title = request.getProjectTitle().trim();
        String description = request.getProjectDescription().trim();
        String gitHubUrl = trimToNull(request.getGitHubUrl());

        Developer owner = developerRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Owner developer not found with id: " + request.getOwnerId()));

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerId(title, owner.getId())) {
            throw new DuplicateResourceException("Project with the same title already exists for this owner");
        }
        if (gitHubUrl != null && projectRepository.existsByGitHubUrlIgnoreCase(gitHubUrl)) {
            throw new DuplicateResourceException("Project with the same GitHub URL already exists");
        }

        Project project = new Project();
        project.setProjectTitle(title);
        project.setProjectDescription(description);
        project.setProjectOwner(owner);
        project.setGitHubUrl(gitHubUrl);
        project.setSkills(skillResolver.normalizeSkillNames(request.getSkills()));
        project.setTechStack(skillResolver.resolveSkills(request.getTechStack()));
        syncMembers(project, request.getMembers());

        Project saved = projectRepository.save(project);
        return projectMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, UpdateProjectRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        requireNonBlank(request.getProjectTitle(), "projectTitle");
        requireNonBlank(request.getProjectDescription(), "projectDescription");
        if (request.getOwnerId() == null) {
            throw new InvalidRequestException("ownerId is required");
        }

        String title = request.getProjectTitle().trim();
        String description = request.getProjectDescription().trim();
        String gitHubUrl = trimToNull(request.getGitHubUrl());

        Developer owner = developerRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new ResourceNotFoundException("Owner developer not found with id: " + request.getOwnerId()));

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(title, owner.getId(), projectId)) {
            throw new DuplicateResourceException("Another project with the same title already exists for this owner");
        }
        if (gitHubUrl != null && projectRepository.existsByGitHubUrlIgnoreCaseAndProjectIdNot(gitHubUrl, projectId)) {
            throw new DuplicateResourceException("Another project with the same GitHub URL already exists");
        }

        existing.setProjectTitle(title);
        existing.setProjectDescription(description);
        existing.setProjectOwner(owner);
        existing.setGitHubUrl(gitHubUrl);
        existing.setSkills(skillResolver.normalizeSkillNames(request.getSkills()));
        existing.setTechStack(skillResolver.resolveSkills(request.getTechStack()));
        syncMembers(existing, request.getMembers());

        Project saved = projectRepository.save(existing);
        return projectMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, PatchProjectRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Project existing = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

        String nextTitle = existing.getProjectTitle();
        if (request.getProjectTitle() != null) {
            requireNonBlank(request.getProjectTitle(), "projectTitle");
            nextTitle = request.getProjectTitle().trim();
        }

        Developer nextOwner = existing.getProjectOwner();
        if (request.getOwnerId() != null) {
            nextOwner = developerRepository.findById(request.getOwnerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Owner developer not found with id: " + request.getOwnerId()));
        }

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(
                nextTitle, nextOwner.getId(), projectId)) {
            throw new DuplicateResourceException("Another project with the same title already exists for this owner");
        }

        if (request.getGitHubUrl() != null) {
            String nextGitHubUrl = trimToNull(request.getGitHubUrl());
            if (nextGitHubUrl != null && projectRepository.existsByGitHubUrlIgnoreCaseAndProjectIdNot(nextGitHubUrl, projectId)) {
                throw new DuplicateResourceException("Another project with the same GitHub URL already exists");
            }
            existing.setGitHubUrl(nextGitHubUrl);
        }

        existing.setProjectTitle(nextTitle);
        existing.setProjectOwner(nextOwner);

        if (request.getProjectDescription() != null) {
            requireNonBlank(request.getProjectDescription(), "projectDescription");
            existing.setProjectDescription(request.getProjectDescription().trim());
        }
        if (request.getSkills() != null) {
            existing.setSkills(skillResolver.normalizeSkillNames(request.getSkills()));
        }
        if (request.getTechStack() != null) {
            existing.setTechStack(skillResolver.resolveSkills(request.getTechStack()));
        }
        if (request.getMembers() != null) {
            syncMembers(existing, request.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return projectMapper.toResponse(saved);
    }

    /**
     * Synchronizes project members in place so continuing members retain their IDs and joinedAt
     * timestamps and Hibernate does not violate the (developer_id, project_id) unique constraint.
     */
    private void syncMembers(Project project, List<ProjectMemberRequest> memberRequests) {
        Map<Long, ProjectMemberRole> desiredRoles = new LinkedHashMap<>();
        if (memberRequests != null) {
            for (ProjectMemberRequest memberReq : memberRequests) {
                if (memberReq == null || memberReq.getDeveloperId() == null) {
                    throw new InvalidRequestException("Each project member must specify a non-null developerId");
                }
                if (desiredRoles.containsKey(memberReq.getDeveloperId())) {
                    throw new DuplicateResourceException("Duplicate member developerId in request: " + memberReq.getDeveloperId());
                }
                ProjectMemberRole role = memberReq.getRole() != null ? memberReq.getRole() : ProjectMemberRole.MEMBER;
                desiredRoles.put(memberReq.getDeveloperId(), role);
            }
        }

        if (project.getMembers() == null) {
            project.setMembers(new ArrayList<>());
        }

        Map<Long, ProjectMember> existingByDevId = new LinkedHashMap<>();
        for (ProjectMember existingMember : project.getMembers()) {
            if (existingMember.getDeveloper() != null && existingMember.getDeveloper().getId() != null) {
                existingByDevId.put(existingMember.getDeveloper().getId(), existingMember);
            }
        }

        // Remove members that are no longer in the desired list
        project.getMembers().removeIf(m ->
                m.getDeveloper() == null || !desiredRoles.containsKey(m.getDeveloper().getId()));

        // Update existing members and add new ones
        for (Map.Entry<Long, ProjectMemberRole> entry : desiredRoles.entrySet()) {
            Long developerId = entry.getKey();
            ProjectMemberRole role = entry.getValue();

            ProjectMember existingMember = existingByDevId.get(developerId);
            if (existingMember != null) {
                existingMember.setRole(role);
            } else {
                Developer memberDev = developerRepository.findById(developerId)
                        .orElseThrow(() -> new ResourceNotFoundException("Member developer not found with id: " + developerId));
                ProjectMember newMember = new ProjectMember();
                newMember.setProject(project);
                newMember.setDeveloper(memberDev);
                newMember.setRole(role);
                project.getMembers().add(newMember);
            }
        }
    }

    private void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(fieldName + " is required and must not be blank");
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
