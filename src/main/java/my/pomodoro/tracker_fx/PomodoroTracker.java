package my.pomodoro.tracker_fx;


import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PomodoroTracker extends Application {


    private static final int POMODORODURATIONSECONDS = 10 * 60; // 10 минут
    private static final String CSV_FILE = "pomodoros.csv";

    private Label timerLabel = new Label("10:00");
    private Button startButton = new Button("Старт");
    private Button stopButton = new Button("Стоп");
    private TableView<PomodoroRecord> tableView = new TableView<>();
    private TextField goalField = new TextField();

    private int secondsRemaining = POMODORODURATIONSECONDS;
    private Thread timerThread;
    private boolean running = false;
    private LocalDateTime pomodoroStartTime;
    private String currentGoal = "";

    private Label totalTimeLabel = new Label("Общее время: 00:00:00");

    private Stage primaryStage;


    private ObservableList<PomodoroRecord> todaysRecords = FXCollections.observableArrayList();

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
// Создаём основной BorderPane для первой вкладки (текущий трекер)
        BorderPane root = new BorderPane();

// Верхняя панель с кнопками, таймером и полем цели
        timerLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        goalField.setPromptText("Цель помидора");
        goalField.setStyle("-fx-font-size: 16px;");

        goalField.setPrefWidth(600);

// Изменил порядок, чтобы поле Цель шло перед таймером для удобства
        HBox controls = new HBox(10, startButton, stopButton, goalField, timerLabel);
        controls.setPadding(new Insets(10, 10, 10, 10));
// root.setTop(controls);

        VBox trackerLayout = new VBox(10); // spacing 10
        trackerLayout.setPadding(new Insets(10, 10, 10, 10));
        VBox.setMargin(tableView, new Insets(0, 0, 10, 0));
        trackerLayout.getChildren().addAll(controls, tableView, totalTimeLabel);


// Настройка столбцов таблицы
        TableColumn<PomodoroRecord, String> startCol = new TableColumn<>("Начало");
        startCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().start.format(DateTimeFormatter.ofPattern("HH:mm"))));
        startCol.setPrefWidth(80);

        TableColumn<PomodoroRecord, String> endCol = new TableColumn<>("Конец");
        endCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().end.format(DateTimeFormatter.ofPattern("HH:mm"))));
        endCol.setPrefWidth(80);

        TableColumn<PomodoroRecord, String> statusCol = new TableColumn<>("Статус");
        statusCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().status.equals("completed") ? "Ok" : data.getValue().status));
        statusCol.setPrefWidth(60);
        statusCol.setCellFactory(column -> new TableCell<PomodoroRecord, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if ("Ok".equals(item)) {
                        setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: black;");
                    }
                }
            }
        });


        TableColumn<PomodoroRecord, String> goalCol = new TableColumn<>("Цель");
        goalCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().goal));
        goalCol.setPrefWidth(300);
        goalCol.setStyle("-fx-font-size: 15px;");

        tableView.getColumns().addAll(startCol, endCol, statusCol, goalCol);
        tableView.setItems(todaysRecords);
        tableView.setStyle("-fx-font-size: 15px;");
        tableView.setPrefHeight(700); // задаёт высоту таблицы в 500 пикселов
//root.setCenter(tableView);

        totalTimeLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
// root.setBottom(totalTimeLabel);
        BorderPane.setMargin(totalTimeLabel, new Insets(10, 10, 10, 10));
        BorderPane.setMargin(tableView, new Insets(0, 10, 10, 10));

// Загрузка данных из CSV
        loadPomodoros();

// Обработка нажатий кнопок
        startButton.setOnAction(e -> startPomodoro());
        stopButton.setOnAction(e -> stopPomodoro());
        stopButton.setDisable(true);

// Создаём TabPane и две вкладки
        TabPane tabPane = new TabPane();

        Tab trackerTab = new Tab("Трекер", trackerLayout);
        trackerTab.setClosable(false);

// Таблица для статистики по дням
        TableView<DailyStats> statsTable = new TableView<>();

        TableColumn<DailyStats, String> dateCol = new TableColumn<>("Дата");
        dateCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().date.toString()));
        dateCol.setPrefWidth(120);

        TableColumn<DailyStats, String> totalTimeCol = new TableColumn<>("Общее время");
        totalTimeCol.setCellValueFactory(data -> {
            long seconds = data.getValue().totalSeconds;
            long h = seconds / 3600;
            long m = (seconds % 3600) / 60;
            return new SimpleStringProperty(String.format("%02d:%02d", h, m));
        });
        totalTimeCol.setPrefWidth(120);

        TableColumn<DailyStats, String> completedCol = new TableColumn<>("Успешно / Всего");
        completedCol.setCellValueFactory(data -> {
            int c = data.getValue().completedCount;
            int t = data.getValue().totalCount;
            return new SimpleStringProperty(c + " / " + t);
        });
        completedCol.setPrefWidth(140);


        statsTable.getColumns().addAll(dateCol, totalTimeCol, completedCol);
        statsTable.setItems(loadStatistics());

        Tab statsTab = new Tab("Статистика", statsTable);
        statsTab.setClosable(false);

