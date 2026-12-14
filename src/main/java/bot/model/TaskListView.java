package bot.model;

import java.util.List;

/**
 * Показанный пользователю список задач и текущая страница.
 */
public class TaskListView {

    /**
     * Количество задач на странице.
     */
    private static final int PAGE_SIZE = 10;

    /**
     * Заголовок списка.
     */
    private final String title;
    /**
     * Все задачи списка в порядке показа.
     */
    private final List<Task> tasks;
    /**
     * Текущая страница, начиная с 1.
     */
    private int page = 1;

    /**
     * @param title заголовок списка
     * @param tasks задачи в порядке показа
     */
    public TaskListView(String title, List<Task> tasks) {
        this.title = title;
        this.tasks = List.copyOf(tasks);
    }

    /**
     * @return заголовок списка
     */
    public String getTitle() {
        return title;
    }

    /**
     * @return задачи в порядке показа
     */
    public List<Task> getTasks() {
        return tasks;
    }

    /**
     * @return номер страницы с 1
     */
    public int getPage() {
        return page;
    }

    /**
     * @return всего страниц
     */
    public int getTotalPages() {
        return Math.max(1, (tasks.size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    /**
     * @return индекс первой задачи страницы
     */
    public int getFromIndex() {
        return (page - 1) * PAGE_SIZE;
    }

    /**
     * @return индекс после последней задачи страницы
     */
    public int getToIndex() {
        return Math.min(getFromIndex() + PAGE_SIZE, tasks.size());
    }

    /**
     * Переходит на предыдущую страницу.
     */
    public void previousPage() {
        page = Math.max(1, page - 1);
    }

    /**
     * Переходит на следующую страницу.
     */
    public void nextPage() {
        page = Math.min(getTotalPages(), page + 1);
    }
}
