package dev.ticketpool.inventory.client;

import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.InventoryProperties;
import java.net.http.HttpClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

public final class ClientConfigAccess {
  private ClientConfigAccess() {}

  public static CatalogClient create(String baseUrl, InventoryProperties properties) {
    HttpClient jdk = HttpClient.newBuilder().connectTimeout(properties.catalogTimeout()).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
    factory.setReadTimeout(properties.catalogTimeout());
    return new RestCatalogClient(RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build());
  }
}
