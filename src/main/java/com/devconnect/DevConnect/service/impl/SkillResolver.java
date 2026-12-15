package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Shared helper for normalizing skill name lists and resolving them to persisted Skill entities.
 */
@Component
class SkillResolver {

    private final SkillRepository skillRepository;

    SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    /**
     * Trims and deduplicates skill names case-insensitively while preserving order.
     */
    List<String> normalizeSkillNames(List<String> rawSkills) {
        if (rawSkills == null || rawSkills.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, String> uniqueByLower = new LinkedHashMap<>();
        for (String raw : rawSkills) {
            if (raw == null) {
                continue;
            }
            String trimmed = raw.trim();
            if (!trimmed.isEmpty()) {
                uniqueByLower.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
            }
        }
        return new ArrayList<>(uniqueByLower.values());
    }

    /**
     * Resolves normalized skill names to existing Skill entities or creates new ones when absent.
     */
    List<Skill> resolveSkills(List<String> rawSkills) {
        List<String> normalized = normalizeSkillNames(rawSkills);
        List<Skill> resolved = new ArrayList<>(normalized.size());
        for (String skillName : normalized) {
            Skill skill = skillRepository.findByNameIgnoreCase(skillName)
                    .orElseGet(() -> skillRepository.save(new Skill(skillName)));
            resolved.add(skill);
        }
        return resolved;
    }
}
