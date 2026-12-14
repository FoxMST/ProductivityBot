package bot.storage;

import bot.model.Task;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

class TaskStorageTest {

    private static final LocalDate DAY1 = LocalDate.of(2026, 12, 12);
    private static final LocalDate DAY2 = LocalDate.of(2026, 12, 13);

    private TaskStorage storage;

    @BeforeEach
    void setUp() {
        storage = new TaskStorage();
    }

    @Test
    void addTaskReturnsIncrementingIds() {
        Assertions.assertEquals(1, storage.addTask("Задача 1", DAY1));
        Assertions.assertEquals(2, storage.addTask("Задача 2", DAY1));
        Assertions.assertEquals(3, storage.addTask("Задача 3", DAY2));
    }

    @Test
    void idsAreGlobalAcrossDates() {
        storage.addTask("На день 1", DAY1);
        Assertions.assertEquals(2, storage.addTask("На день 2", DAY2));
    }

    @Test
    void addTaskStoresTextAndDate() {
        storage.addTask("Купить хлеб", DAY1);
        Task task = storage.getTaskById(1).orElseThrow();
        Assertions.assertEquals("Купить хлеб", task.getText());
        Assertions.assertEquals(DAY1, task.getDate());
    }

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

    @Test
    void getTasksByDateForEmptyDayReturnsEmptyList() {
        List<Task> tasks = storage.getTasksByDate(DAY1);
        Assertions.assertNotNull(tasks);
        Assertions.assertTrue(tasks.isEmpty());
    }

    @Test
    void getTasksByDateReturnsCopy() {
        storage.addTask("Задача", DAY1);
        storage.getTasksByDate(DAY1).clear();
        Assertions.assertEquals(1, storage.getTasksByDate(DAY1).size());
    }

    @Test
    void getTaskByIdReturnsEmptyForMissing() {
        Assertions.assertTrue(storage.getTaskById(999).isEmpty());
    }

    @Test
    void deleteTaskRemovesFromBothIndexes() throws TaskNotFoundException {
        storage.addTask("Задача", DAY1);
        storage.deleteTask(1);
        Assertions.assertTrue(storage.getTaskById(1).isEmpty());
        Assertions.assertTrue(storage.getTasksByDate(DAY1).isEmpty());
    }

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

    @Test
    void updateTaskTextThrowsIfNotFound() {
        TaskNotFoundException exception = Assertions.assertThrows(
                TaskNotFoundException.class,
                () -> storage.updateTaskText(42, "Новый"));
        Assertions.assertEquals(42, exception.getTaskId());
    }
}