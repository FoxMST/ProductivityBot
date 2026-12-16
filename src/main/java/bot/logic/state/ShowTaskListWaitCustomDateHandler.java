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
 * Ожидание даты для показа списка задач.
 */
public class ShowTaskListWaitCustomDateHandler implements StateHandler {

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
    private final DayShower dayShower;

    /**
     * Создает объект класса.
     *
     * @param buttons   кнопки
     * @param parser    парсер
     * @param dayShower колбэк показа дня
     */
    public ShowTaskListWaitCustomDateHandler(Button buttons,
                                             DateTimeParser parser,
                                             DayShower dayShower) {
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

        return State.SHOW_TASKLIST_WAIT_CUSTOM_DATE;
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
            return dayShower.show(session, parser.parseDate(text), Flow.SHOW);
        } catch (DateTimeParseException e) {
            return List.of(buttons.cancel(Messages.BAD_DATE));
        }
    }

    /**
     * Колбэк для показа задач на дату.
     */
    public interface DayShower {

        /**
         * Показывает задачи на дату.
         *
         * @param session сессия
         * @param date    дата
         * @param flow    контекст
         * @return ответы бота
         */
        List<BotResponse> show(UserSession session,
                               java.time.LocalDate date,
                               Flow flow);
    }
}