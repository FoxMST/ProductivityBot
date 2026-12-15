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
 * Ожидание ID задачи для редактирования.
 */
public class EditTaskWaitIdOrDateHandler implements StateHandler {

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
    public EditTaskWaitIdOrDateHandler(Button buttons, TaskChoser taskChoser,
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
        return State.EDIT_TASK_WAIT_ID_OR_DATE;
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
        return taskChoser.chooseEdit(session, task.get());
    }

    /**
     * Колбэк выбора задачи для редактирования.
     */
    public interface TaskChoser {

        /**
         * Выбирает задачу для редактирования.
         *
         * @param session сессия
         * @param task    задача
         * @return ответы бота
         */
        List<BotResponse> chooseEdit(UserSession session, Task task);
    }
}
