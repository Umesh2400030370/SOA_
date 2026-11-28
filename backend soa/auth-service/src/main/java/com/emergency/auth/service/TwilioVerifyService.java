package com.emergency.auth.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

@Service
public class TwilioVerifyService {

    @Value("${SMS_PROVIDER_ENABLED:false}")
    private boolean enabled;

    @Value("${TWILIO_ACCOUNT_SID:}")
    private String accountSid;

    @Value("${TWILIO_AUTH_TOKEN:}")
    private String authToken;

    @Value("${TWILIO_VERIFY_SERVICE_SID:}")
    private String serviceSid;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    public void sendOtp(String phone) {
        JsonNode result = post(
                "/Verifications",
                "To=" + encode(phone) + "&Channel=sms"
        );

        if (!"pending".equals(result.path("status").asText())) {
            throw new IllegalStateException(
                    "SMS verification could not be started");
        }
    }

    public boolean verifyOtp(String phone, String code) {
        JsonNode result = post(
                "/VerificationCheck",
                "To=" + encode(phone) + "&Code=" + encode(code)
        );

        return "approved".equals(result.path("status").asText())
                && result.path("valid").asBoolean(false);
    }

    private String encode(String value) {
        return URLEncoder.encode(
                value, StandardCharsets.UTF_8);
    }

    private JsonNode post(String endpoint, String body) {

        if (!enabled) {
            throw new IllegalStateException(
                    "SMS verification is disabled");
        }

        if (!accountSid.matches("^AC[0-9a-fA-F]{32}$")
                || !serviceSid.matches("^VA[0-9a-fA-F]{32}$")
                || authToken.isBlank()) {

            throw new IllegalStateException(
                    "SMS provider is not configured");
        }

        String credentials = Base64.getEncoder()
                .encodeToString(
                    (accountSid + ":" + authToken)
                    .getBytes(StandardCharsets.UTF_8));

        String url = "https://verify.twilio.com/v2/Services/"
                + serviceSid + endpoint;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type",
                        "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 404
                    && "/VerificationCheck".equals(endpoint)) {
                throw new IllegalArgumentException(
                        "SMS verification expired or unavailable. Request another code");
            }

            if (response.statusCode() == 429) {
                throw new IllegalArgumentException(
                        "Too many SMS requests. Please try again later");
            }

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "SMS provider returned HTTP "
                        + response.statusCode());
            }

            return mapper.readTree(response.body());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "SMS request interrupted");

        } catch (java.io.IOException e) {
            throw new IllegalStateException(
                    "SMS provider connection failed");
        }
    }
}