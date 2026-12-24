package course.source;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import course.http.ApiClient;
import course.model.Measurement;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.Map;

public class SteamSource implements Source {
    private static final URI STEAM_URL = URI.create(
            "https://api.steampowered.com/ISteamChartsService/GetGamesByConcurrentPlayers/v1/?format=json");
    private static final int DOTA_ID = 570;

    private final ApiClient client;
    private final ObjectMapper mapper;

    public SteamSource(ApiClient client, ObjectMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "steam";
    }

    @Override
    public Measurement fetch(Map<String, String> params) throws IOException, InterruptedException {
        String body = client.get(STEAM_URL);
        JsonNode games = mapper.readTree(body).path("response").path("ranks");
        for (JsonNode game : games) {
            if (game.path("appid").asInt() == DOTA_ID) {
                JsonNode players = game.path("concurrent_in_game");
                if (!players.isIntegralNumber() || players.longValue() < 0) {
                    throw new IOException("Player count is missing");
                }
                return new Measurement("steam", "Dota 2", players.doubleValue(), "players", Instant.now());
            }
        }
        throw new IOException("Dota 2 is missing from Steam charts");
    }
}
