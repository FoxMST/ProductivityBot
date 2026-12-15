package bot.logic.command;

import bot.model.Flow;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Реестр команд: маршрутизирует текстовые команды в нужные классы.
 */
public class CommandRegistry {

    /**
     * Реестр команд.
     */
    private final Map<String, Command> commands = new LinkedHashMap<>();
    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Переходы между шагами.
     */
    private final CommandRouter router;

    /**
     * Создает объект класса.
     *
     * @param clock   часы для команд, зависящих от текущей даты
     * @param buttons кнопки
     * @param router  колбэк для переходов сценария
     */
    public CommandRegistry(Clock clock, Button buttons, CommandRouter router) {
        this.buttons = buttons;
        this.router = router;
        register(new StartCommand());
        register(new HelpCommand());
        register(new AddTaskCommand(buttons, router));
        register(new ShowTaskListCommand(buttons, router));
        register(new DeleteTaskCommand(buttons, router));
        register(new EditTaskCommand(buttons, router));
        register(new MarkAsDoneCommand(clock, router));
    }

    /**
     * Добавляет команду в реестр.
     * @param command команда
     */
    private void register(Command command) {
        commands.put(command.name(), command);
    }

    /**
     * Выполняет команду.
     *
     * @param command имя команды
     * @param session сессия
     * @return ответы бота, если команда известна
     */
    public Optional<List<BotResponse>> execute(String command,
                                               UserSession session) {
        Command cmd = commands.get(command);
        if (cmd == null) {
            return Optional.empty();
        }
        return Optional.of(cmd.execute(session));
    }

    /**
     * Распознаёт команду в начале сообщения (с учётом суффикса @username).
     *
     * @param text текст
     * @return имя команды, если это известная команда
     */
    public Optional<String> resolve(String text) {
        String first = text.trim().split("\\s+")[0];
        int at = first.indexOf('@');
        String command = at > 0 ? first.substring(0, at) : first;
        return commands.containsKey(command)
                ? Optional.of(command)
                : Optional.empty();
    }

    /**
     * Колбэк для команд: переходы сценария, зависящие от состояния сессии.
     * Реализуется в {@link bot.logic.ResponseService}.
     */
    public interface CommandRouter {

        /**
         * Задает вопрос и меняет состояние.
         *
         * @param session сессия
         * @param next    новое состояние
         * @param message сообщение
         * @return ответы бота
         */
        List<BotResponse> ask(UserSession session, State next,
                              BotResponse message);

        /**
         * Показывает задачи за день.
         *
         * @param session сессия
         * @param date    дата
         * @param flow    контекст
         * @return ответы бота
         */
        List<BotResponse> showDay(UserSession session, LocalDate date,
                                  Flow flow);
    }
}
