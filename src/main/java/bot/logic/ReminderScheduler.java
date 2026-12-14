package bot.logic;

import bot.ui.BotResponse;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Фоновый планировщик напоминаний.
 * Раз в 30 секунд запрашивает у {@link ResponseService} готовые напоминания
 * и передаёт их в {@link ReminderSender} — адаптер конкретного мессенджера.
 */
public class ReminderScheduler implements AutoCloseable {

    /**
     * Период проверки напоминаний в секундах.
     */
    private static final long PERIOD_SECONDS = 30;

    /**
     * Сервис логики (источник напоминаний).
     */
    private final ResponseService logic;

    /**
     * Канал отправки напоминаний.
     */
    private final ReminderSender sender;

    /**
     * Пул на один поток.
     */
    private final ScheduledExecutorService executor;

    /**
     * @param logic  сервис логики (источник напоминаний)
     * @param sender канал отправки (адаптер мессенджера)
     */
    public ReminderScheduler(ResponseService logic, ReminderSender sender) {
        this.logic = logic;
        this.sender = sender;
        this.executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "reminder-scheduler");
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * Запускает периодическую проверку напоминаний.
     * Первый запуск — через {@link #PERIOD_SECONDS} секунд.
     */
    public void start() {
        executor.scheduleAtFixedRate(this::tick,
                PERIOD_SECONDS, PERIOD_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * Один тик планировщика: запросить готовые напоминания и отправить.
     * Исключения логируются, чтобы поток не умирал.
     */
    private void tick() {
        try {
            logic.collectDueReminders().forEach(sender::send);
        } catch (Exception e) {
            System.err.println("Ошибка проверки напоминаний: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Останавливает планировщик.
     */
    @Override
    public void close() {
        executor.shutdownNow();
    }

    /**
     * Отправка напоминаний в мессенджер.
     */
    public interface ReminderSender {

        /**
         * @param chatId    ID чата/пользователя
         * @param responses ответы бота (обычно одно сообщение‑напоминание)
         */
        void send(long chatId, List<BotResponse> responses);
    }
}