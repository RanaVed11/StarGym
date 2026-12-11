package com.stargym.security;

/** How a one-time code reaches a user. The default implementation emails it. */
public interface OtpSender {
    void send(String email, String code) throws Exception;
}
