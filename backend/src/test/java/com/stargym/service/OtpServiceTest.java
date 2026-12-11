package com.stargym.service;

import com.stargym.dto.AuthDtos.OtpSentResponse;
import com.stargym.dto.AuthDtos.OtpVerifyRequest;
import com.stargym.entity.OtpToken;
import com.stargym.exception.BusinessException;
import com.stargym.repository.OtpTokenRepository;
import com.stargym.repository.UserRepository;
import com.stargym.security.JwtService;
import com.stargym.security.OtpSender;
import com.stargym.util.DateUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OtpServiceTest {
    private OtpTokenRepository tokens;
    private UserRepository users;
    private OtpSender sender;
    private OtpService service;

    @BeforeEach
    void setUp() {
        tokens = mock(OtpTokenRepository.class);
        users = mock(UserRepository.class);
        sender = mock(OtpSender.class);
        service = new OtpService(tokens, users, new BCryptPasswordEncoder(), mock(JwtService.class), sender,
                mock(AuditService.class), false);
    }

    @Test
    void unknownEmailGetsTheSameAnswerAndNoEmailIsSent() throws Exception {
        when(users.findByUsernameIgnoreCase("nobody@example.com")).thenReturn(Optional.empty());
        OtpSentResponse r = service.request("Nobody@Example.com");
        assertEquals(OtpService.GENERIC, r.message());
        assertNull(r.devOtp());
        verify(sender, never()).send(any(), any());
    }

    @Test
    void wrongCodeIsRejectedAndCounted() {
        OtpToken t = new OtpToken();
        t.setEmail("a@b.com");
        t.setCodeHash(new BCryptPasswordEncoder().encode("123456"));
        t.setCreatedAt(DateUtil.now());
        t.setExpiresAt(DateUtil.now().plusMinutes(5));
        when(tokens.findFirstByEmailAndUsedFalseOrderByIdDesc("a@b.com")).thenReturn(Optional.of(t));

        assertThrows(BusinessException.class, () -> service.verify(new OtpVerifyRequest("a@b.com", "000000")));
        assertEquals(1, t.getAttempts());
        assertFalse(t.isUsed());
    }

    @Test
    void expiredCodeIsRejected() {
        OtpToken t = new OtpToken();
        t.setCodeHash(new BCryptPasswordEncoder().encode("123456"));
        t.setCreatedAt(DateUtil.now().minusMinutes(20));
        t.setExpiresAt(DateUtil.now().minusMinutes(15));
        when(tokens.findFirstByEmailAndUsedFalseOrderByIdDesc("a@b.com")).thenReturn(Optional.of(t));
        assertThrows(BusinessException.class, () -> service.verify(new OtpVerifyRequest("a@b.com", "123456")));
    }

    @Test
    void generatedCodeHasSixDigits() {
        for (int i = 0; i < 50; i++) assertTrue(service.newCode().matches("\\d{6}"));
    }
}
