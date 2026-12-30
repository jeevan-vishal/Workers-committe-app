package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.entity.Member;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.*;

class BrevoEmailServiceTest {

    private static class FakeHttpClient extends HttpClient {
        HttpRequest captured;
        String capturedBody;
        int status = 201;

        @Override
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler) {
            this.captured = request;
            try {
                var publisher = request.bodyPublisher().orElseThrow();
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                publisher.subscribe(new java.util.concurrent.Flow.Subscriber<>() {
                    @Override public void onSubscribe(java.util.concurrent.Flow.Subscription s) { s.request(Long.MAX_VALUE); }
                    @Override public void onNext(java.nio.ByteBuffer item) { byte[] b = new byte[item.remaining()]; item.get(b); out.writeBytes(b); }
                    @Override public void onError(Throwable throwable) {}
                    @Override public void onComplete() {}
                });
                this.capturedBody = out.toString(java.nio.charset.StandardCharsets.UTF_8);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            @SuppressWarnings("unchecked")
            T body = (T) "{\"messageId\":\"<test@brevo>\"}";
            HttpResponse<T> resp = new HttpResponse<>() {
                @Override public int statusCode() { return status; }
                @Override public HttpRequest request() { return request; }
                @Override public Optional<HttpResponse<T>> previousResponse() { return Optional.empty(); }
                @Override public java.net.http.HttpHeaders headers() { return java.net.http.HttpHeaders.of(java.util.Map.of(), (a, b) -> true); }
                @Override public T body() { return body; }
                @Override public Optional<javax.net.ssl.SSLSession> sslSession() { return Optional.empty(); }
                @Override public java.net.URI uri() { return request.uri(); }
                @Override public java.net.http.HttpClient.Version version() { return Version.HTTP_1_1; }
            };
            return resp;
        }

        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler) { throw new UnsupportedOperationException(); }
        @Override public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler, HttpResponse.PushPromiseHandler<T> pushPromiseHandler) { throw new UnsupportedOperationException(); }
        @Override public Optional<CookieHandler> cookieHandler() { return Optional.empty(); }
        @Override public Optional<Duration> connectTimeout() { return Optional.empty(); }
        @Override public Redirect followRedirects() { return Redirect.NEVER; }
        @Override public Optional<ProxySelector> proxy() { return Optional.empty(); }
        @Override public SSLContext sslContext() { return null; }
        @Override public SSLParameters sslParameters() { return null; }
        @Override public Optional<Authenticator> authenticator() { return Optional.empty(); }
        @Override public Version version() { return Version.HTTP_1_1; }
        @Override public Optional<Executor> executor() { return Optional.empty(); }
    }

    @Test
    void brevoUsesWorkersCommitteeSenderAndRestApi() throws Exception {
        FakeHttpClient fakeClient = new FakeHttpClient();
        EmailService service = new EmailService(new JavaMailSenderImpl());
        setField(service, "fromEmail", "jeevanvishal2006gd@gmail.com");
        setField(service, "fromName", "Workers Committee");
        setField(service, "brevoApiKey", "test-brevo-key");
        setField(service, "httpClient", fakeClient);

        Member member = Member.builder()
                .employeeId("EMP200")
                .fullName("Member One")
                .email("member@example.com")
                .passwordHash("x")
                .build();

        service.sendWelcomeEmail(member);
        assertEquals("https://api.brevo.com/v3/smtp/email", fakeClient.captured.uri().toString());
        assertEquals("test-brevo-key", fakeClient.captured.headers().firstValue("api-key").orElse(null));

        assertTrue(fakeClient.capturedBody.contains("\"name\":\"Workers Committee\""));
        assertTrue(fakeClient.capturedBody.contains("\"email\":\"jeevanvishal2006gd@gmail.com\""));
        assertTrue(fakeClient.capturedBody.contains("\"email\":\"member@example.com\""));
        assertTrue(fakeClient.capturedBody.contains("\"subject\":\"Welcome to Workers Committee\""));
        assertFalse(fakeClient.capturedBody.toLowerCase().contains("supabase"));

        service.sendPasswordResetCode(member, "654321");
        assertTrue(fakeClient.capturedBody.contains("\"name\":\"Workers Committee\""));
        assertTrue(fakeClient.capturedBody.contains("654321"));

        service.sendBirthdayWish(member);
        assertTrue(fakeClient.capturedBody.contains("\"subject\":\"Happy Birthday from Workers Committee\""));

        fakeClient.status = 401;
        assertThrows(IllegalStateException.class, () -> service.sendPasswordResetCode(member, "654321"));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
