package bot.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Сессия одного пользователя: состояние диалога и временные данные.
 * Задачи здесь не хранятся.
 */
public class UserSession {

    /**
     * ID чата пользователя.
     */
    private final long chatId;

    /**
     * Текущее состояние диалога.
     */
    private State state;
    /**
     * Выбранная дата.
     */
    private LocalDate selectedDate;
    /**
     * ID задачи, с которой выполняется действие.
     */
    private int pendingTaskId;
    /**
     * Текст черновика задачи.
     */
    private String pendingText;
    /**
     * Время начала из черновика.
     */
    private LocalTime pendingTime;
    /**
     * Дата дедлайна из черновика.
     */
    private LocalDate pendingDeadlineDate;
    /**
     * Время дедлайна из черновика.
     */
    private LocalTime pendingDeadlineTime;

    /**
     * Создает сессию в состоянии ожидания команды.
     *
     * @param chatId ID чата пользователя
     */
    public UserSession(long chatId) {
        this.chatId = chatId;
        this.state = State.IDLE;
    }

    /**
     * Возвращает чат, которому принадлежит сессия.
     *
     * @return ID чата
     */
    public long getChatId() {

        return chatId;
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
    }

    /**
     * Возвращает состояние диалога.
     *
     * @return текущее состояние диалога
     */
    public State getState() {

        return state;
    }

    /**
     * Меняет состояние диалога.
     *
     * @param state новое состояние
     */
    public void setState(State state) {

        this.state = state;
    }

    /**
     * Возвращает выбранную дату.
     *
     * @return выбранная дата, если есть
     */
    public Optional<LocalDate> getSelectedDate() {

        return Optional.ofNullable(selectedDate);
    }

    /**
     * Запоминает выбранную дату.
     *
     * @param selectedDate выбранная дата (может быть null)
     */
    public void setSelectedDate(LocalDate selectedDate) {

        this.selectedDate = selectedDate;
    }

    /**
     * Возвращает ID выбранной задачи.
     *
     * @return ID задачи
     */
    public int getPendingTaskId() {

        return pendingTaskId;
    }

    /**
     * Запоминает ID выбранной задачи.
     *
     * @param pendingTaskId ID задачи
     */
    public void setPendingTaskId(int pendingTaskId) {

        this.pendingTaskId = pendingTaskId;
    }

    /**
     * Возвращает текст черновика.
     *
     * @return текст черновика, если есть
     */
    public Optional<String> getPendingText() {

        return Optional.ofNullable(pendingText);
    }

    /**
     * Запоминает текст черновика.
     *
     * @param pendingText текст черновика
     */
    public void setPendingText(String pendingText) {

        this.pendingText = pendingText;
    }

    /**
     * Возвращает время начала черновика.
     *
     * @return время начала черновика, если есть
     */
    public Optional<LocalTime> getPendingTime() {

        return Optional.ofNullable(pendingTime);
    }

    /**
     * Запоминает время начала черновика.
     *
     * @param pendingTime время начала черновика
     */
    public void setPendingTime(LocalTime pendingTime) {

        this.pendingTime = pendingTime;
    }

    /**
     * Возвращает дату дедлайна черновика.
     *
     * @return дата дедлайна черновика, если есть
     */
    public Optional<LocalDate> getPendingDeadlineDate() {

        return Optional.ofNullable(pendingDeadlineDate);
    }

    /**
     * Запоминает дату дедлайна черновика.
     *
     * @param pendingDeadlineDate дата дедлайна черновика
     */
    public void setPendingDeadlineDate(LocalDate pendingDeadlineDate) {
        this.pendingDeadlineDate = pendingDeadlineDate;
    }

    /**
     * Возвращает время дедлайна черновика.
     *
     * @return время дедлайна черновика, если есть
     */
    public Optional<LocalTime> getPendingDeadlineTime() {

        return Optional.ofNullable(pendingDeadlineTime);
    }

    /**
     * Запоминает время дедлайна черновика.
     *
     * @param pendingDeadlineTime время дедлайна черновика
     */
    public void setPendingDeadlineTime(LocalTime pendingDeadlineTime) {
        this.pendingDeadlineTime = pendingDeadlineTime;
    }
}
