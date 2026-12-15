package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.Skill;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class EntityMappingTest {

    @Test
    void jpaEntityMappingsAreConsistent() {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .build();
        try {
            Metadata metadata = new MetadataSources(registry)
                    .addAnnotatedClass(Developer.class)
                    .addAnnotatedClass(Project.class)
                    .addAnnotatedClass(ProjectMember.class)
                    .addAnnotatedClass(Skill.class)
                    .buildMetadata();

            assertNotNull(metadata.getEntityBinding(Developer.class.getName()));
            assertNotNull(metadata.getEntityBinding(Project.class.getName()));
            assertNotNull(metadata.getEntityBinding(ProjectMember.class.getName()));
            assertNotNull(metadata.getEntityBinding(Skill.class.getName()));
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
