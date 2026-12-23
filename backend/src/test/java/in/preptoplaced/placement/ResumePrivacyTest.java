package in.preptoplaced.placement;

import in.preptoplaced.ai.GuidanceAi;
import in.preptoplaced.planner.PlanService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.Principal;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResumePrivacyTest {
    private static final String ROLE = "Java Backend Developer";
    private static final Map<String,Object> PLAN = Map.of(
        "profile",Map.of("fullName","Riya Shah","skills",Map.of("Java",3),"interests",List.of(),"dailyMinutes",60),
        "skills",List.of("Java","SQL"), "selectedCareer",Map.of("name",ROLE,"required",Map.of("Java",3)));

    @Test
    void maskBeforeTruncationAndRejectPrivateOrUnreviewedInput() {
        String p = "Riya Shah\nriya@college.example +91 98765 43210 github.com/riya\n";
        var view = ResumePrivacy.preview(p + "x".repeat(6100), ROLE, PLAN);
        assertEquals(6000,view.excerpt().length());
        assertTrue(view.truncated());
        assertTrue(view.excerpt().startsWith("[name]\n[email] [number] [link]\n"));
        for (String text : List.of(" ",p,"riya@college.example","+91 98765 43210","https://site.org","z".repeat(6001))) {
            assertThrows(ResponseStatusException.class, () -> ResumePrivacy.approved(new ResumePrivacy.Approval(ROLE,text), ROLE, PLAN));
        }
        assertThrows(ResponseStatusException.class, () -> ResumePrivacy.approved(new ResumePrivacy.Approval("Other","sample"), ROLE, PLAN));
        var oversized = new MockMultipartFile("file","cv.pdf","application/pdf",new byte[2*1024*1024+1]);
        assertThrows(ResponseStatusException.class, () -> ResumeReader.extract(oversized));
    }

    @Test
    void onlyApprovedExcerptReachesProviderAndFullFileStillDrivesLocalChecks() throws IOException {
        var owner = UUID.randomUUID();
        Principal student = owner::toString;
        var ai = mock(GuidanceAi.class);
        var plans = mock(PlanService.class);
        when(plans.context(owner)).thenReturn(PLAN);
        var history = mock(PlacementHistory.class);
        var service = new PlacementController(null,plans,ai,history);
        var file = pdf("I worked on the development of a Java timetable for Riya Shah at ABC University.");
        var preview = service.preview(student,file);
        assertFalse(preview.excerpt().contains("Riya"));
        assertThrows(ResponseStatusException.class, () -> service.resume(student,file,true,null));
        verifyNoInteractions(ai,history);
        String reviewed = "Contributed to a timetable.";
        var approval = new ResumePrivacy.Approval(ROLE,reviewed);
        service.resume(student,file,false,approval);
        verifyNoInteractions(ai);
        when(ai.generate(anyString(),anyString())).thenReturn(Optional.of("Check the subject."));
        var result = service.resume(student,file,true,approval);
        var local = (Comparison.ResumeReport)result.comparison();
        assertTrue(local.found().contains("Java"));
        assertEquals("Contributed to developing a Java timetable for Riya Shah at ABC University.",local.revisions().getFirst().after());
        assertTrue(local.revisions().getFirst().explanation().contains("Java"));
        var json = JsonMapper.builder().build();
        verify(ai).generate(anyString(),argThat(evidence -> json.readTree(evidence).equals(
                json.valueToTree(Map.of("role",ROLE,"excerpt",reviewed)))));
        verify(history).recordComparison(owner,ROLE,"resume",local.found(),local.gaps(),true);
        verify(history).recordComparison(owner,ROLE,"resume",local.found(),local.gaps(),false);
        verifyNoMoreInteractions(ai,history);
    }

    private MockMultipartFile pdf(String text) throws IOException {
        try (var doc = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            var page = new PDPage();
            doc.addPage(page);
            try (var stream = new PDPageContentStream(doc,page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),10);
                stream.newLineAtOffset(20,700);
                stream.showText(text);
                stream.endText();
            }
            doc.save(bytes);
            return new MockMultipartFile("file","cv.pdf","application/pdf",bytes.toByteArray());
        }
    }

    @Test
    void candidatesAreOriginalDistinctActionLinesWithoutDetectedIdentifiers() {
        String example = "Implemented SQL joins for a timetable.";
        String resume = """
                Education
                Built a tool for Riya Shah
                Created a website at https://example.org
                Maintained a directory +91 98765 43210
                Wrote a report for riya@example.org
                • Implemented SQL joins for a timetable.
                Implemented SQL joins for a timetable.
                """;
        assertEquals(List.of(example), ResumePrivacy.practiceLines(resume, PLAN));
    }
}
