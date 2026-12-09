package tools;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * The one place that talks to the ElevenLabs API (used by MakeSounds). The key comes from the ELEVENLABS_API_KEY environment variable
 * and is never printed or written anywhere.
 *
 * ENCAPSULATION: the key and the HTTP client are private; callers only ask creditsLeft() and sound(...).
 * ABSTRACTION: sound(...) says "a sound for this text, this long"; how the request is built and sent stays in here.
 */
final class ElevenLabs {
    private static final String FORMAT = "wav_22050";                 // a WAV says its own rate in its header (44.1 kHz needs the Pro plan)
    private static final String API = "https://api.elevenlabs.io/v1/";
    private static final String MODEL = "eleven_text_to_sound_v3";
    private static final int WAITS = 8;                               // how many times a "too many requests" is waited out (about 10 minutes in all)

    private final String key;
    private final HttpClient http = HttpClient.newHttpClient();

    ElevenLabs(String key) { this.key = key; }

    /** Credits still free this month (the API counts them as "characters"). */
    int creditsLeft() throws IOException, InterruptedException {
        HttpRequest req = request("user/subscription").GET().build();
        Map<String, Object> sub = Json.obj(Json.parse(text(send(req))));
        return Json.num(sub.get("character_limit")) - Json.num(sub.get("character_count"));
    }

    /** The bytes of a .wav file. A set length keeps the cost per second (no length costs a flat 100 credits). */
    byte[] sound(String prompt, double seconds, boolean loop) throws IOException, InterruptedException {
        String body = "{\"text\":\"" + prompt.replace("\\", "\\\\").replace("\"", "\\\"") + "\",\"duration_seconds\":" + seconds
                + ",\"loop\":" + loop + ",\"prompt_influence\":0.5,\"model_id\":\"" + MODEL + "\"}";
        HttpRequest req = request("sound-generation?output_format=" + FORMAT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return send(req);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(API + path)).header("xi-api-key", key);
    }

    /**
     * Sends a request. "Too many requests" (429) is not charged, so it is simply asked again after a wait that doubles each time
     * (or the wait the server names), up to WAITS times; any other error stops the run.
     */
    private byte[] send(HttpRequest req) throws IOException, InterruptedException {
        long waitSeconds = 10;
        for (int tries = 0; ; tries++) {
            HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (res.statusCode() == 200) return res.body();
            if (res.statusCode() != 429 || tries == WAITS) throw new IOException("ElevenLabs answered " + res.statusCode() + ": " + text(res.body()));
            String retry = res.headers().firstValue("retry-after").orElse(null);
            long wait = retry == null ? waitSeconds : seconds(retry);
            System.out.println("  ElevenLabs asks to slow down: waiting " + wait + " s");
            Thread.sleep(wait * 1000);
            waitSeconds = Math.min(waitSeconds * 2, 120);
        }
    }

    private static long seconds(String header) {
        try { return Math.max(1, Long.parseLong(header.trim())); } catch (NumberFormatException e) { return 10; }
    }

    private static String text(byte[] b) { return new String(b, StandardCharsets.UTF_8); }
}
