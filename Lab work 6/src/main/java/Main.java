import java.time.Duration;
import java.util.Scanner;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;

public class Main {

    private static final String BASE_URL = "http://localhost:8000/v1";
    private static final String API_KEY = "dummy";
    private static final String MODEL_NAME = "Qwen/Qwen2.5-1.5B-Instruct";

    public static void main(String[] args) {
        System.setProperty("java.net.useSystemProxies", "true");

        ChatModel model = OpenAiChatModel.builder()
                .baseUrl(BASE_URL)
                .apiKey(API_KEY)
                .modelName(MODEL_NAME)
                .timeout(Duration.ofMinutes(30))
                .temperature(0.0)
                .build();

        ChatMemory chatMemory = MessageWindowChatMemory.withMaxMessages(6);

        Agent agent = AiServices.builder(Agent.class)
                .chatModel(model)
                .chatMemory(chatMemory)
                .tools(new UrlTools())
                .maxToolCallingRoundTrips(10)
                .build();

        Scanner scanner = new Scanner(System.in, System.getProperty("stdout.encoding"));
        System.out.println("Задайте вопрос (exit - выход)");
        while (true) {
            System.out.print("\nВы: ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String question = scanner.nextLine().trim();
            if (question.equals("exit")) {
                break;
            }
            if (question.isEmpty()) {
                continue;
            }
            try {
                System.out.println("Модель: " + agent.chat(question).trim());
            } catch (Exception e) {
                System.out.println("Ошибка: " + e.getMessage());
            }
        }
    }
}
