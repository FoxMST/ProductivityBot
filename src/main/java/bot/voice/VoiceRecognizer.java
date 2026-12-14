package bot.voice;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Клиент API распознавания речи Groq.
 * Принимает голосовое сообщение в формате OGG/Opus
 * и возвращает распознанный русский текст.
 */
public class VoiceRecognizer {

    /**
     * Адрес API транскрибации Groq.
     */
    private static final String URL =
            "https://api.groq.com/openai/v1/audio/transcriptions";
    /**
     * Модель распознавания по умолчанию (быстрая версия Whisper large v3).
     */
    private static final String DEFAULT_MODEL = "whisper-large-v3-turbo";
    /**
     * Язык распознавания.
     */
    private static final String LANGUAGE = "ru";
    /**
     * Максимальный размер аудио (бесплатный тариф — 25 МБ).
     */
    private static final int MAX_AUDIO_BYTES = 25 * 1024 * 1024;

    /**
     * API-ключ Groq.
     */
    private final String apiKey;
    /**
     * Название модели распознавания.
     */
    private final String model;
    /**
     * HTTP-клиент, через который выполняются запросы.
     */
    private final HttpClient client;
    /**
     * Шаблон поиска текстового поля text в JSON-ответе:
     * в группе 1 лежит строка вместе с экранированными символами.
     */
    private final Pattern resultPattern;

    /**
     * Создает клиент для API Groq с моделью по умолчанию.
     *
     * @param apiKey API-ключ Groq, не пустой
     * @throws IllegalArgumentException если ключ пустой
     */
    public VoiceRecognizer(String apiKey) {
        this(apiKey, DEFAULT_MODEL);
    }

    /**
     * Создает клиент для API Groq с указанной моделью.
     *
     * @param apiKey API-ключ Groq, не пустой
     * @param model  название модели; если пустое — модель по умолчанию
     * @throws IllegalArgumentException если ключ пустой
     */
    public VoiceRecognizer(String apiKey, String model) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("Не задан API-ключ распознавания речи");
        }
        this.apiKey = apiKey;
        this.model = model == null || model.isBlank()
                ? DEFAULT_MODEL
                : model;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.resultPattern = Pattern.compile(
                "\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\u[0-9a-fA-F]{4}|\\\\[^u])*)\"");
    }

    /**
     * Распознает речь из голосового сообщения.
     *
     * @param audio аудио в формате OGG/Opus, не пустое, не больше 25 МБ
     * @return распознанный текст без пробелов по краям; пустая строка,
     * если в записи не нашлось речи
     * @throws IllegalArgumentException если аудио пустое или слишком большое
     * @throws IOException              если не удалось связаться с API, API вернул
     *                                  ошибку или ответ нельзя разобрать
     */
    public String recognize(byte[] audio) throws IOException {
        if (audio == null || audio.length == 0) {
            throw new IllegalArgumentException("Голосовое сообщение пустое");
        }
        if (audio.length > MAX_AUDIO_BYTES) {
            throw new IllegalArgumentException(
                    "Голосовое сообщение больше 25 МБ: " + audio.length + " байт");
        }

        String boundary = "----Boundary"
                + UUID.randomUUID().toString().replace("-", "");
        HttpRequest request = HttpRequest.newBuilder(URI.create(URL))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(
                        buildBody(audio, boundary)))
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Запрос к API распознавания речи прерван", e);
        }
        if (response.statusCode() != 200) {
            throw new IOException("API распознавания речи вернул код "
                    + response.statusCode() + ": " + response.body());
        }
        return parseResult(response.body());
    }

    /**
     * Собирает тело multipart/form-data: модель, язык, формат ответа и файл.
     *
     * @param audio    содержимое записи
     * @param boundary разделитель частей
     * @return тело запроса в виде байтов
     * @throws IOException если не удалось записать данные
     */
    private byte[] buildBody(byte[] audio, String boundary) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        writeField(body, boundary, "model", model);
        writeField(body, boundary, "language", LANGUAGE);
        writeField(body, boundary, "response_format", "json");
        writeField(body, boundary, "temperature", "0");

        write(body, "--" + boundary + "\r\n");
        write(body, "Content-Disposition: form-data; name=\"file\"; "
                + "filename=\"voice.ogg\"\r\n");
        write(body, "Content-Type: audio/ogg\r\n\r\n");
        body.write(audio);
        write(body, "\r\n--" + boundary + "--\r\n");
        return body.toByteArray();
    }

    /**
     * Записывает в тело запроса одно текстовое поле формы.
     */
    private void writeField(ByteArrayOutputStream body, String boundary,
                            String name, String value) throws IOException {
        write(body, "--" + boundary + "\r\n");
        write(body, "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n");
        write(body, value + "\r\n");
    }

    /**
     * Записывает строку в тело запроса в кодировке UTF-8.
     */
    private void write(ByteArrayOutputStream body, String text) throws IOException {
        body.write(text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Достает распознанный текст из JSON-ответа вида {"text": "текст"}.
     *
     * @param json тело ответа API
     * @return текст без пробелов по краям
     * @throws IOException если в ответе нет поля text
     */
    private String parseResult(String json) throws IOException {
        Matcher matcher = resultPattern.matcher(json);
        if (!matcher.find()) {
            throw new IOException("В ответе API нет поля text: " + json);
        }
        return unescape(matcher.group(1)).trim();
    }

    /**
     * Заменяет JSON-экранирование (перенос строки, кавычки, косая черта,
     * юникод-коды символов и т.п.) обычными символами.
     *
     * @param raw строка из JSON с экранированием; после обратной косой черты
     *            всегда стоит допустимый символ (это гарантирует шаблон поиска)
     * @return строка без экранирования
     */
    private String unescape(String raw) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char symbol = raw.charAt(i);
            if (symbol != '\\') {
                text.append(symbol);
                continue;
            }
            i++;
            char escaped = raw.charAt(i);
            switch (escaped) {
                case 'n':
                    text.append('\n');
                    break;
                case 'r':
                    text.append('\r');
                    break;
                case 't':
                    text.append('\t');
                    break;
                case 'b':
                    text.append('\b');
                    break;
                case 'f':
                    text.append('\f');
                    break;
                case 'u':
                    text.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16));
                    i += 4;
                    break;
                default:
                    text.append(escaped);
                    break;
            }
        }
        return text.toString();
    }
}
