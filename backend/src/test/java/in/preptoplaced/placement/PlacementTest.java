package in.preptoplaced.placement;

import in.preptoplaced.ai.GuidanceAi;
import in.preptoplaced.planner.PlanService;
import in.preptoplaced.planner.Profile;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.Principal;
import java.time.LocalDate;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlacementTest {
    private final Principal student = UUID.randomUUID()::toString;
    private final Principal other = UUID.randomUUID()::toString;
    private final GuidanceAi ai = mock(GuidanceAi.class);
    private PlacementController placement;
    private JdbcTemplate db;

    @BeforeEach
    void setup() {
        var source = new DriverManagerDataSource("jdbc:h2:mem:placement-" + student.getName()
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V1__accounts.sql"),
                new ClassPathResource("db/migration/V2__planner.sql"),
                new ClassPathResource("db/migration/V3__placement.sql"),
                new ClassPathResource("db/migration/V8__task_practice.sql"),
                new ClassPathResource("db/migration/V9__job_preparation.sql")).execute(source);
        db = new JdbcTemplate(source);
        var planner = new PlanService(db);
        placement = new PlacementController(db, planner, ai, new PlacementHistory(db));
        for (Principal principal : List.of(student, other)) {
            UUID user = UUID.fromString(principal.getName());
            db.update("INSERT INTO app_user(id,email,password_hash) VALUES(?,?,?)", user, user + "@example.org", "placeholder");
            planner.save(user, new Profile("Riya", "BTech", "Computer Engineering", 3, Map.of("Java", 3),
                    List.of("Backend"), List.of("Java Backend Developer"), 90, "Internship",
                    LocalDate.now().plusDays(60), List.of(), false));
        }
    }

    @Test
    void readsRealPdfOnlyAndRequiresConsentForExternalCalls() throws IOException {
        try (var doc = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            var page = new PDPage();
            doc.addPage(page);
            try (var stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(30, 700);
                stream.showText("I built a JavaScript timetable using React.");
                stream.endText();
            }
            doc.save(bytes);
            var multipart = new MockMultipartFile("file", "resume.pdf", "application/pdf", bytes.toByteArray());
            var review = placement.resume(student, multipart, false, null);
            var result = (Comparison.ResumeReport) review.comparison();
            assertEquals("RULE_BASED", review.source());
            assertTrue(result.found().contains("JavaScript"));
            assertTrue(result.gaps().contains("Java"));
            assertEquals("Built a JavaScript timetable using React.", result.revisions().getFirst().after());
            verifyNoInteractions(ai);
            assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM placement_analysis WHERE consent_at IS NOT NULL", Integer.class));
            var preview = placement.preview(student, multipart);
            placement.resume(student, multipart, true, new ResumePrivacy.Approval(preview.career(), preview.excerpt()));
            verify(ai).generate(anyString(), contains("timetable"));
            assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM placement_analysis WHERE consent_at IS NOT NULL", Integer.class));
        }
        var impostor = new MockMultipartFile("file","file.pdf","application/pdf","plain text".getBytes());
        assertThrows(ResponseStatusException.class, () -> placement.resume(student, impostor, true, null));
    }

    @Test
    void separatesJobRequirementsAndGuardsHistory() {
        var review = placement.job(student, new PlacementController.JobInput("""
                Required: Java, SQL and Spring Boot. Preferred: Docker.
                Qualifications: B.Tech. Experience: 0-2 years.
                Responsibilities: Build REST APIs.
                """, false));
        var result = (Comparison.JobReport) review.comparison();
        assertEquals(Set.of("Java", "SQL", "Spring Boot"), Set.copyOf(result.mandatory()));
        assertEquals(List.of("Docker"), result.preferred());
        assertEquals(List.of("Java"), result.found());
        assertTrue(result.gaps().contains("SQL"));
        assertFalse(result.experience().isEmpty());
        assertFalse(result.qualifications().isEmpty());
        assertFalse(result.responsibilities().isEmpty());
        var history = placement.history(student, "job",0);
        assertEquals(1, history.size());
        assertEquals(List.of("Java"), history.getFirst().found());
        assertTrue(placement.history(other, "job",0).isEmpty());
        UUID id = history.getFirst().id();
        assertThrows(ResponseStatusException.class, () -> placement.remove(other, id));
        placement.remove(student, id);
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM placement_skill", Integer.class));
        verifyNoInteractions(ai);
    }

    @Test
    void jobPlanKeepsOnlyCatalogueItemsAndRecalculatesAfterAChange() {
        var report = placement.job(student, new PlacementController.JobInput("""
                Java and SQL required, Docker preferred. Experience with Redis is a plus.
                Responsibilities: Build REST APIs for campus placements.
                Employer: Private Name. Contact private@example.com.
                """,false));
        var plan = report.plan();
        assertEquals(List.of("SQL","Docker","Redis","REST APIs"),plan.tasks().stream().map(JobPlan.Task::skill).toList());
        assertEquals(List.of("Required","Preferred","Preferred","Confirm relevance"),
                plan.tasks().stream().map(JobPlan.Task::priority).toList());
        assertEquals(120,plan.remainingMinutes());
        assertEquals(2,plan.studyDays());
        assertEquals(1,plan.tasks().get(2).firstDay());
        assertEquals(2,plan.tasks().get(2).lastDay());
        assertTrue(plan.tasks().getFirst().resourceUrl().startsWith("https://"));
        assertNull(plan.tasks().get(2).resourceUrl());
        assertFalse(plan.toString().contains("Private Name"));
        var saved = placement.history(student,"job",0).getFirst();
        assertTrue(saved.hasPlan());
        assertEquals(saved.id(),plan.id());
        var completed = new PlacementController.TaskUpdate(true);
        assertEquals(404,assertThrows(ResponseStatusException.class,
                () -> placement.jobPlan(other,plan.id())).getStatusCode().value());
        assertEquals(404,assertThrows(ResponseStatusException.class,
                () -> placement.updateTask(other,plan.id(),1,completed)).getStatusCode().value());
        assertEquals(plan,placement.jobPlan(student,plan.id()));
        assertThrows(ResponseStatusException.class,() -> placement.updateTask(student,plan.id(),100,completed));
        var updated = placement.updateTask(student,plan.id(),1,completed);
        assertEquals(75,updated.remainingMinutes());
        assertEquals(1,updated.studyDays());
        assertNull(updated.tasks().getFirst().firstDay());
        assertEquals(updated,placement.updateTask(student,plan.id(),1,completed));
        db.update("UPDATE student_profile SET daily_minutes=15 WHERE user_id=?",UUID.fromString(student.getName()));
        assertEquals(5,placement.jobPlan(student,plan.id()).studyDays());
        assertEquals(8,placement.updateTask(student,plan.id(),1,new PlacementController.TaskUpdate(false)).studyDays());
        placement.remove(student,plan.id());
        assertThrows(ResponseStatusException.class,() -> placement.jobPlan(student,plan.id()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM job_preparation",Integer.class));
        verifyNoInteractions(ai);
    }

    @Test
    void fallbackHandlesNoGapsAndDistinguishesMixedClauses() {
        var known = placement.job(student,new PlacementController.JobInput("Java is required for our backend role.",false));
        assertTrue(known.plan().tasks().isEmpty());
        assertEquals(0,known.plan().studyDays());
        assertFalse(placement.history(student,"job",0).getFirst().hasPlan());
        var result = placement.job(student,new PlacementController.JobInput("""
                Required: Java and Spring Boot, while Docker is preferred.
                SQL is optional but Git is mandatory. Kubernetes is not required.
                """,false));
        assertEquals(Set.of("Java","Spring Boot","Git"),Set.copyOf(result.comparison().mandatory()));
        assertEquals(Set.of("SQL","Docker"),Set.copyOf(result.comparison().preferred()));
        assertEquals(List.of("Kubernetes"),result.comparison().mentioned());
        db.update("DELETE FROM app_user WHERE id=?",UUID.fromString(student.getName()));
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM job_preparation",Integer.class));
    }

    @Test
    void olderChecklistsRemainReachableOnlyByTheirOwner() {
        Set<UUID> ids = new HashSet<>();
        for (int i = 0; i < 11; i++) {
            ids.add(placement.job(student, new PlacementController.JobInput("Campus role requires SQL.", false)).plan().id());
        }
        var first = placement.history(student,"job",0);
        var next = placement.history(student,"job",10);
        assertEquals(10,first.size());
        assertEquals(1,next.size());
        for (var item : first) assertTrue(ids.remove(item.id()));
        assertEquals(Set.of(next.getFirst().id()),ids);
        assertTrue(placement.history(other,"job",10).isEmpty());
        assertThrows(ResponseStatusException.class, () -> placement.history(student,"job",-1));
    }

    @Test
    void projectBookmarksArePrivateIdempotentAndReversible() {
        var idea = placement.projects(student).get("ideas").get(1);
        assertEquals("Lab booking API", idea.title());
        var save = new PlacementController.SaveInput(true);
        placement.save(student, idea.id(), save);
        placement.save(student, idea.id(), save);
        assertEquals(List.of(idea), placement.projects(student).get("saved"));
        assertTrue(placement.projects(other).get("saved").isEmpty());
        placement.save(student, idea.id(), new PlacementController.SaveInput(false));
        assertTrue(placement.projects(student).get("saved").isEmpty());
    }
}
