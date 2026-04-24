package com.server;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * AES-128-CBC 암호화/복호화 유틸리티.
 *
 * 암호화: 평문 → [IV 생성] → AES 암호화 → [IV + 암호문] Base64 인코딩 → 암호문 문자열
 * 복호화: 암호문 문자열 → Base64 디코딩 → [앞 16바이트 IV 추출] → AES 복호화 → 평문
 *
 * 매 암호화마다 SecureRandom으로 새 IV를 생성하므로, 같은 평문도 결과가 매번 달라진다.
 */
public class AESCipher {

    private static final String ALGORITHM = "AES/CBC/PKCS5Padding";
    private static final int KEY_SIZE = 16;
    private static final int IV_SIZE  = 16;

    private AESCipher() {}

    /**
     * 평문을 AES-128-CBC로 암호화한다.
     *
     * @param text 암호화할 평문
     * @param key  비밀키 (내부적으로 16바이트로 조정)
     * @return Base64 인코딩된 암호문 (IV 포함)
     */
    public static String encrypt(String text, String key) throws Exception {
        SecretKeySpec secretKey = new SecretKeySpec(prepareKey(key), "AES");

        byte[] iv = new byte[IV_SIZE];
        new SecureRandom().nextBytes(iv);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, new IvParameterSpec(iv));
        byte[] encrypted = cipher.doFinal(text.getBytes("UTF-8"));

        // IV와 암호문을 합쳐 Base64로 인코딩
        byte[] combined = new byte[IV_SIZE + encrypted.length];
        System.arraycopy(iv,        0, combined, 0,       IV_SIZE);
        System.arraycopy(encrypted, 0, combined, IV_SIZE, encrypted.length);

        return Base64.getEncoder().encodeToString(combined);
    }

    /**
     * AES-128-CBC 암호문을 복호화한다.
     *
     * @param encryptedText Base64 인코딩된 암호문 (encrypt()의 반환값)
     * @param key           암호화 시 사용한 동일한 비밀키
     * @return 복호화된 원본 평문
     */
    public static String decrypt(String encryptedText, String key) throws Exception {
        SecretKeySpec secretKey = new SecretKeySpec(prepareKey(key), "AES");

        byte[] combined = Base64.getDecoder().decode(encryptedText);
        byte[] iv        = Arrays.copyOfRange(combined, 0,       IV_SIZE);
        byte[] encrypted = Arrays.copyOfRange(combined, IV_SIZE, combined.length);

        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(iv));

        return new String(cipher.doFinal(encrypted), "UTF-8");
    }

    /** 키를 AES-128에 맞는 16바이트로 조정한다. 짧으면 0 패딩, 길면 앞 16바이트만 사용. */
    private static byte[] prepareKey(String key) {
        return Arrays.copyOf(key.getBytes(), KEY_SIZE);
    }
}
