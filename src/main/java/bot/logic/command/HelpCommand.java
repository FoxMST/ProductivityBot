package bot.logic.command;

import bot.logic.Messages;
import bot.model.UserSession;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Команда /help.
 */
public class HelpCommand implements Command {

    @Override
    public String name() {
        return "/help";
    }

    @Override
    public List<BotResponse> execute(UserSession session) {
        return List.of(new BotResponse(Messages.HELP));
    }
}