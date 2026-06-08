package friends.chatListener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

public class AuthFlow {

    private final ChatListener plugin;
    private static String clientId = null;
    private static String clientSecret = null;
    private static String playerState = null;
    private static String botState = null;

    public AuthFlow(ChatListener chatListener) {
        this.plugin = chatListener;

        clientId = plugin.getConfig().getString("twitch_client_id");

        if(clientId == null || clientId.isEmpty()) {
            Bukkit.broadcast(Component.text("No Twitch client ID provided in config."));
        }

        clientSecret = plugin.getConfig().getString("twitch_client_secret");

        if(clientSecret == null || clientSecret.isEmpty()) {
            Bukkit.broadcast(Component.text("No client secret provided in config."));
        }
    }

    public static String getClientId(){
        return clientId;
    }

    public static String generateUserAuthCode(){

        playerState = UUID.randomUUID().toString();

        return "https://id.twitch.tv/oauth2/authorize" +
            "?response_type=code" +
            "&client_id=" + clientId +
            "&redirect_uri=http://localhost:3000/authorize" +
            "&scope=user%3Aread%3Achat+user%3Awrite%3Achat+channel%3Abot" +
            "&state=" + playerState;
    }

    public static String generateBotAuthCode(){
        botState = UUID.randomUUID().toString();

        return "https://id.twitch.tv/oauth2/authorize" +
                "?response_type=code" +
                "&client_id=" + clientId +
                "&redirect_uri=http://localhost:3000/authorize" +
                "&scope=user%3Aread%3Achat+user%3Awrite%3Achat+chat%3Aread+chat%3Aedit+user%3Abot" +
                "&state=" + botState;
    }

    public static String getPlayerState(){
        return playerState;
    }

    public static String getBotState(){
        return botState;
    }

    public static String getUserToken(String code){
        try {
            String body = "client_id=" + clientId +
                    "&client_secret=" + clientSecret +
                    "&code=" + code +
                    "&grant_type=authorization_code" +
                    "&redirect_uri=http://localhost:3000/authorize";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://id.twitch.tv/oauth2/token"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            try (HttpClient client = HttpClient.newHttpClient()) {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                ObjectMapper mapper = new ObjectMapper();
                JsonNode json = mapper.readTree(response.body());
                return json.get("access_token").asText();
            }
        } catch (Exception ex) {
            System.out.println(ex.getMessage());
            return null;
        }
    }

    public static String getApplicationToken(){
        try {
            String body = "client_id=" + clientId +
                    "&client_secret=" + clientSecret +
                    "&grant_type=client_credentials";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://id.twitch.tv/oauth2/token"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            try (HttpClient client = HttpClient.newHttpClient()) {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                ObjectMapper mapper = new ObjectMapper();
                JsonNode json = mapper.readTree(response.body());
                return json.get("access_token").asText();
            }
        } catch (Exception ex) {
            System.out.println(ex.getMessage());
            return null;
        }
    }

    public static String getUserId(String username, String token){
        try {

            String url = "https://api.twitch.tv/helix/users?login=" + username;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Authorization", "Bearer " + token)
                    .header("Client-Id", clientId)
                    .GET()
                    .build();

            try (HttpClient client = HttpClient.newHttpClient()) {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                ObjectMapper mapper = new ObjectMapper();
                JsonNode json = mapper.readTree(response.body());
                JsonNode data = json.get("data");

                if (data == null || data.isEmpty()) {
                    System.out.println("User not found: " + username);
                    return null;
                }

                return data.get(0).get("id").asText();
            }
        } catch (Exception ex) {
            System.out.println(ex.getMessage());
            return null;
        }
    }
}
