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
                new ClassPathResource("db/migration/V3__placement.sql")).execute(source);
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
        var history = placement.history(student, "job");
        assertEquals(1, history.size());
        assertEquals(List.of("Java"), history.getFirst().found());
        assertTrue(placement.history(other, "job").isEmpty());
        UUID id = history.getFirst().id();
        assertThrows(ResponseStatusException.class, () -> placement.remove(other, id));
        placement.remove(student, id);
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM placement_skill", Integer.class));
        verifyNoInteractions(ai);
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
