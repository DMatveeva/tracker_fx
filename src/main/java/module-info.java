module my.pomodoro.tracker_fx {
    requires javafx.controls;
    requires javafx.fxml;


    opens my.pomodoro.tracker_fx to javafx.fxml;
    exports my.pomodoro.tracker_fx;
}