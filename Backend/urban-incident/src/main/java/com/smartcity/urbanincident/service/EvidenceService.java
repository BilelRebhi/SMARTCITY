package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.IncidentEvidence;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.IncidentEvidenceRepository;
import com.smartcity.urbanincident.repository.IncidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

/**
 * Digital Evidence Integrity.
 * For every uploaded photo: SHA-256 fingerprint + perceptual dHash.
 * - same SHA-256 elsewhere  -> DUPLICATE_EXACT
 * - hamming distance <= 6   -> SIMILAR_IMAGE
 * - remote URL (not uploaded here) -> UNVERIFIED_SOURCE (never accused: informational)
 */
@Service
@RequiredArgsConstructor
@Transactional
public class EvidenceService {

    private final IncidentEvidenceRepository evidenceRepository;
    private final IncidentRepository incidentRepository;
    private final MediaStorageService mediaStorageService;

    public IncidentEvidence register(Long incidentId, String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) return null;
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + incidentId));

        byte[] bytes = mediaStorageService.loadBytes(fileUrl);
        IncidentEvidence evidence = new IncidentEvidence();
        evidence.setIncidentId(incidentId);
        evidence.setFileUrl(fileUrl);
        evidence.setLatitude(incident.getLatitude());
        evidence.setLongitude(incident.getLongitude());

        if (bytes == null) {
            evidence.setVerificationStatus("UNVERIFIED_SOURCE");
            evidence.setNotes("External URL — file could not be fingerprinted on this server.");
            return evidenceRepository.save(evidence);
        }

        evidence.setFileHash(sha256Hex(bytes));
        evidence.setPerceptualHash(dHash(bytes));

        var exact = evidenceRepository.findByFileHash(evidence.getFileHash());
        if (exact.isPresent() && !exact.get().getIncidentId().equals(incidentId)) {
            evidence.setVerificationStatus("DUPLICATE_EXACT");
            evidence.setNotes("Identical file already used on incident #" + exact.get().getIncidentId() + ".");
            return evidenceRepository.save(evidence);
        }

        IncidentEvidence similar = null;
        int best = Integer.MAX_VALUE;
        for (IncidentEvidence other : evidenceRepository.findByPerceptualHashNotNull()) {
            if (other.getIncidentId().equals(incidentId)) continue;
            int d = hamming(evidence.getPerceptualHash(), other.getPerceptualHash());
            if (d < best) {
                best = d;
                similar = other;
            }
        }
        if (similar != null && best <= 6) {
            evidence.setVerificationStatus("SIMILAR_IMAGE");
            evidence.setNotes("Visually very similar to a photo on incident #" + similar.getIncidentId()
                    + " (perceptual distance " + best + "). Agent: check if this is the same place/incident.");
        } else {
            evidence.setVerificationStatus("VERIFIED");
            evidence.setNotes("Fingerprint recorded; no identical or near-duplicate image found.");
        }
        return evidenceRepository.save(evidence);
    }

    @Transactional(readOnly = true)
    public List<IncidentEvidence> listByIncident(Long incidentId) {
        return evidenceRepository.findByIncidentIdOrderByUploadedAtAsc(incidentId);
    }

    static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception ex) {
            return null;
        }
    }

    /** dHash: 8x8 grayscale gradient bits -> 16 hex chars. Null when unreadable. */
    static String dHash(byte[] bytes) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
            if (img == null) return null;
            int w = img.getWidth(), h = img.getHeight();
            long bits = 0;
            for (int y = 0; y < 8; y++) {
                double rowY = (y + 0.5) * h / 8;
                for (int x = 0; x < 8; x++) {
                    double leftX = x * w / 8;
                    double rightX = (x + 1) * w / 8;
                    int left = grayAt(img, (int) leftX, (int) rowY);
                    int right = grayAt(img, Math.min(w - 1, (int) rightX), (int) rowY);
                    bits = (bits << 1) | (left > right ? 1 : 0);
                }
            }
            return String.format("%016x", bits);
        } catch (Exception ex) {
            return null;
        }
    }

    private static int grayAt(BufferedImage img, int x, int y) {
        int rgb = img.getRGB(Math.max(0, Math.min(img.getWidth() - 1, x)), Math.max(0, Math.min(img.getHeight() - 1, y)));
        int r = (rgb >> 16) & 0xff, g = (rgb >> 8) & 0xff, b = rgb & 0xff;
        return (int) (0.299 * r + 0.587 * g + 0.114 * b);
    }

    static int hamming(String a, String b) {
        if (a == null || b == null) return Integer.MAX_VALUE;
        long x = Long.parseUnsignedLong(a, 16) ^ Long.parseUnsignedLong(b, 16);
        return Long.bitCount(x);
    }
}
