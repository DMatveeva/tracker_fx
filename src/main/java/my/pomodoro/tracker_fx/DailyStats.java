package my.pomodoro.tracker_fx;

import java.time.LocalDate;

public class DailyStats {
    LocalDate date;
    long totalSeconds;
    int completedCount;
    int totalCount;

    DailyStats(LocalDate date) {
        this.date = date;
    }
}
