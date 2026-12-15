package bot.logic.command;

import bot.model.UserSession;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Команда бота. Каждая команда — отдельный класс.
 */
public interface Command {

    /**
     * Возвращает имя команды.
     *
     * @return текст команды, например "/add_task"
     */
    String name();

    /**
     * Выполняет команду.
     *
     * @param session сессия пользователя
     * @return ответы бота
     */
    List<BotResponse> execute(UserSession session);
}
