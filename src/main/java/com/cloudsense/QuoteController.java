package com.cloudsense;

import java.time.Duration;
import java.nio.charset.StandardCharsets;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
class QuoteController {
    record Order(@Min(1) @Max(100) int quantity) {}
    record Quote(long totalPaise, String currency) {}

    private final RestClient checkout;

    QuoteController(@Value("${CHECKOUT_URL}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(60));
        checkout = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @PostMapping("/api/quote")
    Quote quote(@Valid @RequestBody Order order) {
        try {
            // The WSGI server needs a known Content-Length rather than chunked input.
            byte[] payload = ("{\"quantity\":" + order.quantity() + "}").getBytes(StandardCharsets.UTF_8);
            return checkout.post().uri("/quote")
                    .contentType(MediaType.APPLICATION_JSON).contentLength(payload.length).body(payload)
                    .retrieve().body(Quote.class);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Checkout unavailable", e);
        }
    }
}
