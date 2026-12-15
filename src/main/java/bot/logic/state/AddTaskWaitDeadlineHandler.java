package bot.logic.state;

import bot.logic.DraftSaver;
import bot.logic.DateTimeParser;
import bot.logic.Messages;
import bot.logic.ParsedDateTime;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Ожидание дедлайна новой задачи.
 */
public class AddTaskWaitDeadlineHandler implements StateHandler {

    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Разбор и форматирование даты и времени.
     */
    private final DateTimeParser parser;
    /**
     * Сохранение черновиков.
     */
    private final DraftSaver saver;

    /**
     * Создает объект класса.
     *
     * @param buttons кнопки
     * @param parser  парсер дат/времени
     * @param saver   сохранение черновиков
     */
    public AddTaskWaitDeadlineHandler(Button buttons, DateTimeParser parser,
            DraftSaver saver) {
        this.saver = saver;
        this.buttons = buttons;
        this.parser = parser;
    }

    /**
     * Возвращает обрабатываемое состояние.
     * @return состояние диалога
     */
    @Override
    public State state() {
        return State.ADD_TASK_WAIT_DEADLINE;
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
            ParsedDateTime parsed = parser.parse(text);
            if (parsed.isEmpty()) {
                return List.of(buttons.cancel(
                        "❌ Ошибка. Введите ДД.ММ.ГГГГ ЧЧ:ММ, "
                                + "или только ДД.ММ.ГГГГ, или только ЧЧ:ММ"));
            }
            LocalDate date = parsed.date();
            LocalTime time = parsed.time();
            if (date == null) {
                date = session.getSelectedDate().orElse(null);
            }
            session.setPendingDeadlineDate(date);
            session.setPendingDeadlineTime(time);
            saver.save(session);
            return List.of(new BotResponse(Messages.TASK_ADDED));
        } catch (DateTimeParseException e) {
            return List.of(buttons.cancel(
                    "❌ Ошибка. Введите ДД.ММ.ГГГГ ЧЧ:ММ, "
                            + "или только ДД.ММ.ГГГГ, или только ЧЧ:ММ"));
        }
    }
}
