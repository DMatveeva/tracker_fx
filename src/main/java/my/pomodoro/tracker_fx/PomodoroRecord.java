package my.pomodoro.tracker_fx;

import java.time.LocalDateTime;

public class PomodoroRecord {

    LocalDateTime start;
    LocalDateTime end;
    String status;
    String goal; // новая цель

    PomodoroRecord(LocalDateTime start, LocalDateTime end, String status, String goal) {
        this.start = start;
        this.end = end;
        this.status = status;
        this.goal = goal;
    }
}
