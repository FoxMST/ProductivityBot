package bot.logic.command;

import bot.logic.Messages;
import bot.model.UserSession;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Команда /start.
 */
public class StartCommand implements Command {

    /**
     * Создает команду начала диалога.
     */
    public StartCommand() {
    }

    /**
     * Возвращает имя команды.
     * @return имя команды
     */
    @Override
    public String name() {

        return "/start";
    }

    /**
     * Выполняет команду.
     * @param session сессия пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> execute(UserSession session) {

        return List.of(new BotResponse(Messages.START));
    }
}