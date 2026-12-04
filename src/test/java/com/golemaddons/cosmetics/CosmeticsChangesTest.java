package com.golemaddons.cosmetics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CosmeticsChangesTest {
	@Test
	void readsTheFeedAndSkipsBadEntries() throws Exception {
		String json = """
				{"now": 1000, "changes": [
				  {"uuid": "069a79f444e94726a5befca90e38aaf5", "name": "&6Zach", "cape": null, "at": 900},
				  {"uuid": "11111111222233334444555555555555", "name": null, "cape": null, "at": 950},
				  {"uuid": "nope", "name": "&aX", "at": 960},
				  {"uuid": "11111111222233334444555555555556", "name": "&aX"},
				  "junk"
				]}""";
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/v1/changes", ex -> {
			byte[] body = json.getBytes(StandardCharsets.UTF_8);
			ex.getResponseHeaders().add("Content-Type", "application/json");
			ex.sendResponseHeaders(200, body.length);
			ex.getResponseBody().write(body);
			ex.close();
		});
		server.start();
		try {
			CosmeticsApi api = new CosmeticsApi(HttpClient.newHttpClient(), URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/"), "test");
			List<CosmeticsApi.Change> changes = api.changes();
			assertEquals(2, changes.size());
			assertEquals(UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5"), changes.get(0).uuid());
			assertEquals("&6Zach", changes.get(0).profile().name());
			assertEquals(900, changes.get(0).at());
			assertNull(changes.get(1).profile(), "a removed profile");
		} finally {
			server.stop(0);
		}
	}
}
