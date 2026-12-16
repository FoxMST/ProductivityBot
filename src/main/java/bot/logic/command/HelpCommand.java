package bot.logic.command;

import bot.logic.Messages;
import bot.model.UserSession;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Команда /help.
 */
public class HelpCommand implements Command {

    /**
     * Создает команду справки.
     */
    public HelpCommand() {
    }

    /**
     * Возвращает имя команды.
     * @return имя команды
     */
    @Override
    public String name() {

        return "/help";
    }

    /**
     * Выполняет команду.
     * @param session сессия пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> execute(UserSession session) {

        return List.of(new BotResponse(Messages.HELP));
    }
}