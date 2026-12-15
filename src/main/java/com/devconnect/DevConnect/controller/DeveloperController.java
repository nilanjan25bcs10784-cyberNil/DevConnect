package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    @GetMapping
    public ResponseEntity<List<DeveloperResponse>> getAllDevelopers() {
        return ResponseEntity.ok(developerService.getAllDevelopers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeveloperResponse> getDeveloperById(@PathVariable Long id) {
        return developerService.getDeveloperById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public ResponseEntity<List<DeveloperResponse>> getDevelopersBySkill(@RequestParam String skill) {
        return ResponseEntity.ok(developerService.getDevelopersBySkill(skill));
    }

    @PostMapping
    public ResponseEntity<?> createDeveloper(@RequestBody CreateDeveloperRequest request) {
        return ControllerSupport.handle(() ->
                ResponseEntity.status(HttpStatus.CREATED)
                        .body(developerService.createDeveloper(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> replaceDeveloper(
            @PathVariable Long id,
            @RequestBody UpdateDeveloperRequest request
    ) {
        return ControllerSupport.handle(() ->
                ResponseEntity.ok(developerService.replaceDeveloper(id, request)));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<?> updateDeveloper(
            @PathVariable Long id,
            @RequestBody PatchDeveloperRequest request
    ) {
        return ControllerSupport.handle(() ->
                ResponseEntity.ok(developerService.updateDeveloper(id, request)));
    }
}
