package in.preptoplaced.planner;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DailySessionsTest {
    @Test
    void datesAndMinutesAlignAcrossDailyLimitsAndExams() {
        var today = LocalDate.of(2028,2,27);
        var random = new Random(1234);
        for (int i=0; i<150; i++) {
            int daily = random.nextInt(15,70);
            int logged = random.nextInt(100);
            List<LocalDate> exams = today.datesUntil(today.plusDays(30)).filter(d -> random.nextBoolean()).toList();
            var calendar = new StudyCalendar(today,logged,exams);
            int earlier = 0;
            for (int task=0; task<15; task++) {
                int work = random.nextInt(1,61);
                var sessions = calendar.sessions(earlier, work, daily);
                int cursor = earlier;
                LocalDate last = today.minusDays(1);
                for (var part : sessions) {
                    assertTrue(part.minutes() > 0 && part.minutes() <= daily);
                    assertFalse(exams.contains(part.date()));
                    assertTrue(part.date().isAfter(last));
                    assertEquals(calendar.dateForMinute(cursor + 1, daily), part.date());
                    cursor += part.minutes();
                    assertEquals(calendar.dateForMinute(cursor, daily), part.date());
                    last = part.date();
                }
                earlier += work;
                assertEquals(earlier, cursor);
            }
        }
    }
}