//Таблица задач

// В методе start(Stage primaryStage) добавьте следующий код для создания вкладки "Задачи":
        ObservableList<Task> tasks = FXCollections.observableArrayList();

// Верхняя панель с текстовым полем и кнопкой "Сохранить"
        TextField inputTaskField = new TextField();
        inputTaskField.setPromptText("Введите задачу");
        inputTaskField.setStyle("-fx-font-size: 16px;");
        inputTaskField.setPrefWidth(700);
        inputTaskField.setOnAction(event -> {
            String taskText = inputTaskField.getText().trim();
            if (!taskText.isEmpty()) {
                Task newTask = new Task(taskText);
                tasks.add(0, newTask); // Добавляем в начало списка
                inputTaskField.clear();
                saveTasksToCSV(tasks);
            }
        });


        HBox inputBox = new HBox(10, inputTaskField);
        inputBox.setPadding(new Insets(10, 10, 10, 10));

// Создаем таблицу задач
        TableView<Task> taskTable = new TableView<>(tasks);
        taskTable.setPrefHeight(700); // задаёт высоту таблицы в 500 пикселов
        VBox.setMargin(taskTable, new Insets(0, 0, 10, 0));

// Колонка с текстом задачи
        TableColumn<Task, String> taskColumn = new TableColumn<>("Задачи");
        taskColumn.setCellValueFactory(data -> data.getValue().taskTextProperty());
        taskColumn.setPrefWidth(700);

// taskColumn.setStyle("-fx-font-size: 14px;");
        taskTable.setStyle("-fx-font-size: 15px;");


