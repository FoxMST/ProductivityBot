package bot.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Задача пользователя.
 */
public class Task {

    private final int id;
    private String text;
    private LocalDate date;
    private LocalTime startTime;
    private LocalDate deadlineDate;
    private LocalTime deadlineTime;
    private boolean done;

    /**
     * @param id   идентификатор
     * @param text текст задачи
     * @param date дата задачи
     */
    public Task(int id, String text, LocalDate date) {
        this.id = id;
        this.text = text;
        this.date = date;
    }

    /**
     * @return идентификатор задачи
     */
    public int getId() {
        return id;
    }

    /**
     * @return текст задачи
     */
    public String getText() {
        return text;
    }

    /**
     * @param text новый текст задачи
     */
    public void setText(String text) {
        this.text = text;
    }

    /**
     * @return дата задачи
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * @param date новая дата задачи
     */
    public void setDate(LocalDate date) {
        this.date = date;
    }

    /**
     * @return рекомендуемое время начала
     */
    public LocalTime getStartTime() {
        return startTime;
    }

    /**
     * @param startTime рекомендуемое время начала
     */
    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    /**
     * @return дата дедлайна
     */
    public LocalDate getDeadlineDate() {
        return deadlineDate;
    }

    /**
     * @param deadlineDate дата дедлайна
     */
    public void setDeadlineDate(LocalDate deadlineDate) {
        this.deadlineDate = deadlineDate;
    }

    /**
     * @return время дедлайна
     */
    public LocalTime getDeadlineTime() {
        return deadlineTime;
    }

    /**
     * @param deadlineTime время дедлайна
     */
    public void setDeadlineTime(LocalTime deadlineTime) {
        this.deadlineTime = deadlineTime;
    }

    /**
     * @return true, если задача выполнена
     */
    public boolean isDone() {
        return done;
    }

    /**
     * @param done новый статус выполнения
     */
    public void setDone(boolean done) {
        this.done = done;
    }
}