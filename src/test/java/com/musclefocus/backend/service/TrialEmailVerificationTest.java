package com.musclefocus.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.net.*;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

class TrialEmailVerificationTest {
    @Test
    void codeRequiresSuccessfulDeliveryAndBelongsToOneAddressAndOneRegistration() throws Exception {
        var mapper = new ObjectMapper();
        var captured = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            captured.set(mapper.readTree(exchange.getRequestBody()).path("code").asText());
            byte[] result = "{\"ok\":true}".getBytes();
            exchange.sendResponseHeaders(200, result.length);
            try (var stream = exchange.getResponseBody()) { stream.write(result); }
        });
        server.start();
        try {
            var service = new TrialEmailVerification(mapper, "http://127.0.0.1:" + server.getAddress().getPort(), "fixture");
            String email = "client@example.test";
            assertThrows(ResponseStatusException.class, () -> service.send("invalid"));
            assertFalse(service.consume(email, null));
            service.send(email.toUpperCase(java.util.Locale.ROOT));
            assertTrue(captured.get().matches("[0-9]{8}"));
            assertThrows(ResponseStatusException.class, () -> service.send(email));
            assertFalse(service.consume("other@example.test", captured.get()));
            assertFalse(service.consume(email, "wrong"));
            assertTrue(service.consume(email, captured.get()));
            assertFalse(service.consume(email, captured.get()));
            var offline = new TrialEmailVerification(mapper, "", "");
            assertThrows(ResponseStatusException.class, () -> offline.send(email));
            assertFalse(offline.consume(email, captured.get()));
        } finally { server.stop(0); }
    }
}
