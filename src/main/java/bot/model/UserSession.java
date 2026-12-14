package bot.model;

import bot.storage.TaskStorage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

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

    /** Персональная настройка напоминаний. */
    private ReminderOption reminderOption = ReminderOption.OFF;
    /** ID задач, по которым напоминание уже отправлено. */
    private final Set<Integer> notifiedTaskIds = new HashSet<>();

    /**
     * @param storage хранилище задач этого пользователя
     */
    public UserSession(TaskStorage storage) {
        this.storage = storage;
        this.state = State.IDLE;
    }

    public TaskStorage getStorage() {
        return storage;
    }

    /**
     * Создаёт задачу из черновика и сбрасывает сессию.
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
     * Сбрасывает состояние диалога. Настройка напоминаний
     * и множество уже отправленных напоминаний не сбрасываются.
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

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public Optional<LocalDate> getSelectedDate() {
        return Optional.ofNullable(selectedDate);
    }

    public void setSelectedDate(LocalDate selectedDate) {
        this.selectedDate = selectedDate;
    }

    public int getPendingTaskId() {
        return pendingTaskId;
    }

    public void setPendingTaskId(int pendingTaskId) {
        this.pendingTaskId = pendingTaskId;
    }

    public Optional<String> getPendingText() {
        return Optional.ofNullable(pendingText);
    }

    public void setPendingText(String pendingText) {
        this.pendingText = pendingText;
    }

    public Optional<LocalTime> getPendingTime() {
        return Optional.ofNullable(pendingTime);
    }

    public void setPendingTime(LocalTime pendingTime) {
        this.pendingTime = pendingTime;
    }

    public Optional<LocalDate> getPendingDeadlineDate() {
        return Optional.ofNullable(pendingDeadlineDate);
    }

    public void setPendingDeadlineDate(LocalDate pendingDeadlineDate) {
        this.pendingDeadlineDate = pendingDeadlineDate;
    }

    public Optional<LocalTime> getPendingDeadlineTime() {
        return Optional.ofNullable(pendingDeadlineTime);
    }

    public void setPendingDeadlineTime(LocalTime pendingDeadlineTime) {
        this.pendingDeadlineTime = pendingDeadlineTime;
    }

    public Optional<TaskListView> getListView() {
        return Optional.ofNullable(listView);
    }

    public void setListView(TaskListView listView) {
        this.listView = listView;
    }

    /**
     * @return текущая настройка напоминаний
     */
    public ReminderOption getReminderOption() {
        return reminderOption;
    }

    /**
     * @param option новая настройка напоминаний
     */
    public void setReminderOption(ReminderOption option) {
        this.reminderOption = option;
    }

    /**
     * @param taskId ID задачи
     * @return true, если по задаче уже отправлено напоминание
     */
    public boolean isNotified(int taskId) {
        return notifiedTaskIds.contains(taskId);
    }

    /**
     * @param taskId ID задачи, по которой отправлено напоминание
     */
    public void markNotified(int taskId) {
        notifiedTaskIds.add(taskId);
    }

    /**
     * @param taskId ID задачи, по которой нужно сбросить флаг напоминания
     *               (например, дедлайн был изменён)
     */
    public void unmarkNotified(int taskId) {
        notifiedTaskIds.remove(taskId);
    }

    /**
     * Сбрасывает все отметки об отправленных напоминаниях.
     * Вызывается при смене настройки напоминаний.
     */
    public void clearNotified() {
        notifiedTaskIds.clear();
    }
}