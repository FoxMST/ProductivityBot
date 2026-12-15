package bot;

import io.github.cdimascio.dotenv.Dotenv;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

/**
 * Точка входа.
 */
public class Main {

    /**
     * Запускает Telegram-бота.
     *
     * @param args аргументы командной строки
     * @throws Exception если не удалось запустить бота
     */
    public static void main(String[] args) throws Exception {
        Dotenv dotenv = Dotenv.load();
        String token = dotenv.get("BOT_TOKEN");
        String username = dotenv.get("BOT_USERNAME");

        TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
        api.registerBot(new ProductivityTelegramBot(token, username));

        System.out.println("Бот запустился");
    }
}
