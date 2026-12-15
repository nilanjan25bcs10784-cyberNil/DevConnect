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
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DuplicateResourceException;
import com.devconnect.DevConnect.service.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    private ProjectServiceImpl projectService;

    @BeforeEach
    void setUp() {
        SkillResolver skillResolver = new SkillResolver(skillRepository);
        ProjectMapper projectMapper = new ProjectMapper();
        projectService = new ProjectServiceImpl(projectRepository, developerRepository, skillResolver, projectMapper);
    }

    @Test
    void createProjectResolvesOwnerMembersAndTechStack() {
        Developer owner = new Developer("Alice", "alice@example.com", "111");
        owner.setId(1L);
        Developer member = new Developer("Bob", "bob@example.com", "222");
        member.setId(2L);

        CreateProjectRequest req = new CreateProjectRequest();
        req.setProjectTitle("DevConnect");
        req.setProjectDescription("API project");
        req.setOwnerId(1L);
        req.setSkills(List.of("REST"));
        req.setTechStack(List.of("Java"));
        req.setGitHubUrl("https://github.com/alice/devconnect");
        req.setMembers(List.of(new ProjectMemberRequest(2L, null)));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(developerRepository.findById(2L)).thenReturn(Optional.of(member));
        when(projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerId("DevConnect", 1L)).thenReturn(false);
        when(projectRepository.existsByGitHubUrlIgnoreCase("https://github.com/alice/devconnect")).thenReturn(false);
        when(skillRepository.findByNameIgnoreCase("Java")).thenReturn(Optional.of(new Skill("Java")));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> {
            Project p = inv.getArgument(0);
            p.setProjectId(10L);
            return p;
        });

        ProjectResponse response = projectService.createProject(req);

        assertEquals(10L, response.getProjectId());
        assertEquals(1L, response.getOwner().getId());
        assertEquals(1, response.getMembers().size());
        assertEquals(ProjectMemberRole.MEMBER, response.getMembers().get(0).getRole());
        assertEquals(List.of("Java"), response.getTechStack());
        assertEquals(List.of("REST"), response.getSkills());
    }

    @Test
    void createProjectMissingOwnerThrowsNotFound() {
        CreateProjectRequest req = new CreateProjectRequest();
        req.setProjectTitle("DevConnect");
        req.setProjectDescription("Desc");
        req.setOwnerId(99L);

        when(developerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> projectService.createProject(req));
    }

    @Test
    void createProjectDuplicateTitleForOwnerThrowsConflict() {
        Developer owner = new Developer("Alice", "alice@example.com", "111");
        owner.setId(1L);

        CreateProjectRequest req = new CreateProjectRequest();
        req.setProjectTitle("DevConnect");
        req.setProjectDescription("Desc");
        req.setOwnerId(1L);

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerId("DevConnect", 1L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> projectService.createProject(req));
    }

    @Test
    void replaceAndPatchProjectBehaveCorrectly() {
        Developer owner = new Developer("Alice", "alice@example.com", "111");
        owner.setId(1L);
        Developer member = new Developer("Bob", "bob@example.com", "222");
        member.setId(2L);

        Project existing = new Project();
        existing.setProjectId(5L);
        existing.setProjectTitle("Old Title");
        existing.setProjectDescription("Old Desc");
        existing.setProjectOwner(owner);
        existing.setGitHubUrl("https://github.com/old");

        ProjectMember pm = new ProjectMember();
        pm.setProject(existing);
        pm.setDeveloper(member);
        pm.setRole(ProjectMemberRole.MEMBER);
        existing.getMembers().add(pm);

        UpdateProjectRequest putReq = new UpdateProjectRequest();
        putReq.setProjectTitle("New Title");
        putReq.setProjectDescription("New Desc");
        putReq.setOwnerId(1L);
        putReq.setGitHubUrl(null);
        putReq.setMembers(List.of(new ProjectMemberRequest(2L, ProjectMemberRole.MENTOR)));

        when(projectRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot("New Title", 1L, 5L))
                .thenReturn(false);
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponse putResp = projectService.replaceProject(5L, putReq);
        assertNull(putResp.getGitHubUrl());
        assertEquals(ProjectMemberRole.MENTOR, putResp.getMembers().get(0).getRole());

        PatchProjectRequest patchReq = new PatchProjectRequest();
        patchReq.setProjectDescription("Patched Desc");

        ProjectResponse patchResp = projectService.updateProject(5L, patchReq);
        assertEquals("New Title", patchResp.getProjectTitle());
        assertEquals("Patched Desc", patchResp.getProjectDescription());
        assertEquals(1, patchResp.getMembers().size());
    }

    @Test
    void getProjectsByDeveloperIdMissingDeveloperThrowsNotFound() {
        when(developerRepository.existsById(404L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> projectService.getProjectsByDeveloperId(404L));
    }
}
