import io.github.cdimascio.dotenv.Dotenv;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;

/**
 * Отдельная точка запуска бота в Discord.
 * TelegramMain/Main остается без изменений.
 */
public class DiscordMain {

    public static void main(String[] args) throws InterruptedException {
        Dotenv dotenv = Dotenv.load();
        String token = dotenv.get("DISCORD_BOT_TOKEN");

        if (token == null || token.isBlank()) {
            throw new IllegalStateException(
                    "В .env не задан DISCORD_BOT_TOKEN");
        }

        JDA jda = JDABuilder.createDefault(token)
                .enableIntents(GatewayIntent.MESSAGE_CONTENT)
                .addEventListeners(new ProductivityDiscordBot())
                .build();

        jda.awaitReady();
        System.out.println("Discord-бот запущен.");
    }
}
