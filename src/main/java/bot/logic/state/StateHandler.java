package bot.logic.state;

import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Обработчик одного состояния диалога.
 */
public interface StateHandler {

    /**
     * Возвращает состояние обработчика.
     *
     * @return состояние, которое обрабатывает этот handler
     */
    State state();

    /**
     * Обрабатывает ввод пользователя.
     *
     * @param session сессия
     * @param text    ввод пользователя
     * @return ответы бота
     */
    List<BotResponse> handle(UserSession session, String text);
}
