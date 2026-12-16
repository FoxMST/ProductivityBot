package bot.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Задача пользователя.
 */
public class Task {

    /**
     * Идентификатор задачи.
     */
    private final int id;
    /**
     * Текст.
     */
    private String text;
    /**
     * Дата задачи.
     */
    private LocalDate date;
    /**
     * Время начала.
     */
    private LocalTime startTime;
    /**
     * Дата дедлайна.
     */
    private LocalDate deadlineDate;
    /**
     * Время дедлайна.
     */
    private LocalTime deadlineTime;
    /**
     * Признак выполнения.
     */
    private boolean done;

    /**
     * Создает объект класса.
     *
     * @param id   идентификатор
     * @param text текст задачи
     * @param date дата задачи
     */
    public Task(int id, String text, LocalDate date) {
        this.id = id;
        this.text = text;
        this.date = date;
        this.done = false;
    }

    /**
     * Возвращает идентификатор.
     *
     * @return идентификатор задачи
     */
    public int getId() {

        return id;
    }

    /**
     * Возвращает текст.
     *
     * @return текст задачи
     */
    public String getText() {

        return text;
    }

    /**
     * Меняет текст задачи.
     *
     * @param text новый текст задачи
     */
    public void setText(String text) {

        this.text = text;
    }

    /**
     * Возвращает дату задачи.
     *
     * @return дата задачи
     */
    public LocalDate getDate() {

        return date;
    }

    /**
     * Меняет дату задачи.
     *
     * @param date новая дата задачи
     */
    public void setDate(LocalDate date) {

        this.date = date;
    }

    /**
     * Возвращает время начала.
     *
     * @return рекомендуемое время начала
     */
    public LocalTime getStartTime() {

        return startTime;
    }

    /**
     * Меняет время начала.
     *
     * @param startTime рекомендуемое время начала
     */
    public void setStartTime(LocalTime startTime) {

        this.startTime = startTime;
    }

    /**
     * Возвращает дату дедлайна.
     *
     * @return дата дедлайна
     */
    public LocalDate getDeadlineDate() {

        return deadlineDate;
    }

    /**
     * Меняет дату дедлайна.
     *
     * @param deadlineDate дата дедлайна
     */
    public void setDeadlineDate(LocalDate deadlineDate) {

        this.deadlineDate = deadlineDate;
    }

    /**
     * Возвращает время дедлайна.
     *
     * @return время дедлайна
     */
    public LocalTime getDeadlineTime() {

        return deadlineTime;
    }

    /**
     * Меняет время дедлайна.
     *
     * @param deadlineTime время дедлайна
     */
    public void setDeadlineTime(LocalTime deadlineTime) {

        this.deadlineTime = deadlineTime;
    }

    /**
     * Проверяет, выполнена ли задача.
     *
     * @return true, если задача выполнена
     */
    public boolean isDone() {

        return done;
    }

    /**
     * Меняет статус выполнения.
     *
     * @param done новый статус выполнения
     */
    public void setDone(boolean done) {

        this.done = done;
    }
}