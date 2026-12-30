package com.example.linkshort;

import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class LinkController {

    public record CreateLinkRequest(String url) {}
    public record LinkResponse(String code, String url) {}

    // Müvəqqəti yaddaş: tətbiq dayananda silinir
    private final Map<String, URI> links = new ConcurrentHashMap<>();

    @GetMapping("/hello")
    public String hello() {
        return "Salam!";
    }

    @PostMapping("/api/links")
    public ResponseEntity<LinkResponse> create(@RequestBody CreateLinkRequest request) {
        URI uri = parse(request.url());
        String code;
        do {
            code = UUID.randomUUID().toString().substring(0, 6);
        } while (links.putIfAbsent(code, uri) != null);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new LinkResponse(code, uri.toString()));
    }

    @GetMapping("/{code}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        URI uri = links.get(code);
        if (uri == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(uri).build();
    }

    // Yalnız http və https ünvanları qəbul edilir
    private URI parse(String url) {
        try {
            URI uri = URI.create(url);
            boolean web = "http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme());
            if (web && uri.getHost() != null) {
                return uri;
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            // aşağıda 400 qaytarılır
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "URL yanlışdır");
    }
}
