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
 * Ожидание произвольного периода статистики.
 */
public class StatWaitCustomPeriodHandler implements StateHandler {

    /**
     * Журнал обработчика.
     */
    private static final System.Logger LOGGER = System.getLogger(
            StatWaitCustomPeriodHandler.class.getName());

    /**
     * Кнопки.
     */
    private final Button buttons;
    /**
     * Парсер дат.
     */
    private final DateTimeParser parser;
    /**
     * Колбэк показа статистики.
     */
    private final StatisticsShower shower;

    /**
     * @param buttons кнопки
     * @param parser  парсер дат
     * @param shower  колбэк показа статистики
     */
    public StatWaitCustomPeriodHandler(Button buttons, DateTimeParser parser,
                                       StatisticsShower shower) {
        this.buttons = buttons;
        this.parser = parser;
        this.shower = shower;
    }

    @Override
    public State state() {
        return State.STAT_WAIT_CUSTOM_PERIOD;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        String[] parts = text.trim().split("-", 2);
        if (parts.length != 2) {
            return List.of(buttons.cancel(Messages.BAD_STAT_DATE));
        }
        try {
            LocalDate from = parser.parseShortDate(parts[0]);
            LocalDate to = parser.parseShortDate(parts[1]);
            if (to.isBefore(from)) {
                return List.of(buttons.cancel(Messages.BAD_STAT_RANGE));
            }
            return shower.show(session, from, to);
        } catch (DateTimeParseException e) {
            LOGGER.log(System.Logger.Level.DEBUG, "Неверный период: " + text, e);
            return List.of(buttons.cancel(Messages.BAD_STAT_DATE));
        }
    }

    /**
     * Колбэк показа статистики.
     */
    public interface StatisticsShower {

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
