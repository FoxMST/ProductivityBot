package bot.logic.command;

import bot.model.Flow;
import bot.model.UserSession;
import bot.ui.BotResponse;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Команда /mark_as_done.
 */
public class MarkAsDoneCommand implements Command {

    /**
     * Часы для текущей даты.
     */
    private final Clock clock;
    /**
     * Переходы между шагами.
     */
    private final CommandRegistry.CommandRouter router;

    /**
     * Создает объект класса.
     *
     * @param clock  часы для текущей даты
     * @param router маршрутизатор шагов
     */
    public MarkAsDoneCommand(Clock clock,
                             CommandRegistry.CommandRouter router) {
        this.clock = clock;
        this.router = router;
    }

    /**
     * Возвращает имя команды.
     * @return имя команды
     */
    @Override
    public String name() {
        return "/mark_as_done";
    }

    /**
     * Выполняет команду.
     * @param session сессия пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> execute(UserSession session) {
        return router.showDay(session, LocalDate.now(clock), Flow.MARK_DONE);
    }
}
