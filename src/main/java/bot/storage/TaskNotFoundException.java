package bot.storage;

/**
 * Проверяемое исключение: задача с указанным ID не найдена.
 * Проверяемое, потому что вызывающий код обязан явно обработать
 */
public class TaskNotFoundException extends Exception {

    /**
     * Идентификатор ненайденной задачи.
     */
    private final int taskId;

    /**
     * Создает объект класса.
     *
     * @param taskId идентификатор, по которому задача не найдена
     */
    public TaskNotFoundException(int taskId) {
        super("Задача с ID " + taskId + " не найдена");
        this.taskId = taskId;
    }

    /**
     * Возвращает номер ненайденной задачи.
     *
     * @return идентификатор, по которому задача не найдена
     */
    public int getTaskId() {
        return taskId;
    }
}
