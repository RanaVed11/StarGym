package com.stargym.controller;

import com.stargym.dto.SettingsDtos.*;
import com.stargym.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {
    private final SettingsService service;

    public SettingsController(SettingsService service) { this.service = service; }

    /** Both roles may read (staff need the gym name and to know if a QR exists). */
    @GetMapping
    public SettingsResponse get() { return service.getResponse(); }

    @PutMapping
    @PreAuthorize("hasRole('OWNER')")
    public SettingsResponse update(@Valid @RequestBody SettingsRequest r) { return service.update(r); }

    @PostMapping(value = "/upi-qr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('OWNER')")
    public SettingsResponse upload(@RequestParam("file") MultipartFile file) { return service.uploadQr(file); }

    /** Staff need to display the QR at payment time, so both roles can read the image (still requires login). */
    @GetMapping("/upi-qr")
    public ResponseEntity<byte[]> qr() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(service.qrContentType()))
                .cacheControl(CacheControl.noStore())
                .body(service.qrBytes());
    }
}
