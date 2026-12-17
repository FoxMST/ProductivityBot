package bot.logic.state;

import bot.storage.TaskStorage;
import bot.model.State;
import bot.model.Task;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;
import java.util.Optional;

/**
 * Ожидание ID задачи для удаления.
 */
public class DeleteTaskWaitIdOrDateHandler implements StateHandler {

    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Действие с выбранной задачей.
     */
    private final TaskChoser taskChoser;
    /**
     * Хранилище задач.
     */
    private final TaskStorage storage;

    /**
     * Создает объект класса.
     *
     * @param buttons    кнопки
     * @param taskChoser колбэк выбора задачи
     * @param storage хранилище задач
     */
    public DeleteTaskWaitIdOrDateHandler(Button buttons, TaskChoser taskChoser,
            TaskStorage storage) {
        this.storage = storage;
        this.buttons = buttons;
        this.taskChoser = taskChoser;
    }

    /**
     * Возвращает обрабатываемое состояние.
     * @return состояние диалога
     */
    @Override
    public State state() {

        return State.DELETE_TASK_WAIT_ID_OR_DATE;
    }

    /**
     * Обрабатывает ввод пользователя.
     * @param session сессия пользователя
     * @param text    ввод пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        int id;
        try {
            id = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return List.of(buttons.dayChoice(
                    "❌ Введите ID задачи (число) или выберите день кнопкой."));
        }
        Optional<Task> task = storage.getTaskById(session.getChatId(), id);
        if (task.isEmpty()) {
            return List.of(buttons.dayChoice("❌ Задача с ID " + id
                    + " не найдена. Введите другой ID или выберите день:"));
        }
        return taskChoser.chooseDelete(session, task.get());
    }

    /**
     * Колбэк выбора задачи для удаления.
     */
    public interface TaskChoser {

        /**
         * Выбирает задачу для удаления.
         *
         * @param session сессия
         * @param task    задача
         * @return ответы бота
         */
        List<BotResponse> chooseDelete(UserSession session, Task task);
    }
}