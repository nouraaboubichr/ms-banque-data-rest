package ma.rest.spring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import ma.rest.spring.repositories.CompteRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class ApiRestTest {
    private static ServletWebServerApplicationContext application;
    private static String base;
    private static final ObjectMapper mapper = new ObjectMapper();
    private static final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    @BeforeAll
    static void demarrer() {
        application = (ServletWebServerApplicationContext) SpringApplication.run(MsBanqueApplication.class,
                "--server.port=0",
                "--spring.datasource.url=jdbc:h2:mem:banque_test",
                "--spring.jpa.hibernate.ddl-auto=create-drop",
                "--spring.devtools.restart.enabled=false");
        base = "http://localhost:" + application.getWebServer().getPort() + "/api";
    }

    @AfterAll
    static void fermer() {
        if (application != null) application.close();
    }

    private HttpResponse<String> requete(String method, String path, String contentType, String body)
            throws Exception {
        var builder = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(20)).header("Accept", "application/hal+json");
        if (contentType != null) builder.header("Content-Type", contentType);
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode lire(String path) throws Exception {
        var r = requete("GET", path, null, null);
        assertEquals(200, r.statusCode(), r.body());
        return mapper.readTree(r.body());
    }

    @Test
    void listeEtIds() throws Exception {
        var data = lire("/comptes");
        assertEquals(3, data.path("page").path("totalElements").asInt());
        assertEquals(3, data.path("_embedded").path("comptes").size());
        assertEquals(1, data.path("_embedded").path("comptes").get(0).path("id").asLong());
        assertTrue(data.path("_embedded").path("comptes").get(0).path("_links").has("self"));
        assertEquals(2, lire("/clients").path("_embedded").path("clients").size());
    }

    @Test
    void projectionSolde() throws Exception {
        var data = lire("/comptes/1?projection=solde");
        assertTrue(data.path("solde").isNumber());
        assertFalse(data.has("type"));
        assertFalse(data.has("dateCreation"));
    }

    @Test
    void projectionMobile() throws Exception {
        var data = lire("/comptes/1?projection=mobile");
        assertTrue(data.path("solde").isNumber());
        assertEquals("EPARGNE", data.path("type").asText());
        assertFalse(data.has("dateCreation"));
    }

    @Test
    void paginationEtTri() throws Exception {
        var data = lire("/comptes?page=0&size=2&sort=solde,desc");
        var comptes = data.path("_embedded").path("comptes");
        assertEquals(2, comptes.size());
        assertEquals(2, data.path("page").path("totalPages").asInt());
        assertTrue(comptes.get(0).path("solde").asDouble() >= comptes.get(1).path("solde").asDouble());
    }

    @Test
    void relations() throws Exception {
        assertEquals(2, lire("/clients/1/comptes").path("_embedded").path("comptes").size());
        assertEquals("Amal", lire("/comptes/1/client").path("nom").asText());
    }

    @Test
    void projectionClient() throws Exception {
        var data = lire("/comptes/1/client?projection=clientDetails");
        assertEquals("Amal", data.path("nom").asText());
        assertEquals("amal@example.com", data.path("email").asText());
        assertFalse(data.has("id"), "La projection ne doit pas exposer l'id : " + data);
    }

    @Test
    void rechercheParType() throws Exception {
        var epargne = lire("/comptes/search/byType?t=EPARGNE").path("_embedded").path("comptes");
        assertEquals(2, epargne.size());
        for (JsonNode c : epargne) assertEquals("EPARGNE", c.path("type").asText());
        var courant = lire("/comptes/search/byType?t=COURANT").path("_embedded").path("comptes");
        assertEquals(1, courant.size());
        assertEquals("COURANT", courant.get(0).path("type").asText());
    }

    @Test
    void crudCompte() throws Exception {
        String nouveau = """
            {"solde":1500.0,"dateCreation":"2024-11-01","type":"COURANT","client":"%s/clients/1"}
            """.formatted(base);
        Long id = null;
        try {
            var post = requete("POST", "/comptes", "application/json", nouveau);
            assertEquals(201, post.statusCode(), post.body());
            assertTrue(post.headers().firstValue("Location").isPresent());
            id = mapper.readTree(post.body()).path("id").asLong();
            assertTrue(id > 3);
            assertEquals(1500.0, lire("/comptes/" + id).path("solde").asDouble());
            var patch = requete("PATCH", "/comptes/" + id, "application/merge-patch+json",
                    "{\"solde\":2000.0,\"type\":\"EPARGNE\"}");
            assertEquals(200, patch.statusCode(), patch.body());
            assertEquals(2000.0, mapper.readTree(patch.body()).path("solde").asDouble());
            var put = requete("PUT", "/comptes/" + id, "application/json", nouveau);
            assertEquals(200, put.statusCode(), put.body());
            assertEquals(1500.0, mapper.readTree(put.body()).path("solde").asDouble());
            var deleted = requete("DELETE", "/comptes/" + id, null, null);
            assertTrue(deleted.statusCode() == 200 || deleted.statusCode() == 204, deleted.body());
            assertEquals(404, requete("GET", "/comptes/" + id, null, null).statusCode());
        } finally {
            if (id != null && id > 3) {
                var repository = application.getBean(CompteRepository.class);
                if (repository.existsById(id)) repository.deleteById(id);
            }
        }
    }
}
