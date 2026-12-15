package bot.logic.state;

import bot.logic.DateTimeParser;
import bot.logic.Messages;
import bot.model.Flow;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Ожидание даты для удаления задачи.
 */
public class DeleteTaskWaitCustomDateHandler implements StateHandler {

    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Разбор и форматирование даты и времени.
     */
    private final DateTimeParser parser;
    /**
     * Показ задач за день.
     */
    private final ShowTaskListWaitCustomDateHandler.DayShower dayShower;

    /**
     * Создает объект класса.
     *
     * @param buttons   кнопки
     * @param parser    парсер
     * @param dayShower колбэк показа дня
     */
    public DeleteTaskWaitCustomDateHandler(
            Button buttons,
            DateTimeParser parser,
            ShowTaskListWaitCustomDateHandler.DayShower dayShower) {
        this.buttons = buttons;
        this.parser = parser;
        this.dayShower = dayShower;
    }

    /**
     * Возвращает обрабатываемое состояние.
     * @return состояние диалога
     */
    @Override
    public State state() {
        return State.DELETE_TASK_WAIT_CUSTOM_DATE;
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
            return dayShower.show(session, parser.parseDate(text), Flow.DELETE);
        } catch (DateTimeParseException e) {
            return List.of(buttons.cancel(Messages.BAD_DATE));
        }
    }
}
