package bot.storage;

import bot.model.Task;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

/**
 * Хранилище задач в оперативной памяти.
 * Экземпляр принадлежит одному пользователю.
 */
public class TaskStorage {

    private final Map<Integer, Task> tasksById;
    private final Map<LocalDate, List<Task>> tasksByDate;
    private int nextId;

    public TaskStorage() {
        this.tasksById = new HashMap<>();
        this.tasksByDate = new HashMap<>();
        this.nextId = 1;
    }

    /**
     * @param text текст задачи
     * @param date дата задачи
     * @return идентификатор добавленной задачи
     */
    public int addTask(String text, LocalDate date) {
        return addTask(text, date, null, null, null);
    }

    /**
     * @param text         текст задачи
     * @param date         дата задачи
     * @param startTime    время начала (может быть null)
     * @param deadlineDate дата дедлайна (может быть null)
     * @param deadlineTime время дедлайна (может быть null)
     * @return идентификатор добавленной задачи
     */
    public int addTask(String text, LocalDate date, LocalTime startTime,
                       LocalDate deadlineDate, LocalTime deadlineTime) {
        int id = nextId++;
        Task task = new Task(id, text, date);
        task.setStartTime(startTime);
        task.setDeadlineDate(deadlineDate);
        task.setDeadlineTime(deadlineTime);

        tasksById.put(id, task);
        tasksByDate.computeIfAbsent(date, key -> new ArrayList<>()).add(task);
        return id;
    }

    /**
     * @param date дата
     * @return копия списка задач; пустой список, если задач нет
     */
    public List<Task> getTasksByDate(LocalDate date) {
        List<Task> tasks = tasksByDate.get(date);
        if (tasks == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(tasks);
    }

    /**
     * Задачи с дедлайном, назначенные на дни интервала, по срочности.
     * Задачи без времени дедлайна идут после задач с временем того же дня.
     *
     * @param from первая дата (включительно)
     * @param to   последняя дата (включительно)
     * @return список задач; пустой список, если задач нет
     */
    public List<Task> getTasksWithDeadline(LocalDate from, LocalDate to) {
        return tasksById.values().stream()
                .filter(task -> task.getDeadlineDate() != null)
                .filter(task -> !task.getDate().isBefore(from)
                        && !task.getDate().isAfter(to))
                .sorted(Comparator
                        .comparing(Task::getDeadlineDate)
                        .thenComparing(Task::getDeadlineTime,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparingInt(Task::getId))
                .toList();
    }

    /**
     * @param from первая дата (включительно)
     * @param to   последняя дата (включительно)
     * @return задачи интервала по дате и ID; пустой список, если задач нет
     */
    public List<Task> getTasksByDateRange(LocalDate from, LocalDate to) {
        return tasksById.values().stream()
                .filter(task -> !task.getDate().isBefore(from)
                        && !task.getDate().isAfter(to))
                .sorted(Comparator.comparing(Task::getDate)
                        .thenComparingInt(Task::getId))
                .toList();
    }

    /**
     * @param id идентификатор @return задача, если найдена
     */
    public Optional<Task> getTaskById(int id) {
        return Optional.ofNullable(tasksById.get(id));
    }

    /**
     * @param id идентификатор
     * @return удалённая задача
     * @throws TaskNotFoundException если задача с таким ID не найдена
     */
    public Task deleteTask(int id) throws TaskNotFoundException {
        Task task = tasksById.remove(id);
        if (task == null) {
            throw new TaskNotFoundException(id);
        }
        List<Task> tasks = tasksByDate.get(task.getDate());
        if (tasks != null) {
            tasks.remove(task);
            if (tasks.isEmpty()) {
                tasksByDate.remove(task.getDate());
            }
        }
        return task;
    }

    /**
     * @param id      идентификатор
     * @param newText новый текст
     * @throws TaskNotFoundException если задача с таким ID не найдена
     */
    public void updateTaskText(int id, String newText) throws TaskNotFoundException {
        requireTask(id).setText(newText);
    }

    /**
     * @param id   идентификатор
     * @param date новая дата (может быть null)
     * @param time новое время (может быть null)
     * @throws TaskNotFoundException если задача с таким ID не найдена
     */
    public void updateTaskDateTime(int id, LocalDate date, LocalTime time)
            throws TaskNotFoundException {
        Task task = requireTask(id);
        if (date != null && !task.getDate().equals(date)) {
            List<Task> oldList = tasksByDate.get(task.getDate());
            if (oldList != null) {
                oldList.remove(task);
                if (oldList.isEmpty()) {
                    tasksByDate.remove(task.getDate());
                }
            }
            task.setDate(date);
            tasksByDate.computeIfAbsent(date, key -> new ArrayList<>()).add(task);
        }
        if (time != null) {
            task.setStartTime(time);
        }
    }

    /**
     * @param id   идентификатор
     * @param date новая дата дедлайна (может быть null)
     * @param time новое время дедлайна (может быть null)
     * @throws TaskNotFoundException если задача с таким ID не найдена
     */
    public void updateTaskDeadline(int id, LocalDate date, LocalTime time)
            throws TaskNotFoundException {
        Task task = requireTask(id);
        if (date != null) {
            task.setDeadlineDate(date);
        }
        if (time != null) {
            task.setDeadlineTime(time);
        }
    }

    /**
     * @param id идентификатор
     * @throws TaskNotFoundException если задача с таким ID не найдена
     */
    public void markTaskDone(int id) throws TaskNotFoundException {
        requireTask(id).setDone(true);
    }

    private Task requireTask(int id) throws TaskNotFoundException {
        Task task = tasksById.get(id);
        if (task == null) {
            throw new TaskNotFoundException(id);
        }
        return task;
    }
    
    /**
     * Все задачи, у которых задан дедлайн (не только в интервале).
     *
     * @return список задач; пустой список, если задач нет
     */
    public List<Task> getTasksWithDeadline() {
        return tasksById.values().stream()
                .filter(task -> task.getDeadlineDate() != null)
                .toList();
    }
}