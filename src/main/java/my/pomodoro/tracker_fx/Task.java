package my.pomodoro.tracker_fx;

import javafx.beans.property.SimpleStringProperty;


public class Task {

    private final SimpleStringProperty taskText;

    public Task(String taskText) {
        this.taskText = new SimpleStringProperty(taskText);
    }

    public String getTaskText() {
        return taskText.get();
    }

    public void setTaskText(String value) {
        taskText.set(value);
    }

    public SimpleStringProperty taskTextProperty() {
        return taskText;
    }
}
