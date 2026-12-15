package bot.logic.state;

import bot.storage.TaskStorage;
import bot.logic.Messages;
import bot.model.State;
import bot.model.Task;
import bot.model.UserSession;
import bot.storage.TaskNotFoundException;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Ожидание номеров задач, которые нужно пометить выполненными.
 */
public class MarkDoneWaitNumbersHandler implements StateHandler {

    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Хранилище задач.
     */
    private final TaskStorage storage;

    /**
     * Создает объект класса.
     *
     * @param buttons кнопки
     * @param storage хранилище задач
     */
    public MarkDoneWaitNumbersHandler(Button buttons,
            TaskStorage storage) {
        this.storage = storage;
        this.buttons = buttons;
    }

    /**
     * Возвращает обрабатываемое состояние.
     * @return состояние диалога
     */
    @Override
    public State state() {
        return State.MARK_DONE_WAIT_NUMBERS;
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
        List<Task> displayTasks = storage.getTasksByDate(
                session.getChatId(), selectedDate.get()).stream()
                .filter(task -> !task.isDone())
                .toList();

        String[] parts = text.trim().split("\\s+");
        List<Integer> numbers = new ArrayList<>();
        for (String part : parts) {
            int number;
            try {
                number = Integer.parseInt(part);
            } catch (NumberFormatException e) {
                return List.of(buttons.cancel(
                        "❌ Неверные номера. Попробуйте еще раз:"));
            }
            if (number < 1 || number > displayTasks.size()) {
                return List.of(buttons.cancel(
                        "❌ Неверные номера. Попробуйте еще раз:"));
            }
            numbers.add(number);
        }

        try {
            for (int number : numbers) {
                storage.markTaskDone(
                        session.getChatId(), displayTasks.get(number - 1).getId());
            }
        } catch (TaskNotFoundException e) {
            session.reset();
            return List.of(new BotResponse(Messages.NOT_FOUND));
        }
        session.reset();
        return List.of(new BotResponse(
                "✅ Задачи помечены как выполненные ("
                        + numbers.size() + " шт.)"));
    }
}
