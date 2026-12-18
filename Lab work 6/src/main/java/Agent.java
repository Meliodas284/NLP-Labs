import dev.langchain4j.service.SystemMessage;

public interface Agent {

    @SystemMessage("You are a smart assistant. You can read web pages with the fetchURL tool. Answer in Russian.")
    String chat(String userMessage);
}
