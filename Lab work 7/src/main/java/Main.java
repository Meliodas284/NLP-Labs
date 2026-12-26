import java.time.Duration;
import java.util.Map;
import java.util.Scanner;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;

public class Main {

    private static final String BASE_URL = "https://api.deepseek.com";
    private static final String MODEL_NAME = "deepseek-flash";

    public static void main(String[] args) {
        System.setProperty("java.net.useSystemProxies", "true");

        String apiKey = System.getenv("DEEPSEEK_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            System.out.println("Не задана переменная DEEPSEEK_API_KEY");
            return;
        }

        ChatModel strictModel = createModel(apiKey, 0.0);
        ChatModel livelyModel = createModel(apiKey, 1.0);

        Pipeline pipeline = new Pipeline(
                AiServices.create(ClaimExtractor.class, strictModel),
                AiServices.create(Critic.class, strictModel),
                AiServices.create(Debater.class, livelyModel));

        Scanner scanner = new Scanner(System.in, System.getProperty("stdout.encoding"));
        System.out.println("Расскажи, чем хорош Linux (exit - выход)");
        while (true) {
            System.out.print("\nВы: ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String message = scanner.nextLine().trim();
            if (message.equals("exit")) {
                break;
            }
            if (message.isEmpty()) {
                continue;
            }
            try {
                System.out.println("Бот: " + pipeline.run(message));
            } catch (Exception e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
    }

    private static ChatModel createModel(String apiKey, double temperature) {
        return OpenAiChatModel.builder()
                .baseUrl(BASE_URL)
                .apiKey(apiKey)
                .modelName(MODEL_NAME)
                .temperature(temperature)
                .maxTokens(1000)
                .timeout(Duration.ofSeconds(60))
                .customParameters(Map.of("thinking", Map.of("type", "disabled")))
                .build();
    }
}