// Колонка с кнопкой Delete
        TableColumn<Task, Void> deleteColumn = new TableColumn<>("");
        deleteColumn.setPrefWidth(100);

        deleteColumn.setCellFactory(col -> new TableCell<>() {
            private final Button deleteButton = new Button("Удалить");

            {
                deleteButton.setStyle("-fx-font-size: 10px;");
                deleteButton.setOnAction(e -> {
                    Task task = getTableView().getItems().get(getIndex());
                    tasks.remove(task);
                    saveTasksToCSV(tasks);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                Task task = getTableView().getItems().get(getIndex());
                if (task != null && !task.getTaskText().trim().isEmpty()) {
                    setGraphic(deleteButton);
                } else {
                    setGraphic(null); // Кнопка не показывается для пустых задач
                }
            }
        });

        taskTable.getColumns().addAll(taskColumn, deleteColumn);

        VBox taskLayout = new VBox(10, inputBox, taskTable);
        taskLayout.setPadding(new Insets(10, 10, 10, 10)); // одинаковые отступы
        VBox.setMargin(taskTable, new Insets(0, 0, 10, 0));

// Загрузка задач из CSV при старте вкладки
        loadTasksFromCSV(tasks);

        Tab tasksTab = new Tab("Задачи", taskLayout);
        tasksTab.setClosable(false);

        double rowHeight = 30; // высота строки, подберите под ваш шрифт

// Для таблицы помидоров
        tableView.setFixedCellSize(rowHeight);
        tableView.setStyle("-fx-font-size: 15px;");

// Для таблицы задач
        taskTable.setFixedCellSize(rowHeight);
        taskTable.setStyle("-fx-font-size: 15px;");

// добавляем вкладки
        tabPane.getTabs().addAll(trackerTab, tasksTab, statsTab);

// Создаём сцену с TabPane как корневой узел
        Scene scene = new Scene(tabPane, 1000, 800);

        primaryStage.setTitle("Pomodoro Tracker");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void loadTasksFromCSV(ObservableList<Task> tasks) {
        tasks.clear();
        Path path = Paths.get("tasks.csv");
        if (!Files.exists(path)) return;

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null) {
                tasks.add(new Task(line));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveTasksToCSV(ObservableList<Task> tasks) {
        try (PrintWriter writer = new PrintWriter(new FileWriter("tasks.csv"))) {
            for (Task task : tasks) {
                String escaped = task.getTaskText().replace("\"", "\"\"");
                if (escaped.contains(";") || escaped.contains("\"") || escaped.contains("\n")) {
                    escaped = "\"" + escaped + "\"";
                }
                writer.println(escaped);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    private ObservableList<DailyStats> loadStatistics() {
        ObservableList<DailyStats> statsList = FXCollections.observableArrayList();
        Path path = Paths.get(CSV_FILE);
        if (!Files.exists(path)) return statsList;

// Ключ — дата, значение — статистика по дню
        Map<LocalDate, DailyStats> statsMap = new HashMap<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(CSV_FILE))) {
            reader.lines().forEach(line -> {
                String[] parts = line.split(";");

                if (parts.length < 5) return;

                try {
                    LocalDate date = LocalDate.parse(parts[0]);
                    LocalDateTime start = LocalDateTime.parse(parts[1]);
                    LocalDateTime end = LocalDateTime.parse(parts[2]);
                    String status = parts[3];
// String goal = parts[4]; // можно не использовать для статистики

                    DailyStats ds = statsMap.computeIfAbsent(date, DailyStats::new);

                    ds.totalCount++;
                    if ("completed".equalsIgnoreCase(status)) {
                        ds.completedCount++;
                    }
                    ds.totalSeconds += java.time.Duration.between(start, end).getSeconds();
                } catch (Exception e) {
// пропускаем некорректные записи
                }
            });
        } catch (IOException e) {
            e.printStackTrace();
        }

        statsList.addAll(statsMap.values());
// Отсортировать по убыванию даты, если нужно
        FXCollections.sort(statsList, (a, b) -> b.date.compareTo(a.date));

        return statsList;
    }

    private void updateTotalTime() {
        long totalSeconds = 0;
        for (PomodoroRecord record : todaysRecords) {
            totalSeconds += java.time.Duration.between(record.start, record.end).getSeconds();
        }
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        totalTimeLabel.setText(String.format("Общее время: %02d:%02d", hours, minutes));
    }

    private void startPomodoro() {
        if (running) return;


        currentGoal = goalField.getText().trim();
        if (currentGoal.isEmpty()) {
            currentGoal = "Без цели";
        }

        secondsRemaining = POMODORODURATIONSECONDS;
        pomodoroStartTime = LocalDateTime.now();
        updateTimerLabel();

        running = true;
        startButton.setDisable(true);
        stopButton.setDisable(false);

        timerThread = new Thread(() -> {
            try {
                while (secondsRemaining > 0 && running) {
                    Thread.sleep(1000);
                    secondsRemaining--;
                    Platform.runLater(this::updateTimerLabel);
                }
                if (running) {
// Таймер завершился сам
                    running = false;
                    Platform.runLater(() -> {
                        String currentGoalAtFinish = goalField.getText().trim();
                        if (currentGoalAtFinish.isEmpty()) {
                            currentGoalAtFinish = "Без цели";
                        }
                        savePomodoro(pomodoroStartTime, LocalDateTime.now(), "completed", currentGoalAtFinish);

                        startButton.setDisable(false);
                        stopButton.setDisable(true);
                        goalField.setDisable(false);
                        loadPomodoros();
                        secondsRemaining = POMODORODURATIONSECONDS;
                        updateTimerLabel();

                        Alert alert = new Alert(Alert.AlertType.INFORMATION);
                        alert.initOwner(primaryStage); // <-- Вот эта строка!
                        alert.setTitle("Помидор завершен");
                        alert.setHeaderText(null);
                        alert.setContentText("Помидор завершен");
                        alert.showAndWait();
                    });
                }
            } catch (InterruptedException ignored) {
            }
        });
        timerThread.setDaemon(true);
        timerThread.start();
    }

    private void stopPomodoro() {
        if (!running) return;

        running = false;
        startButton.setDisable(false);
        stopButton.setDisable(true);
        goalField.setDisable(false);

        if (timerThread != null) timerThread.interrupt();

        LocalDateTime endTime = LocalDateTime.now();

        String currentGoalAtStop = goalField.getText().trim();
        if (currentGoalAtStop.isEmpty()) {
            currentGoalAtStop = "Без цели";
        }
        savePomodoro(pomodoroStartTime, endTime, "-", currentGoalAtStop);

        loadPomodoros();

        secondsRemaining = POMODORODURATIONSECONDS;
        updateTimerLabel();
    }

    private void updateTimerLabel() {
        int minutes = secondsRemaining / 60;
        int seconds = secondsRemaining % 60;
        timerLabel.setText(String.format("%02d:%02d", minutes, seconds));
    }

    private void savePomodoro(LocalDateTime start, LocalDateTime end, String status, String goal) {
        String dateStr = start.toLocalDate().toString();
        String startStr = start.toString();
        String endStr = end.toString();

        String escapedGoal = goal.replace("\"", "\"\"");
        if (escapedGoal.contains(";") || escapedGoal.contains("\"") || escapedGoal.contains("\n")) {
            escapedGoal = "\"" + escapedGoal + "\"";
        }

        String record = String.join(";", dateStr, startStr, endStr, status, escapedGoal);

        try (PrintWriter out = new PrintWriter(new FileWriter(CSV_FILE, true))) {
            out.println(record);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadPomodoros() {
        todaysRecords.clear();
        LocalDate today = LocalDate.now();

        if (!Files.exists(Paths.get(CSV_FILE))) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(CSV_FILE))) {
            List<String> lines = reader.lines().toList();

            for (String line : lines) {
                String[] parts = line.split(";");
                if (parts.length != 5) continue;

                LocalDate date = LocalDate.parse(parts[0]);
                if (!date.equals(today)) continue;

                LocalDateTime start = LocalDateTime.parse(parts[1]);
                LocalDateTime end = LocalDateTime.parse(parts[2]);
                String status = parts[3];
                String goal = parts[4];

                todaysRecords.add(new PomodoroRecord(start, end, status, goal));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        updateTotalTime(); // обновляем отображение суммарного времени

    }


    public static void main(String[] args) {
        launch(args);
    }
}
