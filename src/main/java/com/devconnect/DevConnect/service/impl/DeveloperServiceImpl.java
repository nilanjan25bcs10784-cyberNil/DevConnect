package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.DuplicateResourceException;
import com.devconnect.DevConnect.service.InvalidRequestException;
import com.devconnect.DevConnect.service.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;
    private final DeveloperMapper developerMapper;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            SkillResolver skillResolver,
            DeveloperMapper developerMapper
    ) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
        this.developerMapper = developerMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(developerMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DeveloperResponse> getDeveloperById(Long id) {
        return developerRepository.findById(id)
                .map(developerMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return developerRepository.getDeveloperBySkill(skill.trim()).stream()
                .map(developerMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        requireNonBlank(request.getName(), "name");
        requireNonBlank(request.getPhoneNumber(), "phoneNumber");
        requireNonBlank(request.getEmail(), "email");
        requireNonBlank(request.getBio(), "bio");
        validateYearsOfExperience(request.getYearsOfExperience());

        String email = request.getEmail().trim();
        String phoneNumber = request.getPhoneNumber().trim();

        if (developerRepository.findByEmailIgnoreCase(email).isPresent()
                || developerRepository.findByPhoneNumber(phoneNumber).isPresent()) {
            throw new DuplicateResourceException("Developer with the same email or phone number already exists");
        }

        List<Skill> resolvedSkills = skillResolver.resolveSkills(request.getSkills());
        Developer developer = developerMapper.toNewEntity(request, resolvedSkills);
        Developer saved = developerRepository.save(developer);
        return developerMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long id, UpdateDeveloperRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + id));

        requireNonBlank(request.getName(), "name");
        requireNonBlank(request.getPhoneNumber(), "phoneNumber");
        requireNonBlank(request.getEmail(), "email");
        requireNonBlank(request.getBio(), "bio");
        validateYearsOfExperience(request.getYearsOfExperience());

        String email = request.getEmail().trim();
        String phoneNumber = request.getPhoneNumber().trim();

        if (developerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)
                || developerRepository.existsByPhoneNumberAndIdNot(phoneNumber, id)) {
            throw new DuplicateResourceException("Another developer already uses that email or phone number");
        }

        List<Skill> resolvedSkills = skillResolver.resolveSkills(request.getSkills());
        developerMapper.applyFullUpdate(existing, request, resolvedSkills);
        Developer saved = developerRepository.save(existing);
        return developerMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, PatchDeveloperRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Developer existing = developerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + id));

        if (request.getName() != null) {
            requireNonBlank(request.getName(), "name");
        }
        if (request.getPhoneNumber() != null) {
            requireNonBlank(request.getPhoneNumber(), "phoneNumber");
            if (developerRepository.existsByPhoneNumberAndIdNot(request.getPhoneNumber().trim(), id)) {
                throw new DuplicateResourceException("Another developer already uses that phone number");
            }
        }
        if (request.getEmail() != null) {
            requireNonBlank(request.getEmail(), "email");
            if (developerRepository.existsByEmailIgnoreCaseAndIdNot(request.getEmail().trim(), id)) {
                throw new DuplicateResourceException("Another developer already uses that email");
            }
        }
        if (request.getBio() != null) {
            requireNonBlank(request.getBio(), "bio");
        }
        validateYearsOfExperience(request.getYearsOfExperience());

        List<Skill> resolvedSkills = request.getSkills() != null
                ? skillResolver.resolveSkills(request.getSkills())
                : null;

        developerMapper.applyPartialUpdate(existing, request, resolvedSkills);
        Developer saved = developerRepository.save(existing);
        return developerMapper.toResponse(saved);
    }

    private void requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(fieldName + " is required and must not be blank");
        }
    }

    private void validateYearsOfExperience(Double yearsOfExperience) {
        if (yearsOfExperience != null && (yearsOfExperience < 0 || yearsOfExperience > 60)) {
            throw new InvalidRequestException("yearsOfExperience must be between 0 and 60");
        }
    }
}
