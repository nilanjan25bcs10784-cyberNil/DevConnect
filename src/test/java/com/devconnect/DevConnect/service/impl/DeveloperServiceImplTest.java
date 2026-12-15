package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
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
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    private DeveloperServiceImpl developerService;

    @BeforeEach
    void setUp() {
        SkillResolver skillResolver = new SkillResolver(skillRepository);
        DeveloperMapper developerMapper = new DeveloperMapper();
        developerService = new DeveloperServiceImpl(developerRepository, skillResolver, developerMapper);
    }

    @Test
    void createDeveloperSuccessMapsSkillsAndReturnsResponse() {
        CreateDeveloperRequest req = new CreateDeveloperRequest();
        req.setName("Alice");
        req.setPhoneNumber("9990001111");
        req.setEmail("alice@example.com");
        req.setBio("Java developer");
        req.setCity("Bengaluru");
        req.setSkills(List.of("Java", "java", "Spring Boot"));
        req.setYearsOfExperience(3.0);

        when(developerRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.empty());
        when(developerRepository.findByPhoneNumber("9990001111")).thenReturn(Optional.empty());
        when(skillRepository.findByNameIgnoreCase("Java")).thenReturn(Optional.of(new Skill("Java")));
        when(skillRepository.findByNameIgnoreCase("Spring Boot")).thenReturn(Optional.empty());
        when(skillRepository.save(any(Skill.class))).thenAnswer(inv -> inv.getArgument(0));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> {
            Developer dev = inv.getArgument(0);
            dev.setId(1L);
            return dev;
        });

        DeveloperResponse response = developerService.createDeveloper(req);

        assertEquals(1L, response.getId());
        assertEquals("Alice", response.getName());
        assertEquals(List.of("Java", "Spring Boot"), response.getSkills());
        verify(developerRepository).save(any(Developer.class));
    }

    @Test
    void createDeveloperDuplicateThrowsConflict() {
        CreateDeveloperRequest req = new CreateDeveloperRequest();
        req.setName("Alice");
        req.setPhoneNumber("9990001111");
        req.setEmail("alice@example.com");
        req.setBio("Java developer");

        when(developerRepository.findByEmailIgnoreCase("alice@example.com"))
                .thenReturn(Optional.of(new Developer()));

        assertThrows(DuplicateResourceException.class, () -> developerService.createDeveloper(req));
        verify(developerRepository, never()).save(any());
    }

    @Test
    void replaceDeveloperOverwritesOptionalFieldsAndPreservesId() {
        Developer existing = new Developer("Old Name", "old@example.com", "111");
        existing.setId(5L);
        existing.setBio("Old bio");
        existing.setCity("Pune");
        existing.setLinkedInURL("https://linkedin.com/in/old");

        UpdateDeveloperRequest req = new UpdateDeveloperRequest();
        req.setName("New Name");
        req.setPhoneNumber("222");
        req.setEmail("new@example.com");
        req.setBio("New bio");
        req.setCity(null);
        req.setLinkedInUrl(null);
        req.setSkills(List.of("Docker"));

        when(developerRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(developerRepository.existsByEmailIgnoreCaseAndIdNot("new@example.com", 5L)).thenReturn(false);
        when(developerRepository.existsByPhoneNumberAndIdNot("222", 5L)).thenReturn(false);
        when(skillRepository.findByNameIgnoreCase("Docker")).thenReturn(Optional.of(new Skill("Docker")));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponse response = developerService.replaceDeveloper(5L, req);

        assertEquals(5L, response.getId());
        assertEquals("New Name", response.getName());
        assertNull(response.getCity());
        assertNull(response.getLinkedInUrl());
        assertEquals(List.of("Docker"), response.getSkills());
    }

    @Test
    void patchDeveloperKeepsOmittedAndNullFieldsUnchanged() {
        Developer existing = new Developer("Alice", "alice@example.com", "999");
        existing.setId(2L);
        existing.setBio("Backend dev");
        existing.setCity("Bengaluru");
        existing.setYearsOfExperience(4.5);
        existing.setSkills(List.of(new Skill("Java")));

        PatchDeveloperRequest req = new PatchDeveloperRequest();
        req.setCity("Mumbai");
        req.setBio(null);

        when(developerRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponse response = developerService.updateDeveloper(2L, req);

        assertEquals("Alice", response.getName());
        assertEquals("Backend dev", response.getBio());
        assertEquals("Mumbai", response.getCity());
        assertEquals(4.5, response.getYearsOfExperience());
        assertEquals(List.of("Java"), response.getSkills());
    }

    @Test
    void getDeveloperByIdMapsBoundedProjectIds() {
        Developer dev = new Developer("Alice", "alice@example.com", "999");
        dev.setId(1L);
        dev.setBio("Bio");

        Project owned = new Project();
        owned.setProjectId(10L);
        dev.setOwnedProjects(List.of(owned));

        Project joined = new Project();
        joined.setProjectId(20L);
        ProjectMember pm = new ProjectMember();
        pm.setProject(joined);
        pm.setDeveloper(dev);
        dev.setJoinedProjects(List.of(pm));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(dev));

        Optional<DeveloperResponse> response = developerService.getDeveloperById(1L);

        assertTrue(response.isPresent());
        assertEquals(List.of(10L), response.get().getOwnedProjectIds());
        assertEquals(List.of(20L), response.get().getJoinedProjectIds());
    }

    @Test
    void patchMissingDeveloperThrowsNotFound() {
        when(developerRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> developerService.updateDeveloper(99L, new PatchDeveloperRequest()));
    }
}
