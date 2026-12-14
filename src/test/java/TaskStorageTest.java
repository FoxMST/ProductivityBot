package bot.storage;

import bot.model.Task;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

/**
 * Набор проверок для хранилища задач.
 */
class TaskStorageTest {

    private static final LocalDate DAY1 = LocalDate.of(2026, 12, 12);
    private static final LocalDate DAY2 = LocalDate.of(2026, 12, 13);

    private TaskStorage storage;

    /**
     * Создает чистое хранилище перед каждой проверкой.
     */
    @BeforeEach
    void setUp() {
        storage = new TaskStorage();
    }

    /**
     * Проверяет, что при добавлении выдаются возрастающие номера.
     */
    @Test
    void addTaskReturnsIncrementingIds() {
        Assertions.assertEquals(1, storage.addTask("Задача 1", DAY1));
        Assertions.assertEquals(2, storage.addTask("Задача 2", DAY1));
        Assertions.assertEquals(3, storage.addTask("Задача 3", DAY2));
    }

    /**
     * Проверяет, что нумерация задач общая для всех дат.
     */
    @Test
    void idsAreGlobalAcrossDates() {
        storage.addTask("На день 1", DAY1);
        Assertions.assertEquals(2, storage.addTask("На день 2", DAY2));
    }

    /**
     * Проверяет корректное сохранение текста и даты задачи.
     */
    @Test
    void addTaskStoresTextAndDate() {
        storage.addTask("Купить хлеб", DAY1);
        Task task = storage.getTaskById(1).orElseThrow();
        Assertions.assertEquals("Купить хлеб", task.getText());
        Assertions.assertEquals(DAY1, task.getDate());
    }

    /**
     * Проверяет выдачу задач только за указанный день.
     */
    @Test
    void getTasksByDateReturnsOnlyThatDay() {
        storage.addTask("Задача A", DAY1);
        storage.addTask("Задача B", DAY1);
        storage.addTask("Задача C", DAY2);

        List<Task> tasks = storage.getTasksByDate(DAY1);
        Assertions.assertEquals(2, tasks.size());
        Assertions.assertEquals("Задача A", tasks.get(0).getText());
        Assertions.assertEquals("Задача B", tasks.get(1).getText());
    }

    /**
     * Проверяет выдачу пустого списка, если за день задач нет.
     */
    @Test
    void getTasksByDateForEmptyDayReturnsEmptyList() {
        List<Task> tasks = storage.getTasksByDate(DAY1);
        Assertions.assertNotNull(tasks);
        Assertions.assertTrue(tasks.isEmpty());
    }

    /**
     * Проверяет, что выдается копия списка, а не ссылка на внутренний.
     */
    @Test
    void getTasksByDateReturnsCopy() {
        storage.addTask("Задача", DAY1);
        storage.getTasksByDate(DAY1).clear();
        Assertions.assertEquals(1, storage.getTasksByDate(DAY1).size());
    }

    /**
     * Проверяет выдачу пустого значения при поиске несуществующей задачи.
     */
    @Test
    void getTaskByIdReturnsEmptyForMissing() {
        Assertions.assertTrue(storage.getTaskById(999).isEmpty());
    }

    /**
     * Проверяет удаление задачи из обоих внутренних хранилищ.
     */
    @Test
    void deleteTaskRemovesFromBothIndexes() throws TaskNotFoundException {
        storage.addTask("Задача", DAY1);
        storage.deleteTask(1);
        Assertions.assertTrue(storage.getTaskById(1).isEmpty());
        Assertions.assertTrue(storage.getTasksByDate(DAY1).isEmpty());
    }

    /**
     * Проверяет выброс исключения при попытке удалить отсутствующую задачу.
     */
    @Test
    void deleteTaskThrowsIfNotFound() {
        TaskNotFoundException exception = Assertions.assertThrows(
                TaskNotFoundException.class,
                () -> storage.deleteTask(42));
        Assertions.assertEquals(42, exception.getTaskId());
        Assertions.assertEquals(
                "Задача с ID 42 не найдена",
                exception.getMessage());
    }

    /**
     * Проверяет выброс исключения при обновлении текста отсутствующей задачи.
     */
    @Test
    void updateTaskTextThrowsIfNotFound() {
        TaskNotFoundException exception = Assertions.assertThrows(
                TaskNotFoundException.class,
                () -> storage.updateTaskText(42, "Новый"));
        Assertions.assertEquals(42, exception.getTaskId());
    }
}