package bot;

import bot.voice.VoiceRecognizer;
import io.github.cdimascio.dotenv.Dotenv;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

/**
 * Точка входа в приложение.
 * Запускает бота продуктивности: читает конфигурацию
 * и регистрирует бота в Telegram.
 */
public class Main {

    /**
     * Читает имя и токен из файла .env, запускает бота.
     */
    public static void main(String[] args) throws Exception {
        Dotenv dotenv = Dotenv.load();
        String token = dotenv.get("BOT_TOKEN");
        String username = dotenv.get("BOT_USERNAME");
        String groqKey = dotenv.get("GROQ_API_KEY", "");
        String groqModel = dotenv.get("GROQ_MODEL", "");

        VoiceRecognizer recognizer = null;
        if (!groqKey.isBlank()) {
            recognizer = new VoiceRecognizer(groqKey, groqModel);
        }

        TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
        api.registerBot(new ProductivityTelegramBot(token, username, recognizer));

        System.out.println("Бот запустился");
    }
}
