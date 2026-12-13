package bot.storage;

/**
 * Проверяемое исключение: задача с указанным ID не найдена.
 * Проверяемое, потому что вызывающий код обязан явно обработать
 * ситуацию «задачи нет» — это ожидаемая бизнес-ошибка, а не баг.
 */
public class TaskNotFoundException extends Exception {

    private final int taskId;

    /**
     * @param taskId идентификатор, по которому задача не найдена
     */
    public TaskNotFoundException(int taskId) {
        super("Задача с ID " + taskId + " не найдена");
        this.taskId = taskId;
    }

    /**
     * @return идентификатор, по которому задача не найдена
     */
    public int getTaskId() {
        return taskId;
    }
}