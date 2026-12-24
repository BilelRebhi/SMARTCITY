package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.entity.PushSubscription;
import com.smartcity.urbanincident.repository.PushSubscriptionRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.*;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

/**
 * Web Push sender (VAPID, RFC 8292 + aes128gcm payload encryption RFC 8291).
 * Keys come from configuration (push.vapid.*); when absent an ephemeral
 * key pair is generated at startup (fine for a demo, keys are then only valid
 * for this run). Sending never breaks the calling workflow: failures are logged.
 *
 * iPhone note: iOS Safari supports Web Push only for PWA-installed apps
 * (Add to Home Screen, iOS 16.4+) served over HTTPS.
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class PushService {

    private final PushSubscriptionRepository subscriptionRepository;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${push.vapid.subject:mailto:admin@smartcity.tn}")
    private String subject;

    @Value("${push.vapid.public-key:}")
    private String configuredPublicKey;

    @Value("${push.vapid.private-key:}")
    private String configuredPrivateKey;

    @Value("${push.frontend-base-url:http://localhost:4200}")
    private String frontendBaseUrl;

    private PrivateKey vapidPrivateKey;
    private byte[] vapidPublicKeyBytes; // uncompressed point 0x04||X||Y

    @PostConstruct
    void initKeys() {
        try {
            if (configuredPublicKey != null && !configuredPublicKey.isBlank()
                    && configuredPrivateKey != null && !configuredPrivateKey.isBlank()) {
                vapidPublicKeyBytes = base64UrlDecode(configuredPublicKey);
                vapidPrivateKey = loadEcPrivateKey(base64UrlDecode(configuredPrivateKey));
                log.info("Web Push: using configured VAPID keys.");
            } else {
                KeyPairGenerator gen = KeyPairGenerator.getInstance("EC");
                gen.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
                KeyPair kp = gen.generateKeyPair();
                vapidPrivateKey = kp.getPrivate();
                vapidPublicKeyBytes = toUncompressedPoint((ECPublicKey) kp.getPublic());
                log.warn("Web Push: no VAPID keys configured (push.vapid.*) — ephemeral keys generated for this run.");
            }
        } catch (Exception ex) {
            log.error("Web Push: could not initialise VAPID keys: {}", ex.getMessage());
        }
    }

    public String getPublicKeyBase64Url() {
        return vapidPublicKeyBytes == null ? "" : base64UrlEncode(vapidPublicKeyBytes);
    }

    public boolean isConfigured() {
        return vapidPrivateKey != null && vapidPublicKeyBytes != null;
    }

    public PushSubscription subscribe(String endpoint, String p256dh, String auth,
                                      String recipientType, Long recipientId, String userAgent) {
        PushSubscription sub = subscriptionRepository.findByEndpoint(endpoint).orElseGet(PushSubscription::new);
        sub.setEndpoint(endpoint);
        sub.setP256dh(p256dh);
        sub.setAuth(auth);
        sub.setRecipientType(recipientType);
        sub.setRecipientId(recipientId == null ? 0L : recipientId);
        sub.setUserAgent(userAgent);
        return subscriptionRepository.save(sub);
    }

    public void unsubscribe(String endpoint) {
        subscriptionRepository.findByEndpoint(endpoint).ifPresent(subscriptionRepository::delete);
    }

    public long countSubscriptions() {
        return subscriptionRepository.count();
    }

    public List<PushSubscription> findSubscriptions(String recipientType, Long recipientId) {
        if ("ADMIN".equals(recipientType)) {
            return subscriptionRepository.findByRecipientType("ADMIN");
        }
        return subscriptionRepository.findByRecipientTypeAndRecipientId(
                recipientType, recipientId == null ? 0L : recipientId);
    }

    // ------------------------------------------------------------------ sending

    public void sendToCitizen(Long citizenId, String title, String body, Long incidentId) {
        sendTo("CITIZEN", citizenId, title, body, incidentId);
    }

    public void sendToTechnician(Long technicianId, String title, String body, Long incidentId) {
        sendTo("TECHNICIAN", technicianId, title, body, incidentId);
    }

    public void sendToAdmins(String title, String body, Long incidentId) {
        sendTo("ADMIN", 0L, title, body, incidentId);
    }

    public void sendTo(String recipientType, Long recipientId, String title, String body, Long incidentId) {
        if (!isConfigured()) {
            log.warn("Web Push skipped for {}#{}: VAPID keys are not configured", recipientType, recipientId);
            return;
        }
        try {
            List<PushSubscription> subs = findSubscriptions(recipientType, recipientId);
            log.info("Web Push dispatch to {}#{}: {} subscription(s), title='{}'", recipientType, recipientId, subs.size(), title);
            if (subs.isEmpty()) return;
            // Relative to the service-worker origin (the HTTPS tunnel URL actually opened on the phone).
            // An absolute localhost URL would resolve to the phone itself when tapped there.
            String url = incidentId == null ? "/urban-incident"
                    : "/urban-incident/citizen/track/" + incidentId;
            String payload = "{\"title\":" + jsonQuote(title)
                    + ",\"body\":" + jsonQuote(body)
                    + ",\"incidentId\":" + (incidentId == null ? "null" : incidentId)
                    + ",\"url\":" + jsonQuote(url) + "}";
            for (PushSubscription sub : subs) {
                try {
                    int status = sendOne(sub, payload);
                    log.info("Web Push to {}#{} endpoint={} -> HTTP {}", recipientType, recipientId, sub.getEndpoint(), status);
                    if (status < 200 || status >= 300) {
                        log.warn("Web Push rejected by endpoint {}: HTTP {}", sub.getEndpoint(), status);
                    }
                    if (status == 404 || status == 410) {
                        subscriptionRepository.delete(sub); // gone: device unsubscribed
                    }
                } catch (Exception ex) {
                    log.warn("Web Push to {} failed: {}", sub.getEndpoint(), ex.getMessage(), ex);
                }
            }
        } catch (Exception ex) {
            log.warn("Web Push dispatch failed (ignored): {}", ex.getMessage());
        }
    }

    private int sendOne(PushSubscription sub, String payloadJson) throws Exception {
        byte[] uaPublic = base64UrlDecode(sub.getP256dh());
        byte[] authSecret = base64UrlDecode(sub.getAuth());
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        // Ephemeral server key pair + ECDH with the user agent's public key.
        KeyPairGenerator gen = KeyPairGenerator.getInstance("EC");
        AlgorithmParameters params = AlgorithmParameters.getInstance("EC");
        params.init(new ECGenParameterSpec("secp256r1"));
        ECParameterSpec ecSpec = params.getParameterSpec(ECParameterSpec.class);
        gen.initialize(ecSpec, new SecureRandom());
        KeyPair ephemeral = gen.generateKeyPair();
        byte[] serverPublic = toUncompressedPoint((ECPublicKey) ephemeral.getPublic());

        ECPoint uaPoint = toEcPoint(uaPublic);
        PublicKey uaKey = KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(uaPoint, ecSpec));
        KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(ephemeral.getPrivate());
        agreement.doPhase(uaKey, true);
        byte[] sharedSecret = agreement.generateSecret();

        // RFC 8291 key derivation.
        byte[] prkKey = hmacSha256(authSecret, sharedSecret);
        byte[] keyInfo = concat("WebPushInfo".getBytes(StandardCharsets.US_ASCII), new byte[]{0}, uaPublic, serverPublic);
        byte[] ikm = hmacSha256(prkKey, concat(keyInfo, new byte[]{1}));
        byte[] prk = hmacSha256(salt, ikm);
        byte[] cek = Arrays.copyOf(hmacSha256(prk, concat("Content-Encoding: aes128gcm".getBytes(StandardCharsets.US_ASCII), new byte[]{0, 1})), 16);
        byte[] nonce = Arrays.copyOf(hmacSha256(prk, concat("Content-Encoding: nonce".getBytes(StandardCharsets.US_ASCII), new byte[]{0, 1})), 12);

        byte[] plain = concat(payloadJson.getBytes(StandardCharsets.UTF_8), new byte[]{2});
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
        byte[] ciphertext = cipher.doFinal(plain);

        byte[] recordSize = new byte[]{(byte) (4096 >>> 24), (byte) (4096 >>> 16), (byte) (4096 >>> 8), (byte) 4096};
        byte[] body = concat(salt, recordSize, new byte[]{(byte) serverPublic.length}, serverPublic, ciphertext);

        URI endpoint = URI.create(sub.getEndpoint());
        String origin = endpoint.getScheme() + "://" + endpoint.getHost()
                + (endpoint.getPort() > 0 ? ":" + endpoint.getPort() : "");
        String jwt = buildVapidJwt(origin);

        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "WebPush " + jwt)
                .header("Crypto-Key", "p256ecdsa=" + getPublicKeyBase64Url())
                .header("Content-Encoding", "aes128gcm")
                .header("Content-Type", "application/json")
                .header("TTL", "86400")
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            String detail = response.body() == null ? "" : response.body().replaceAll("\\s+", " ").trim();
            if (detail.length() > 300) detail = detail.substring(0, 300);
            log.warn("Web Push endpoint HTTP {}: {}", response.statusCode(), detail);
        }
        return response.statusCode();
    }

    private String buildVapidJwt(String audience) throws Exception {
        String header = base64UrlEncode("{\"typ\":\"JWT\",\"alg\":\"ES256\"}".getBytes(StandardCharsets.UTF_8));
        long exp = System.currentTimeMillis() / 1000 + 12 * 3600;
        String claimsJson = "{\"aud\":" + jsonQuote(audience) + ",\"exp\":" + exp + ",\"sub\":" + jsonQuote(subject) + "}";
        String claims = base64UrlEncode(claimsJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = header + "." + claims;
        Signature signer = Signature.getInstance("SHA256withECDSA");
        signer.initSign(vapidPrivateKey, new SecureRandom());
        signer.update(signingInput.getBytes(StandardCharsets.US_ASCII));
        byte[] der = signer.sign();
        return signingInput + "." + base64UrlEncode(derToJose(der));
    }

    // ------------------------------------------------------------------ helpers

    private PrivateKey loadEcPrivateKey(byte[] pkcs8) throws Exception {
        return KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }

    static byte[] toUncompressedPoint(ECPublicKey key) {
        byte[] x = toFixed32(key.getW().getAffineX());
        byte[] y = toFixed32(key.getW().getAffineY());
        byte[] out = new byte[65];
        out[0] = 4;
        System.arraycopy(x, 0, out, 1, 32);
        System.arraycopy(y, 0, out, 33, 32);
        return out;
    }

    private static ECPoint toEcPoint(byte[] uncompressed) {
        byte[] x = Arrays.copyOfRange(uncompressed, 1, 33);
        byte[] y = Arrays.copyOfRange(uncompressed, 33, 65);
        return new ECPoint(new BigInteger(1, x), new BigInteger(1, y));
    }

    private static byte[] toFixed32(BigInteger value) {
        byte[] bytes = value.toByteArray();
        byte[] out = new byte[32];
        int srcPos = Math.max(0, bytes.length - 32);
        int len = Math.min(32, bytes.length);
        System.arraycopy(bytes, srcPos, out, 32 - len, len);
        return out;
    }

    /** DER ECDSA signature -> raw R||S (JWS). */
    private static byte[] derToJose(byte[] der) {
        int idx = 2;
        if ((der[1] & 0xff) > 127) idx += (der[1] & 0x7f) + 1; else idx = 2;
        // Minimal DER walker for SEQUENCE of two INTEGERs.
        int p = 0;
        while (p < der.length && (der[p] & 0xff) != 0x02) p++;
        int lenR = der[p + 1] & 0xff;
        byte[] r = Arrays.copyOfRange(der, p + 2, p + 2 + lenR);
        int p2 = p + 2 + lenR;
        while (p2 < der.length && (der[p2] & 0xff) != 0x02) p2++;
        int lenS = der[p2 + 1] & 0xff;
        byte[] s = Arrays.copyOfRange(der, p2 + 2, p2 + 2 + lenS);
        byte[] out = new byte[64];
        System.arraycopy(stripLeadingZeros(r), 0, out, 32 - stripLeadingZeros(r).length, stripLeadingZeros(r).length);
        byte[] sClean = stripLeadingZeros(s);
        System.arraycopy(sClean, 0, out, 32 + (32 - sClean.length), sClean.length);
        return out;
    }

    private static byte[] stripLeadingZeros(byte[] in) {
        int i = 0;
        while (i < in.length - 1 && in[i] == 0) i++;
        return Arrays.copyOfRange(in, i, in.length);
    }

    private static byte[] hmacSha256(byte[] key, byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data);
    }

    private static byte[] concat(byte[]... parts) {
        int total = 0;
        for (byte[] p : parts) total += p.length;
        byte[] out = new byte[total];
        int pos = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, out, pos, p.length);
            pos += p.length;
        }
        return out;
    }

    static String base64UrlEncode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static byte[] base64UrlDecode(String s) {
        return Base64.getUrlDecoder().decode(s);
    }

    private static String jsonQuote(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\"";
    }
}
