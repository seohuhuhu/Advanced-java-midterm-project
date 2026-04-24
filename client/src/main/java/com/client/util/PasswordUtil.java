package com.client.util;

import java.security.MessageDigest;
import java.util.Base64;

/**
 * 비밀번호를 SHA-256으로 해싱하는 유틸리티 클래스.
 * 평문 비밀번호는 네트워크로 전송되지 않으며, 해시값만 서버에 전달된다.
 */
public class PasswordUtil {

    private PasswordUtil() {}

    /**
     * 비밀번호를 SHA-256으로 해싱한 뒤 Base64 문자열로 반환한다.
     *
     * @param password 평문 비밀번호
     * @return SHA-256 해시값 (Base64 인코딩)
     */
    public static String hash(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(password.getBytes("UTF-8"));
            return Base64.getEncoder().encodeToString(hashBytes);
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 해싱 실패", e);
        }
    }
}
