package com.nexcore.nexcore.config;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestTemplate;

import java.util.List;

public final class RestClientFactory {

    private RestClientFactory() {}

    public static RestTemplate create(int connectTimeoutMs, int readTimeoutMs, boolean suppressHttpErrors) {
        SimpleClientHttpRequestFactory rf = new SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(connectTimeoutMs);
        rf.setReadTimeout(readTimeoutMs);

        RestTemplate rt = new RestTemplate(rf);


        if (suppressHttpErrors) {
            // Let us inspect non-2xx responses instead of throwing exceptions
            rt.setErrorHandler(new ResponseErrorHandler() {
                @Override public boolean hasError(org.springframework.http.client.ClientHttpResponse r) { return false; }
                @Override public void handleError(org.springframework.http.client.ClientHttpResponse r) {}
            });
        }
        return rt;
    }

}
