package bot.storage;

import bot.model.Task;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Тесты хранилища задач.
 */
class TaskStorageTest {

    /**
     * ID первого чата.
     */
    private static final long CHAT = 1L;

    /**
     * ID второго чата.
     */
    private static final long OTHER = 2L;

    /**
     * Первая тестовая дата.
     */
    private static final LocalDate day1 = LocalDate.of(2026, 12, 12);
    /**
     * Вторая тестовая дата.
     */
    private static final LocalDate day2 = LocalDate.of(2026, 12, 13);
    /**
     * Тестируемое хранилище.
     */
    private TaskStorage storage;

    /**
     * Создает чистое хранилище.
     */
    @BeforeEach
    void setUp() {
        storage = new TaskStorage();
    }

    /**
     * Проверяет, что номера растут внутри чата независимо от даты.
     */
    @Test
    void idsGrowAcrossDates() {
        Assertions.assertEquals(1, storage.addTask(CHAT, "A", day1));
        Assertions.assertEquals(2, storage.addTask(CHAT, "B", day2));
    }

    /**
     * Проверяет, что чаты не видят задачи друг друга.
     */
    @Test
    void chatsAreIsolated() {
        storage.addTask(CHAT, "A", day1);

        Assertions.assertTrue(storage.getTasksByDate(OTHER, day1).isEmpty());
        Assertions.assertTrue(storage.getTaskById(OTHER, 1).isEmpty());
        Assertions.assertEquals(1, storage.addTask(OTHER, "B", day1));
        Assertions.assertThrows(TaskNotFoundException.class,
                () -> storage.deleteTask(OTHER, 2));
    }

    /**
     * Проверяет порядок задач и то, что выдается копия списка.
     */
    @Test
    void returnsOrderedCopy() {
        storage.addTask(CHAT, "A", day1);
        storage.addTask(CHAT, "B", day1);
        storage.getTasksByDate(CHAT, day1).clear();

        List<Task> tasks = storage.getTasksByDate(CHAT, day1);
        Assertions.assertEquals("A", tasks.get(0).getText());
        Assertions.assertEquals("B", tasks.get(1).getText());
    }

    /**
     * Проверяет удаление и повторное удаление.
     */
    @Test
    void deletesTask() throws TaskNotFoundException {
        storage.addTask(CHAT, "A", day1);
        storage.deleteTask(CHAT, 1);

        Assertions.assertTrue(storage.getTaskById(CHAT, 1).isEmpty());
        Assertions.assertTrue(storage.getTasksByDate(CHAT, day1).isEmpty());
        TaskNotFoundException exception = Assertions.assertThrows(
                TaskNotFoundException.class,
                () -> storage.deleteTask(CHAT, 1));
        Assertions.assertEquals(1, exception.getTaskId());
    }

    /**
     * Проверяет перенос задачи на другой день.
     */
    @Test
    void movesTaskBetweenDates() throws TaskNotFoundException {
        storage.addTask(CHAT, "A", day1);
        storage.updateTaskDateTime(CHAT, 1, day2, LocalTime.NOON);

        Assertions.assertTrue(storage.getTasksByDate(CHAT, day1).isEmpty());
        Task task = storage.getTasksByDate(CHAT, day2).get(0);
        Assertions.assertEquals(LocalTime.NOON, task.getStartTime());
    }

    /**
     * Проверяет изменение текста, дедлайна и статуса.
     */
    @Test
    void updatesTask() throws TaskNotFoundException {
        storage.addTask(CHAT, "A", day1);
        storage.updateTaskText(CHAT, 1, "B");
        storage.updateTaskDeadline(CHAT, 1, day2, null);
        storage.markTaskDone(CHAT, 1);

        Task task = storage.getTaskById(CHAT, 1).orElseThrow();
        Assertions.assertEquals("B", task.getText());
        Assertions.assertEquals(day2, task.getDeadlineDate());
        Assertions.assertTrue(task.isDone());
    }
}
