package bot.logic.state;

import bot.logic.DateTimeParser;
import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Ожидание даты новой задачи.
 */
public class AddTaskWaitDateHandler implements StateHandler {

    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Разбор и форматирование даты и времени.
     */
    private final DateTimeParser parser;

    /**
     * Создает объект класса.
     *
     * @param buttons кнопки
     * @param parser  парсер дат
     */
    public AddTaskWaitDateHandler(Button buttons, DateTimeParser parser) {
        this.buttons = buttons;
        this.parser = parser;
    }

    /**
     * Возвращает обрабатываемое состояние.
     * @return состояние диалога
     */
    @Override
    public State state() {

        return State.ADD_TASK_WAIT_DATE;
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
            session.setSelectedDate(parser.parseDate(text));
            session.setState(State.ADD_TASK_ASK_TIME);
            return List.of(buttons.yesNo(
                    "Добавить рекомендуемое время начала?"));
        } catch (DateTimeParseException e) {
            return List.of(buttons.cancel(Messages.BAD_DATE));
        }
    }
}