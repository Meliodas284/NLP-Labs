import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Wikipedia {

    private static final int MAX_ARTICLES = 3;
    private static final int MAX_CHARS = 30000;
    private static final int MAX_ATTEMPTS = 3;
    private static final int MAX_WAIT_SECONDS = 60;
    private static final Pattern LINK =
            Pattern.compile("https?://([a-z-]+)\\.(?:m\\.)?wikipedia\\.org/wiki/([^\\s?#<>\"]+)");

    private final HttpClient client = HttpClient.newBuilder()
            .proxy(ProxySelector.getDefault())
            .build();
    private final ObjectMapper mapper = new ObjectMapper();

    public String findLink(String message) {
        Matcher matcher = LINK.matcher(message);
        return matcher.find() ? matcher.group().replaceAll("[.,;:!]+$", "") : null;
    }

    public Article readLink(String link) throws IOException, InterruptedException {
        Matcher matcher = LINK.matcher(link);
        matcher.find();
        String title = URLDecoder.decode(matcher.group(2).replace("+", "%2B"), StandardCharsets.UTF_8);
        List<Article> articles = request(matcher.group(1), "&redirects=1&titles=" + encode(title));
        return articles.isEmpty() ? null : articles.get(0);
    }

    public List<Article> search(String lang, String query) throws IOException, InterruptedException {
        return request(lang, "&generator=search&gsrlimit=" + MAX_ARTICLES + "&gsrsearch=" + encode(query));
    }

    private List<Article> request(String lang, String params) throws IOException, InterruptedException {
        String site = "https://" + lang + ".wikipedia.org";
        HttpRequest request = HttpRequest.newBuilder(URI.create(site + "/w/api.php?action=query&format=json"
                        + "&formatversion=2&prop=revisions&rvprop=content&rvslots=main" + params))
                .header("User-Agent", "nlp-lab7 (educational project)")
                .timeout(Duration.ofSeconds(30))
                .build();
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                JsonNode json = mapper.readTree(response.body());
                if (!json.has("error")) {
                    return parse(site, json.path("query").path("pages"));
                }
            }
            long seconds = Math.min(response.headers().firstValueAsLong("Retry-After").orElse(5), MAX_WAIT_SECONDS);
            Thread.sleep(seconds * 1000);
        }
        throw new IOException("Википедия не отвечает, попробуй позже");
    }

    private List<Article> parse(String site, JsonNode pages) {
        List<Article> articles = new ArrayList<>();
        for (JsonNode page : pages) {
            String title = page.path("title").asText();
            String text = page.path("revisions").path(0).path("slots").path("main").path("content").asText("");
            if (!text.isBlank()) {
                articles.add(new Article(title, site + "/wiki/" + title.replace(' ', '_').replace("?", "%3F"),
                        text.length() > MAX_CHARS ? text.substring(0, MAX_CHARS) : text));
            }
        }
        return articles;
    }

    private String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
