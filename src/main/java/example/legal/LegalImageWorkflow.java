package example.legal;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Queue;

public class LegalImageWorkflow {
  record Matter(String matterId, String imageId, LocalDate deadline, String status) {
    Matter queued() { return new Matter(matterId, imageId, deadline, "QUEUED"); }
    Matter delivered() { return new Matter(matterId, imageId, deadline, "DELIVERED"); }
  }

  static final class InfraiClient {
    private final String key;
    private final HttpClient http = HttpClient.newHttpClient();
    InfraiClient(String key) { this.key = key; }

    String resize(Matter matter) throws IOException, InterruptedException {
      String body = "{\"image\":\"" + matter.imageId() + "\",\"width\":1600,\"height\":2200,\"fit\":\"contain\",\"enlarge\":false,\"format\":\"jpeg\",\"store\":true}";
      return send("POST", "https://api.infrai.cc/v1/image/resize", body);
    }

    String publish(Matter matter) throws IOException, InterruptedException {
      String payload = "{\"matterId\":\"" + matter.matterId() + "\",\"imageId\":\"" + matter.imageId() + "\"}";
      return send("POST", "https://api.infrai.cc/v1/queue/publish", "{\"queue\":\"legal-image-backlog\",\"payload\":" + quote(payload) + "}");
    }

    private String send(String method, String url, String body) throws IOException, InterruptedException {
      HttpRequest request = HttpRequest.newBuilder(URI.create(url)).header("Authorization", "Bearer " + key)
          .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body)).build();
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      String envelope = response.body();
      if (!envelope.contains("\"ok\":true")) throw new IOException("Infrai response error: " + envelope);
      if (response.statusCode() == 429) throw new IOException("Retry-After: " + response.headers().firstValue("Retry-After").orElse("1"));
      if (response.statusCode() >= 500) throw new IOException("Infrai transport status " + response.statusCode());
      return envelope;
    }

    private static String quote(String value) { return "\"" + Base64.getEncoder().encodeToString(value.getBytes()) + "\""; }
  }

  static final class QueueWorker {
    private final Queue<Matter> backlog = new ArrayDeque<>();
    void enqueue(Matter matter) { backlog.add(matter.queued()); }
    Matter process(InfraiClient client) throws IOException, InterruptedException {
      Matter matter = backlog.remove();
      client.resize(matter);
      return matter.delivered();
    }
    int size() { return backlog.size(); }
  }

  public static void main(String[] args) throws Exception {
    String key = System.getenv("INFRAI_API_KEY");
    if (key == null || key.isBlank()) throw new IllegalStateException("Set INFRAI_API_KEY");
    Matter intake = new Matter("MAT-104", "img-signed-104", LocalDate.of(2026, 11, 7), "INTAKE");
    InfraiClient client = new InfraiClient(key);
    client.publish(intake);
    QueueWorker worker = new QueueWorker(); worker.enqueue(intake);
    Matter delivered = worker.process(client);
    System.out.println(delivered.status() + " matter=" + delivered.matterId() + " deadline-follow-up=" + delivered.deadline());
  }
}
