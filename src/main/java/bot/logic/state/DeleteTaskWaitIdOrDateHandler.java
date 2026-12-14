package bot.logic.state;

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

    private final Button buttons;
    private final TaskChoser taskChoser;

    /**
     * @param buttons    кнопки
     * @param taskChoser колбэк выбора задачи
     */
    public DeleteTaskWaitIdOrDateHandler(Button buttons, TaskChoser taskChoser) {
        this.buttons = buttons;
        this.taskChoser = taskChoser;
    }

    @Override
    public State state() {
        return State.DELETE_TASK_WAIT_ID_OR_DATE;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        int id;
        try {
            id = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return List.of(buttons.dayChoice(
                    "❌ Введите ID задачи (число) или выберите день кнопкой."));
        }
        Optional<Task> task = session.getStorage().getTaskById(id);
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
         * @param session сессия
         * @param task    задача
         * @return ответы бота
         */
        List<BotResponse> chooseDelete(UserSession session, Task task);
    }
}