package com.nexcore.nexcore.api;

import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestTemplate;

public class NexcoreApi {
    private final RestTemplate rt;
    private final String baseUrl;

    public NexcoreApi(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length()-1) : baseUrl;
        this.rt = create(20_000, 120_000);
    }

    private RestTemplate create(int connectMs, int readMs) {
        var f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(connectMs);
        f.setReadTimeout(readMs);

        var rt = new RestTemplate(f);
        // Let us inspect non-2xx ourselves
        rt.setErrorHandler(new ResponseErrorHandler() {
            @Override public boolean hasError(org.springframework.http.client.ClientHttpResponse r) { return false; }
            @Override public void handleError(org.springframework.http.client.ClientHttpResponse r) {}
        });
        return rt;
    }


    /** GET /v1/templates/zip */
    public byte[] getTemplatesZip() throws Exception {
        HttpHeaders h = new HttpHeaders();
        HttpEntity<Void> e = new HttpEntity<>(h);
        ResponseEntity<byte[]> r = rt.exchange(baseUrl + "/v1/templates/zip", HttpMethod.GET, e, byte[].class);
        if (!r.getStatusCode().is2xxSuccessful() || r.getBody() == null)
            throw new Exception("Templates zip failed: HTTP " + r.getStatusCodeValue());
        return r.getBody();
    }

    /** GET /v1/database (returns JSON) */
    public String getDatabasesJson() throws Exception {
        HttpHeaders h = new HttpHeaders();
        HttpEntity<Void> e = new HttpEntity<>(h);
        ResponseEntity<String> r = rt.exchange(baseUrl + "/v1/database", HttpMethod.GET, e, String.class);
        if (!r.getStatusCode().is2xxSuccessful())
            throw new Exception("Database list failed: HTTP " + r.getStatusCodeValue());
        return r.getBody() == null ? "[]" : r.getBody();
    }

    /** POST /v1/metadata with {"databaseId": "..."}; returns zip or gz bytes */
    public byte[] postMetadataZip(String databaseId) throws Exception {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        String payload = "{\"databaseId\":\"" + escape(databaseId) + "\"}";
        String finalUrl = baseUrl + "/v1/metadata/download/" + databaseId + "/zip";
        HttpEntity<String> e = new HttpEntity<>(payload, h);
        ResponseEntity<byte[]> r = rt.postForEntity(finalUrl, e, byte[].class);
        if (!r.getStatusCode().is2xxSuccessful() || r.getBody() == null)
            throw new Exception("Metadata zip failed (db=" + databaseId + "): HTTP " + r.getStatusCodeValue());
        return r.getBody();
    }

    private static String escape(String s) { return s == null ? "" : s.replace("\"", "\\\""); }
}