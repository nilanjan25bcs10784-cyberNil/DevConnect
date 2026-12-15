package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.PatchProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getAllProjects() {
        return ResponseEntity.ok(projectService.getAllProjects());
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<ProjectResponse> getProjectById(@PathVariable Long projectId) {
        return projectService.getProjectById(projectId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public ResponseEntity<List<ProjectResponse>> getProjectsBySkill(@RequestParam String skill) {
        return ResponseEntity.ok(projectService.getProjectsBySkill(skill));
    }

    @GetMapping("/developer/{developerId}")
    public ResponseEntity<?> getProjectsByDeveloperId(@PathVariable Long developerId) {
        return ControllerSupport.handle(() ->
                ResponseEntity.ok(projectService.getProjectsByDeveloperId(developerId)));
    }

    @PostMapping
    public ResponseEntity<?> createProject(@RequestBody CreateProjectRequest request) {
        return ControllerSupport.handle(() ->
                ResponseEntity.status(HttpStatus.CREATED)
                        .body(projectService.createProject(request)));
    }

    @PutMapping("/{projectId}")
    public ResponseEntity<?> replaceProject(
            @PathVariable Long projectId,
            @RequestBody UpdateProjectRequest request
    ) {
        return ControllerSupport.handle(() ->
                ResponseEntity.ok(projectService.replaceProject(projectId, request)));
    }

    @PatchMapping("/{projectId}")
    public ResponseEntity<?> updateProject(
            @PathVariable Long projectId,
            @RequestBody PatchProjectRequest request
    ) {
        return ControllerSupport.handle(() ->
                ResponseEntity.ok(projectService.updateProject(projectId, request)));
    }
}
