package bot.logic.state;

import bot.storage.TaskStorage;
import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.storage.TaskNotFoundException;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Ожидание нового текста задачи.
 */
public class EditTaskWaitNewTextHandler implements StateHandler {

    /**
     * Хранилище задач.
     */
    private final TaskStorage storage;

    /**
     * Создает объект класса.
     *
     * @param storage хранилище задач
     */
    public EditTaskWaitNewTextHandler(TaskStorage storage) {

        this.storage = storage;
    }

    /**
     * Возвращает обрабатываемое состояние.
     * @return состояние диалога
     */
    @Override
    public State state() {

        return State.EDIT_TASK_WAIT_NEW_TEXT;
    }

    /**
     * Обрабатывает ввод пользователя.
     * @param session сессия пользователя
     * @param text    ввод пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        try {
            storage.updateTaskText(session.getChatId(), session.getPendingTaskId(), text);
            session.reset();
            return List.of(new BotResponse(Messages.TASK_UPDATED));
        } catch (TaskNotFoundException e) {
            session.reset();
            return List.of(new BotResponse(Messages.NOT_FOUND));
        }
    }
}