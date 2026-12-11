package com.stargym.service;

import com.stargym.dto.SettingsDtos.*;
import com.stargym.entity.GymSettings;
import com.stargym.exception.BusinessException;
import com.stargym.repository.GymSettingsRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class SettingsService {
    private final GymSettingsRepository repo;
    private final FileStorageService storage;
    private final AuditService audit;

    public SettingsService(GymSettingsRepository repo, FileStorageService storage, AuditService audit) {
        this.repo = repo;
        this.storage = storage;
        this.audit = audit;
    }

    public GymSettings get() {
        return repo.findById(1L).orElseGet(() -> repo.save(new GymSettings()));
    }

    public SettingsResponse getResponse() { return SettingsResponse.from(get()); }

    public SettingsResponse update(SettingsRequest r) {
        GymSettings s = get();
        s.setGymName(r.gymName().trim());
        s.setUpiId(r.upiId() == null || r.upiId().isBlank() ? null : r.upiId().trim());
        if (r.renewalRule() != null) s.setRenewalRule(r.renewalRule());
        if (r.activationPercent() != null) s.setActivationPercent(r.activationPercent());
        if (r.reminderDays() != null && !r.reminderDays().isBlank()) s.setReminderDays(r.reminderDays());
        s.setContactPhone(r.contactPhone() == null || r.contactPhone().isBlank() ? null : r.contactPhone());
        s.setContactEmail(r.contactEmail() == null || r.contactEmail().isBlank() ? null : r.contactEmail().trim());
        s.setAddress(r.address() == null || r.address().isBlank() ? null : r.address().trim());
        if (r.staffCanAssignTrainer() != null) s.setStaffCanAssignTrainer(r.staffCanAssignTrainer());
        repo.save(s);
        audit.log("SETTINGS_UPDATED", "GymSettings", 1, "Gym settings changed");
        return SettingsResponse.from(s);
    }

    public SettingsResponse uploadQr(MultipartFile file) {
        GymSettings s = get();
        String old = s.getUpiQrFile();
        s.setUpiQrFile(storage.saveImage(file));
        repo.save(s);
        storage.deleteQuietly(old);
        audit.log("UPI_QR_UPLOADED", "GymSettings", 1, "UPI QR image replaced");
        return SettingsResponse.from(s);
    }

    public byte[] qrBytes() {
        String f = get().getUpiQrFile();
        if (f == null) throw new BusinessException(HttpStatus.NOT_FOUND, "No UPI QR uploaded yet");
        return storage.read(f);
    }

    public String qrContentType() {
        String f = get().getUpiQrFile();
        return f == null ? "image/png" : FileStorageService.contentTypeOf(f);
    }

    /** Parsed reminder days, e.g. "7,3,1" -> [7,3,1]. */
    public List<Integer> reminderDays() {
        List<Integer> out = new ArrayList<>();
        for (String p : get().getReminderDays().split(",")) {
            try { out.add(Integer.parseInt(p.trim())); } catch (NumberFormatException ignored) { }
        }
        return out;
    }
}
