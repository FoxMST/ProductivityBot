package bot.logic.state;

import bot.storage.TaskStorage;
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
 * Ожидание номера задачи для редактирования.
 */
public class EditTaskWaitListNumberHandler implements StateHandler {

    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Действие с выбранной задачей.
     */
    private final EditTaskWaitIdOrDateHandler.TaskChoser taskChoser;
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
    public EditTaskWaitListNumberHandler(
            Button buttons,
            EditTaskWaitIdOrDateHandler.TaskChoser taskChoser,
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
        return State.EDIT_TASK_WAIT_LIST_NUMBER;
    }

    /**
     * Обрабатывает ввод пользователя.
     * @param session сессия пользователя
     * @param text    ввод пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        Optional<LocalDate> selectedDate = session.getSelectedDate();
        if (selectedDate.isEmpty()) {
            session.reset();
            return List.of(new BotResponse(Messages.UNKNOWN));
        }
        List<Task> tasks = storage.getTasksByDate(
                session.getChatId(), selectedDate.get());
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
        return taskChoser.chooseEdit(session, tasks.get(number - 1));
    }
}
