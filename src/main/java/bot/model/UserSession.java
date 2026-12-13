package bot.model;

import bot.storage.TaskStorage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Сессия одного пользователя: состояние диалога, собственное хранилище
 * задач и временные данные. Хранилище привязано к сессии, поэтому
 * пользователи не видят задачи друг друга.
 */
public class UserSession {

    private final TaskStorage storage;

    private State state;
    private LocalDate selectedDate;
    private int pendingTaskId;
    private String pendingText;
    private LocalTime pendingTime;
    private LocalDate pendingDeadlineDate;
    private LocalTime pendingDeadlineTime;
    /**
     * Показанный список задач или null.
     */
    private TaskListView listView;

    /**
     * @param storage хранилище задач этого пользователя
     */
    public UserSession(TaskStorage storage) {
        this.storage = storage;
        this.state = State.IDLE;
    }

    /**
     * @return хранилище задач этого пользователя
     */
    public TaskStorage getStorage() {
        return storage;
    }

    /**
     * Создаёт задачу из черновика и сбрасывает сессию.
     *
     * @throws IllegalStateException если не заполнены текст или дата
     */
    public void commitPendingTask() {
        if (pendingText == null || selectedDate == null) {
            throw new IllegalStateException(
                    "Нельзя создать задачу без текста и даты");
        }
        storage.addTask(
                pendingText,
                selectedDate,
                pendingTime,
                pendingDeadlineDate,
                pendingDeadlineTime);
        reset();
    }

    /**
     * Сбрасывает сессию в начальное состояние.
     */
    public void reset() {
        this.state = State.IDLE;
        this.selectedDate = null;
        this.pendingTaskId = 0;
        this.pendingText = null;
        this.pendingTime = null;
        this.pendingDeadlineDate = null;
        this.pendingDeadlineTime = null;
        this.listView = null;
    }

    /**
     * @return текущее состояние диалога
     */
    public State getState() {
        return state;
    }

    /**
     * @param state новое состояние
     */
    public void setState(State state) {
        this.state = state;
    }

    /**
     * @return выбранная дата, если есть
     */
    public Optional<LocalDate> getSelectedDate() {
        return Optional.ofNullable(selectedDate);
    }

    /**
     * @param selectedDate выбранная дата (может быть null)
     */
    public void setSelectedDate(LocalDate selectedDate) {
        this.selectedDate = selectedDate;
    }

    /**
     * @return ID задачи
     */
    public int getPendingTaskId() {
        return pendingTaskId;
    }

    /**
     * @param pendingTaskId ID задачи
     */
    public void setPendingTaskId(int pendingTaskId) {
        this.pendingTaskId = pendingTaskId;
    }

    /**
     * @return текст черновика, если есть
     */
    public Optional<String> getPendingText() {
        return Optional.ofNullable(pendingText);
    }

    /**
     * @param pendingText текст черновика
     */
    public void setPendingText(String pendingText) {
        this.pendingText = pendingText;
    }

    /**
     * @return время начала черновика, если есть
     */
    public Optional<LocalTime> getPendingTime() {
        return Optional.ofNullable(pendingTime);
    }

    /**
     * @param pendingTime время начала черновика
     */
    public void setPendingTime(LocalTime pendingTime) {
        this.pendingTime = pendingTime;
    }

    /**
     * @return дата дедлайна черновика, если есть
     */
    public Optional<LocalDate> getPendingDeadlineDate() {
        return Optional.ofNullable(pendingDeadlineDate);
    }

    /**
     * @param pendingDeadlineDate дата дедлайна черновика
     */
    public void setPendingDeadlineDate(LocalDate pendingDeadlineDate) {
        this.pendingDeadlineDate = pendingDeadlineDate;
    }

    /**
     * @return время дедлайна черновика, если есть
     */
    public Optional<LocalTime> getPendingDeadlineTime() {
        return Optional.ofNullable(pendingDeadlineTime);
    }

    /**
     * @param pendingDeadlineTime время дедлайна черновика
     */
    public void setPendingDeadlineTime(LocalTime pendingDeadlineTime) {
        this.pendingDeadlineTime = pendingDeadlineTime;
    }

    /**
     * @return показанный список задач, если есть
     */
    public Optional<TaskListView> getListView() {
        return Optional.ofNullable(listView);
    }

    /**
     * @param listView показанный список задач
     */
    public void setListView(TaskListView listView) {
        this.listView = listView;
    }
}
