package bot.storage;

import bot.model.Task;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Хранилище задач всех пользователей в оперативной памяти.
 * Задачи лежат в одной многоуровневой структуре: чат, дата, номер задачи.
 */
public class TaskStorage {

    /**
     * Задачи: ID чата → дата → ID задачи → задача.
     * Внутри дня задачи идут в порядке добавления.
     */
    private final Map<Long, Map<LocalDate, Map<Integer, Task>>> tasks =
            new HashMap<>();

    /**
     * Последний выданный ID задачи в каждом чате.
     */
    private final Map<Long, Integer> lastIds = new HashMap<>();

    /**
     * Создает пустое хранилище.
     */
    public TaskStorage() {
    }

    /**
     * Добавляет задачу без времени и дедлайна.
     *
     * @param chatId ID чата
     * @param text   текст задачи
     * @param date   дата задачи
     * @return идентификатор добавленной задачи
     */
    public int addTask(long chatId, String text, LocalDate date) {
        return addTask(chatId, text, date, null, null, null);
    }

    /**
     * Добавляет задачу со всеми параметрами.
     *
     * @param chatId       ID чата
     * @param text         текст задачи
     * @param date         дата задачи
     * @param startTime    время начала (может быть null)
     * @param deadlineDate дата дедлайна (может быть null)
     * @param deadlineTime время дедлайна (может быть null)
     * @return идентификатор добавленной задачи
     */
    public int addTask(long chatId, String text, LocalDate date,
                       LocalTime startTime, LocalDate deadlineDate,
                       LocalTime deadlineTime) {
        int id = lastIds.merge(chatId, 1, Integer::sum);
        Task task = new Task(id, text, date);
        task.setStartTime(startTime);
        task.setDeadlineDate(deadlineDate);
        task.setDeadlineTime(deadlineTime);
        put(chatId, task);
        return id;
    }

    /**
     * Возвращает задачи чата на указанную дату.
     *
     * @param chatId ID чата
     * @param date   дата
     * @return копия списка задач; пустой список, если задач нет
     */
    public List<Task> getTasksByDate(long chatId, LocalDate date) {
        return new ArrayList<>(tasks
                .getOrDefault(chatId, Map.of())
                .getOrDefault(date, Map.of())
                .values());
    }

    /**
     * Ищет задачу чата по номеру.
     *
     * @param chatId ID чата
     * @param id     идентификатор задачи
     * @return задача, если найдена
     */
    public Optional<Task> getTaskById(long chatId, int id) {
        return tasks.getOrDefault(chatId, Map.of()).values().stream()
                .filter(day -> day.containsKey(id))
                .map(day -> day.get(id))
                .findFirst();
    }

    /**
     * Удаляет задачу.
     *
     * @param chatId ID чата
     * @param id     идентификатор задачи
     * @throws TaskNotFoundException если задача не найдена
     */
    public void deleteTask(long chatId, int id) throws TaskNotFoundException {
        remove(chatId, requireTask(chatId, id));
    }

    /**
     * Меняет текст задачи.
     *
     * @param chatId  ID чата
     * @param id      идентификатор задачи
     * @param newText новый текст
     * @throws TaskNotFoundException если задача не найдена
     */
    public void updateTaskText(long chatId, int id, String newText)
            throws TaskNotFoundException {
        requireTask(chatId, id).setText(newText);
    }

    /**
     * Меняет дату и время начала задачи.
     *
     * @param chatId ID чата
     * @param id     идентификатор задачи
     * @param date   новая дата (может быть null)
     * @param time   новое время (может быть null)
     * @throws TaskNotFoundException если задача не найдена
     */
    public void updateTaskDateTime(long chatId, int id, LocalDate date,
                                   LocalTime time)
            throws TaskNotFoundException {
        Task task = requireTask(chatId, id);
        if (date != null && !task.getDate().equals(date)) {
            remove(chatId, task);
            task.setDate(date);
            put(chatId, task);
        }
        if (time != null) {
            task.setStartTime(time);
        }
    }

    /**
     * Меняет дедлайн задачи.
     *
     * @param chatId ID чата
     * @param id     идентификатор задачи
     * @param date   новая дата дедлайна (может быть null)
     * @param time   новое время дедлайна (может быть null)
     * @throws TaskNotFoundException если задача не найдена
     */
    public void updateTaskDeadline(long chatId, int id, LocalDate date,
                                   LocalTime time)
            throws TaskNotFoundException {
        Task task = requireTask(chatId, id);
        if (date != null) {
            task.setDeadlineDate(date);
        }
        if (time != null) {
            task.setDeadlineTime(time);
        }
    }

    /**
     * Помечает задачу выполненной.
     *
     * @param chatId ID чата
     * @param id     идентификатор задачи
     * @throws TaskNotFoundException если задача не найдена
     */
    public void markTaskDone(long chatId, int id) throws TaskNotFoundException {
        requireTask(chatId, id).setDone(true);
    }

    /**
     * Кладет задачу в структуру по ее дате и номеру.
     *
     * @param chatId ID чата
     * @param task   задача
     */
    private void put(long chatId, Task task) {
        tasks.computeIfAbsent(chatId, key -> new HashMap<>())
                .computeIfAbsent(task.getDate(), key -> new LinkedHashMap<>())
                .put(task.getId(), task);
    }

    /**
     * Убирает существующую задачу из структуры вместе с опустевшим днем.
     *
     * @param chatId ID чата
     * @param task   задача
     */
    private void remove(long chatId, Task task) {
        Map<LocalDate, Map<Integer, Task>> days = tasks.get(chatId);
        Map<Integer, Task> day = days.get(task.getDate());
        day.remove(task.getId());
        if (day.isEmpty()) {
            days.remove(task.getDate());
        }
    }

    /**
     * Находит задачу, которая обязана существовать.
     *
     * @param chatId ID чата
     * @param id     идентификатор задачи
     * @return задача
     * @throws TaskNotFoundException если задача не найдена
     */
    private Task requireTask(long chatId, int id)
            throws TaskNotFoundException {
        return getTaskById(chatId, id)
                .orElseThrow(() -> new TaskNotFoundException(id));
    }
}
