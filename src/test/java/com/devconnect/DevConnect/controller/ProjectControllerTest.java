package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.ProjectOwnerSummary;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.service.DuplicateResourceException;
import com.devconnect.DevConnect.service.ProjectService;
import com.devconnect.DevConnect.service.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProjectControllerTest {

    @Mock
    private ProjectService projectService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ProjectController(projectService)).build();
    }

    @Test
    void projectEndpointsReturnExpectedDtosAndStatuses() throws Exception {
        ProjectResponse resp = new ProjectResponse();
        resp.setProjectId(10L);
        resp.setProjectTitle("DevConnect");
        resp.setProjectDescription("Collaboration API");
        resp.setOwner(new ProjectOwnerSummary(1L, "Alice", "alice@example.com"));
        resp.setSkills(List.of("REST"));
        resp.setTechStack(List.of("Java"));

        when(projectService.createProject(any())).thenReturn(resp);
        when(projectService.getAllProjects()).thenReturn(List.of(resp));
        when(projectService.getProjectById(10L)).thenReturn(Optional.of(resp));
        when(projectService.getProjectById(99L)).thenReturn(Optional.empty());
        when(projectService.getProjectsBySkill("Java")).thenReturn(List.of(resp));
        when(projectService.getProjectsByDeveloperId(1L)).thenReturn(List.of(resp));
        when(projectService.getProjectsByDeveloperId(99L)).thenThrow(new ResourceNotFoundException("Developer not found"));

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect",
                                  "projectDescription": "Collaboration API",
                                  "ownerId": 1,
                                  "skills": ["REST"],
                                  "techStack": ["Java"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(10))
                .andExpect(jsonPath("$.owner.id").value(1));

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(10));

        mockMvc.perform(get("/api/v1/projects/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect"));

        mockMvc.perform(get("/api/v1/projects/99"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(10));

        mockMvc.perform(get("/api/v1/projects/developer/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].projectId").value(10));

        mockMvc.perform(get("/api/v1/projects/developer/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void projectConflictAndPatchEndpoints() throws Exception {
        ProjectResponse patched = new ProjectResponse();
        patched.setProjectId(10L);
        patched.setProjectTitle("DevConnect");
        patched.setProjectDescription("Updated Desc");

        when(projectService.createProject(any()))
                .thenThrow(new DuplicateResourceException("Duplicate project"));
        when(projectService.updateProject(eq(10L), any())).thenReturn(patched);

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect",
                                  "projectDescription": "Desc",
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/v1/projects/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectDescription": "Updated Desc"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectDescription").value("Updated Desc"));
    }
}
