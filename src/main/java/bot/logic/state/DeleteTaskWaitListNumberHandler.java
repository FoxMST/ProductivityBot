package bot.logic.state;

import bot.logic.Messages;
import bot.model.State;
import bot.model.Task;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Ожидание номера задачи для удаления.
 */
public class DeleteTaskWaitListNumberHandler implements StateHandler {

    private final Button buttons;
    private final DeleteTaskWaitIdOrDateHandler.TaskChoser taskChoser;

    /**
     * @param buttons    кнопки
     * @param taskChoser колбэк выбора задачи
     */
    public DeleteTaskWaitListNumberHandler(
            Button buttons,
            DeleteTaskWaitIdOrDateHandler.TaskChoser taskChoser) {
        this.buttons = buttons;
        this.taskChoser = taskChoser;
    }

    @Override
    public State state() {
        return State.DELETE_TASK_WAIT_LIST_NUMBER;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        Optional<LocalDate> selectedDate = session.getSelectedDate();
        if (selectedDate.isEmpty()) {
            session.reset();
            return List.of(new BotResponse(Messages.UNKNOWN));
        }
        List<Task> tasks = session.getStorage()
                .getTasksByDate(selectedDate.get());
        int number;
        try {
            number = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return List.of(buttons.cancel(
                    "❌ Введите номер задачи из списка (от 1 до "
                            + tasks.size() + ")."));
        }
        if (number < 1 || number > tasks.size()) {
            return List.of(buttons.cancel(
                    "❌ Введите номер задачи из списка (от 1 до "
                            + tasks.size() + ")."));
        }
        return taskChoser.chooseDelete(session, tasks.get(number - 1));
    }
}