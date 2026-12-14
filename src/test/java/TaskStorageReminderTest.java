package bot.storage;

import bot.model.Task;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты перегрузки {@link TaskStorage#getTasksWithDeadline()}.
 */
@DisplayName("TaskStorage: getTasksWithDeadline()")
class TaskStorageReminderTest {

    @Test
    @DisplayName("пустое хранилище — пустой список")
    void emptyStorageReturnsEmpty() {
        assertTrue(new TaskStorage().getTasksWithDeadline().isEmpty());
    }

    @Test
    @DisplayName("возвращаются только задачи с дедлайном")
    void returnsOnlyWithDeadline() {
        TaskStorage storage = new TaskStorage();
        storage.addTask("без дедлайна", LocalDate.of(2026, 12, 9));
        storage.addTask("с дедлайном", LocalDate.of(2026, 12, 9), null,
                LocalDate.of(2026, 12, 10), LocalTime.of(15, 0));

        List<Task> tasks = storage.getTasksWithDeadline();

        assertEquals(1, tasks.size());
        assertEquals("с дедлайном", tasks.get(0).getText());
    }
}