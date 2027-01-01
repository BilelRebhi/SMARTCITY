package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.service.MediaStorageService;
import com.smartcity.urbanincident.service.PhoneUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.Map;

/**
 * QR flow: laptop creates a session -> QR encodes /api/media/phone/{token}
 * -> the phone opens a tiny upload page -> photo lands on this server ->
 * the laptop polls /status and receives the photo URL into its draft report.
 */
@RestController
@RequestMapping("/api/media/phone")
@RequiredArgsConstructor
@Tag(name = "Phone Photo Upload", description = "QR-code upload from the citizen's phone (5-minute sessions)")
public class PhoneUploadController {

    private final PhoneUploadService phoneUploadService;
    private final MediaStorageService mediaStorageService;

    @PostMapping("/session")
    @Operation(summary = "Create a temporary upload session (5 min) for the QR code")
    public ResponseEntity<Map<String, Object>> createSession() {
        String token = phoneUploadService.createSession();
        java.util.List<String> hosts = detectLanHosts();
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("token", token);
        body.put("path", "/api/media/phone/" + token);
        body.put("expiresAt", Instant.now().plus(PhoneUploadService.TTL).toString());
        body.put("suggestedHosts", hosts);
        body.put("suggestedHost", hosts.isEmpty() ? "" : hosts.get(0));
        return ResponseEntity.ok(body);
    }

