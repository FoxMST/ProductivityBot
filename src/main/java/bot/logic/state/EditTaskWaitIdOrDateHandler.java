package bot.logic.state;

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

    private final Button buttons;
    private final TaskChoser taskChoser;

    /**
     * @param buttons    кнопки
     * @param taskChoser колбэк выбора задачи
     */
    public EditTaskWaitIdOrDateHandler(Button buttons, TaskChoser taskChoser) {
        this.buttons = buttons;
        this.taskChoser = taskChoser;
    }

    @Override
    public State state() {
        return State.EDIT_TASK_WAIT_ID_OR_DATE;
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
        return taskChoser.chooseEdit(session, task.get());
    }

    /**
     * Колбэк выбора задачи для редактирования.
     */
    public interface TaskChoser {

        /**
         * @param session сессия
         * @param task    задача
         * @return ответы бота
         */
        List<BotResponse> chooseEdit(UserSession session, Task task);
    }
}