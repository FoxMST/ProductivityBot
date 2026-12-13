package bot.logic.state;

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

    private final Button buttons;

    /**
     * @param buttons кнопки
     */
    public MarkDoneWaitNumbersHandler(Button buttons) {
        this.buttons = buttons;
    }

    @Override
    public State state() {
        return State.MARK_DONE_WAIT_NUMBERS;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        Optional<LocalDate> selectedDate = session.getSelectedDate();
        if (selectedDate.isEmpty()) {
            session.reset();
            return List.of(new BotResponse(Messages.UNKNOWN));
        }
        List<Task> displayTasks = session.getStorage()
                .getTasksByDate(selectedDate.get()).stream()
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
                session.getStorage().markTaskDone(
                        displayTasks.get(number - 1).getId());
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