    /**
     * Real LAN IPv4 addresses of this PC (physical adapters first, virtual
     * VMware/Hyper-V/WSL adapters deprioritised) — the phone must use one of
     * these, never "localhost" (which on the phone means the phone itself).
     */
    static java.util.List<String> detectLanHosts() {
        java.util.List<String[]> candidates = new java.util.ArrayList<>();
        try {
            var interfaces = java.net.NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                java.net.NetworkInterface iface = interfaces.nextElement();
                if (!iface.isUp() || iface.isLoopback() || iface.isVirtual()) continue;
                String name = (iface.getDisplayName() + " " + iface.getName()).toLowerCase();
                boolean preferred = name.contains("wi-fi") || name.contains("wireless")
                        || name.contains("ethernet") || name.contains("wi fi");
                boolean virtualLooking = name.contains("vmware") || name.contains("virtual")
                        || name.contains("hyper") || name.contains("wsl") || name.contains("docker")
                        || name.contains("vethernet") || name.contains("loopback");
                var addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    java.net.InetAddress addr = addresses.nextElement();
                    if (addr instanceof java.net.Inet4Address && !addr.isLoopbackAddress()) {
                        String rank = virtualLooking ? "2" : (preferred ? "0" : "1");
                        candidates.add(new String[]{addr.getHostAddress(), rank, name});
                    }
                }
            }
        } catch (Exception ignored) {
            // fall through with whatever was collected
        }
        candidates.sort(java.util.Comparator.comparing(c -> c[1]));
        java.util.List<String> hosts = new java.util.ArrayList<>();
        for (String[] c : candidates) {
            if (!hosts.contains(c[0])) hosts.add(c[0]);
        }
        return hosts;
    }

    @GetMapping(value = "/{token}", produces = MediaType.TEXT_HTML_VALUE)
    @Operation(summary = "Tiny upload page opened by scanning the QR code with the phone")
    public ResponseEntity<String> uploadPage(@PathVariable String token) {
        if (phoneUploadService.getValid(token) == null) {
            return ResponseEntity.status(HttpStatus.GONE).contentType(MediaType.TEXT_HTML)
                    .body(expiredHtml());
        }
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(uploadHtml(token));
    }

    @PostMapping(value = "/{token}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Phone uploads the photo for this session")
    public ResponseEntity<Map<String, String>> upload(@PathVariable String token,
                                                      @RequestPart("file") MultipartFile file) {
        if (phoneUploadService.getValid(token) == null) {
            return ResponseEntity.status(HttpStatus.GONE).build();
        }
        String url = mediaStorageService.store(file);
        phoneUploadService.complete(token, url);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @GetMapping("/{token}/status")
    @Operation(summary = "Laptop polling: PENDING | DONE (+url) | EXPIRED")
    public ResponseEntity<Map<String, String>> status(@PathVariable String token) {
        String status = phoneUploadService.statusOf(token);
        String url = phoneUploadService.photoUrlOf(token);
        return ResponseEntity.ok(Map.of(
                "status", status,
                "url", url == null ? "" : url));
    }

    private String uploadHtml(String token) {
        return """
                <!DOCTYPE html><html lang="en"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Send your photo — Urban Incident</title>
                <style>
                  body{font-family:system-ui,sans-serif;background:#eaf7ff;margin:0;display:grid;place-items:center;min-height:100vh;padding:1.2rem}
                  .card{background:#fff;border-radius:22px;padding:1.6rem;max-width:420px;width:100%;text-align:center;box-shadow:0 20px 40px -18px rgba(7,55,99,.4)}
                  h1{color:#073763;font-size:1.35rem;margin:.2rem 0 .4rem}
                  p{color:#41678a;font-weight:700;line-height:1.5}
                  .btn{display:inline-block;background:linear-gradient(90deg,#00a8e8,#0fb5ba);color:#fff;font-weight:900;border:none;border-radius:14px;padding:1rem 1.4rem;font-size:1.05rem;width:100%;box-sizing:border-box;margin-top:1rem}
                  input[type=file]{display:none}
                  .btn.secondary{background:#eef6fd;color:#0b4f82;border:2px solid #00a8e8}
                  .preview{width:100%;border-radius:14px;margin-top:1rem;display:none}
                  .ok{color:#0d7a55;font-weight:900;font-size:1.1rem;display:none;margin-top:1rem}
                </style></head><body>
                <div class="card">
                  <h1>📷 Add your photo</h1>
                  <p>Take a new photo, or choose an existing one from your gallery — then tap Send. It appears automatically in your report on the computer.</p>
                  <label class="btn" for="cameraInput">📷 Take a photo</label>
                  <input type="file" id="cameraInput" accept="image/*" capture="environment">
                  <label class="btn secondary" for="galleryInput">🖼️ Choose from gallery</label>
                  <input type="file" id="galleryInput" accept="image/*">
                  <img id="preview" class="preview" alt="Your photo">
                  <button class="btn" id="send" style="display:none">Send photo</button>
                  <div class="ok" id="ok">✓ Photo sent! You can close this page and go back to your computer.</div>
                </div>
                <script>
                  const token = "__PHONE_TOKEN__";
                  const send = document.getElementById('send');
                  const preview = document.getElementById('preview');
                  let chosenFile = null;
                  function onPick(input) {
                    if (!input.files.length) return;
                    chosenFile = input.files[0];
                    preview.src = URL.createObjectURL(chosenFile);
                    preview.style.display = 'block';
                    send.style.display = 'block';
                  }
                  document.getElementById('cameraInput').addEventListener('change', function() { onPick(this); });
                  document.getElementById('galleryInput').addEventListener('change', function() { onPick(this); });
                  send.addEventListener('click', async () => {
                    if (!chosenFile) return;
                    const fd = new FormData();
                    fd.append('file', chosenFile);
                    send.disabled = true; send.textContent = 'Sending…';
                    const res = await fetch('/api/media/phone/' + token, { method: 'POST', body: fd });
                    if (res.ok) {
                      send.style.display = 'none';
                      document.getElementById('ok').style.display = 'block';
                    } else {
                      send.disabled = false; send.textContent = 'Retry — link may have expired';
                    }
                  });
                </script></body></html>
                """.replace("__PHONE_TOKEN__", token);
    }

    private String expiredHtml() {
        return """
                <!DOCTYPE html><html lang="en"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Link expired</title>
                <style>body{font-family:system-ui,sans-serif;background:#eaf7ff;display:grid;place-items:center;min-height:100vh;margin:0;padding:1.2rem;text-align:center}
                .card{background:#fff;border-radius:22px;padding:1.8rem;max-width:420px;box-shadow:0 20px 40px -18px rgba(7,55,99,.4)}
                h1{color:#b02a3f} p{color:#41678a;font-weight:700;line-height:1.6}</style></head><body>
                <div class="card"><h1>⏱ Link expired</h1>
                <p>This upload link has expired (valid 5 minutes). Go back to your computer and click “Add photo from phone” again to get a fresh QR code.</p>
                </div></body></html>
                """;
    }
}
