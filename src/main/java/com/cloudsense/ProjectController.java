package com.cloudsense;

import java.security.Principal;
import java.time.OffsetDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class ProjectController {
    record Draft(
            @NotBlank @Pattern(regexp = "[a-z0-9][a-z0-9-]{0,62}") String name,
            @NotBlank @Pattern(regexp = "[a-zA-Z0-9-]{1,39}/(?!\\.{1,2}$)[a-zA-Z0-9._-]{1,100}") String repository,
            @NotBlank @Pattern(regexp = "[a-zA-Z0-9][a-zA-Z0-9._/-]{0,127}") String branch) {}

    record Project(long id, String owner, String name, String repository, String branch, OffsetDateTime created) {}

    private static final String SELECT = """
            SELECT id, owner, name, repository, branch, created_at AS created FROM cloudsense.projects
            """;

    private final JdbcClient db;

    ProjectController(JdbcClient db) {
        this.db = db;
    }

    @GetMapping("/api/projects")
    List<Project> mine(Principal principal) {
        return db.sql(SELECT + "WHERE owner = ? ORDER BY id DESC")
                .param(principal.getName()).query(Project.class).list();
    }

    @GetMapping("/api/admin/projects")
    List<Project> all() {
        return db.sql(SELECT + "ORDER BY id DESC").query(Project.class).list();
    }

    @PostMapping("/api/projects")
    @ResponseStatus(HttpStatus.CREATED)
    void create(@Valid @RequestBody Draft draft, Principal principal) {
        int inserted = db.sql("""
                INSERT INTO cloudsense.projects (owner, name, repository, branch)
                VALUES (?, ?, ?, ?) ON CONFLICT (owner, name) DO NOTHING
                """).param(principal.getName()).param(draft.name()).param(draft.repository())
                .param(draft.branch()).update();
        if (inserted == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }
}
