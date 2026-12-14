package bot.logic.state;

import bot.logic.DateTimeParser;
import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Ожидание интервала дат для списка задач с дедлайном.
 */
public class ShowDeadlineWaitIntervalHandler implements StateHandler {

    /**
     * Кнопки.
     */
    private final Button buttons;
    /**
     * Парсер дат.
     */
    private final DateTimeParser parser;
    /**
     * Колбэк показа списка.
     */
    private final DeadlineShower shower;

    /**
     * @param buttons кнопки
     * @param parser  парсер дат
     * @param shower  колбэк показа списка
     */
    public ShowDeadlineWaitIntervalHandler(Button buttons,
                                           DateTimeParser parser,
                                           DeadlineShower shower) {
        this.buttons = buttons;
        this.parser = parser;
        this.shower = shower;
    }

    @Override
    public State state() {
        return State.SHOW_DEADLINE_WAIT_INTERVAL;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        String[] parts = text.trim().split("-");
        if (parts.length != 2) {
            return badInterval();
        }
        try {
            LocalDate from = parser.parseDate(parts[0]);
            LocalDate to = parser.parseDate(parts[1]);
            if (to.isBefore(from)) {
                return badInterval();
            }
            return shower.show(session, from, to);
        } catch (DateTimeParseException e) {
            System.getLogger(ShowDeadlineWaitIntervalHandler.class.getName())
                    .log(System.Logger.Level.DEBUG, "Неверный интервал: " + text, e);
            return badInterval();
        }
    }

    private List<BotResponse> badInterval() {
        return List.of(buttons.intervalChoice(Messages.BAD_INTERVAL));
    }

    /**
     * Колбэк показа задач с дедлайном.
     */
    public interface DeadlineShower {

        /**
         * @param session сессия
         * @param from    первая дата
         * @param to      последняя дата
         * @return ответы бота
         */
        List<BotResponse> show(UserSession session, LocalDate from,
                               LocalDate to);
    }
}
