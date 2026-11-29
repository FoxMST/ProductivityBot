import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Сессия одного пользователя: состояние диалога и временные данные.
 * Хранит также состояние пагинации и последний показанный список задач,
 * чтобы кнопки «Пометить выполненные» работали по сквозной нумерации.
 */
public class UserSession {

    /**
     * Текущее состояние диалога.
     */
    private State state;

    /**
     * Выбранная дата (для удаления и редактирования).
     */
    private LocalDate selectedDate;

    /**
     * ID задачи, с которой выполняется действие (0 = нет).
     */
    private int pendingTaskId;

    /**
     * Черновик новой задачи: текст.
     */
    private String pendingText;

    /**
     * Черновик новой задачи: время начала.
     */
    private LocalTime pendingTime;

    /**
     * Черновик новой задачи: дата дедлайна.
     */
    private LocalDate pendingDeadlineDate;

    /**
     * Черновик новой задачи: время дедлайна.
     */
    private LocalTime pendingDeadlineTime;

    /**
     * Последний показанный пользователю полный список задач.
     */
    private List<Task> displayedTasks;

    /**
     * Текущая страница списка (начиная с 1).
     */
    private int currentPage;

    /**
     * Всего страниц в последнем показанном списке.
     */
    private int totalPages;

    /**
     * Признак: показывается список задач с дедлайном.
     */
    private boolean deadlineList;

    /**
     * Дата, за которую показан обычный список задач.
     */
    private LocalDate listDate;

    /**
     * Начало интервала для списка с дедлайном.
     */
    private LocalDate deadlineFrom;

    /**
     * Конец интервала для списка с дедлайном.
     */
    private LocalDate deadlineTo;

    /**
     * Создает сессию в состоянии IDLE с пустым списком задач.
     */
    public UserSession() {
        state = State.IDLE;
        pendingTaskId = 0;
        displayedTasks = new ArrayList<>();
        currentPage = 1;
        totalPages = 0;
        deadlineList = false;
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
     * @return выбранная дата
     */
    public LocalDate getSelectedDate() {
        return selectedDate;
    }

    /**
     * @param selectedDate выбранная дата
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
     * @return текст черновика
     */
    public String getPendingText() {
        return pendingText;
    }

    /**
     * @param pendingText текст черновика
     */
    public void setPendingText(String pendingText) {
        this.pendingText = pendingText;
    }

    /**
     * @return время начала черновика
     */
    public LocalTime getPendingTime() {
        return pendingTime;
    }

    /**
     * @param pendingTime время начала черновика
     */
    public void setPendingTime(LocalTime pendingTime) {
        this.pendingTime = pendingTime;
    }

    /**
     * @return дата дедлайна черновика
     */
    public LocalDate getPendingDeadlineDate() {
        return pendingDeadlineDate;
    }

    /**
     * @param pendingDeadlineDate дата дедлайна черновика
     */
    public void setPendingDeadlineDate(LocalDate pendingDeadlineDate) {
        this.pendingDeadlineDate = pendingDeadlineDate;
    }

    /**
     * @return время дедлайна черновика
     */
    public LocalTime getPendingDeadlineTime() {
        return pendingDeadlineTime;
    }

    /**
     * @param pendingDeadlineTime время дедлайна черновика
     */
    public void setPendingDeadlineTime(LocalTime pendingDeadlineTime) {
        this.pendingDeadlineTime = pendingDeadlineTime;
    }

    /**
     * Возвращает последний показанный пользователю полный список задач.
     *
     * @return задачи в порядке показа (не null)
     */
    public List<Task> getDisplayedTasks() {
        return displayedTasks;
    }

    /**
     * Запоминает показанный список задач.
     *
     * @param displayedTasks задачи в порядке показа
     */
    public void setDisplayedTasks(List<Task> displayedTasks) {
        this.displayedTasks = new ArrayList<>(displayedTasks);
    }

    /**
     * @return номер текущей страницы (с 1)
     */
    public int getCurrentPage() {
        return currentPage;
    }

    /**
     * @param currentPage номер текущей страницы
     */
    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    /**
     * @return общее количество страниц
     */
    public int getTotalPages() {
        return totalPages;
    }

    /**
     * @param totalPages общее количество страниц
     */
    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    /**
     * @return {@code true}, если показан список задач с дедлайном
     */
    public boolean isDeadlineList() {
        return deadlineList;
    }

    /**
     * @param deadlineList признак списка с дедлайном
     */
    public void setDeadlineList(boolean deadlineList) {
        this.deadlineList = deadlineList;
    }

    /**
     * @return дата обычного списка задач
     */
    public LocalDate getListDate() {
        return listDate;
    }

    /**
     * @param listDate дата обычного списка задач
     */
    public void setListDate(LocalDate listDate) {
        this.listDate = listDate;
    }

    /**
     * @return начало интервала списка с дедлайном
     */
    public LocalDate getDeadlineFrom() {
        return deadlineFrom;
    }

    /**
     * @param deadlineFrom начало интервала
     */
    public void setDeadlineFrom(LocalDate deadlineFrom) {
        this.deadlineFrom = deadlineFrom;
    }

    /**
     * @return конец интервала списка с дедлайном
     */
    public LocalDate getDeadlineTo() {
        return deadlineTo;
    }

    /**
     * @param deadlineTo конец интервала
     */
    public void setDeadlineTo(LocalDate deadlineTo) {
        this.deadlineTo = deadlineTo;
    }
}