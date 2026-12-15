package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;

import java.util.List;
import java.util.Optional;

public interface DeveloperService {

    /**
     * Retrieves all developer profiles.
     */
    List<DeveloperResponse> getAllDevelopers();

    /**
     * Retrieves a developer profile by ID.
     */
    Optional<DeveloperResponse> getDeveloperById(Long id);

    /**
     * Searches developers by skill name (case-insensitive).
     */
    List<DeveloperResponse> getDevelopersBySkill(String skill);

    /**
     * Creates a new developer profile.
     */
    DeveloperResponse createDeveloper(CreateDeveloperRequest request);

    /**
     * Replaces an existing developer profile (full update).
     */
    DeveloperResponse replaceDeveloper(Long id, UpdateDeveloperRequest request);

    /**
     * Partially updates an existing developer profile.
     */
    DeveloperResponse updateDeveloper(Long id, PatchDeveloperRequest request);
}
