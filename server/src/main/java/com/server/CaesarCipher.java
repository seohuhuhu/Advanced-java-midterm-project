package com.server;

/**
 * Caesar Cipher 암호화/복호화 알고리즘.
 *
 * 각 문자를 지정한 칸 수만큼 밀어 치환한다.
 * 한글(가~힣, 11172자)과 영어(A-Z, a-z)를 각각의 범위 안에서 순환 처리한다.
 * 숫자, 공백, 특수문자는 그대로 유지된다.
 */
public class CaesarCipher {

    private static final int KOREAN_START = 0xAC00; // '가'
    private static final int KOREAN_END   = 0xD7A3; // '힣'
    private static final int KOREAN_COUNT = KOREAN_END - KOREAN_START + 1;
    private static final int ALPHA_COUNT  = 26;

    private CaesarCipher() {}

    /**
     * 텍스트를 Caesar Cipher로 암호화한다.
     *
     * @param text  원본 텍스트
     * @param shift 밀어낼 칸 수
     * @return 암호화된 텍스트
     */
    public static String encrypt(String text, int shift) {
        return process(text, shift);
    }

    /**
     * Caesar Cipher 암호문을 복호화한다.
     *
     * @param text  암호화된 텍스트
     * @param shift 암호화 시 사용한 shift 값
     * @return 복호화된 원본 텍스트
     */
    public static String decrypt(String text, int shift) {
        return process(text, -shift);
    }

    /** shift가 양수면 암호화, 음수면 복호화. 문자 종류에 따라 해당 범위 안에서 순환한다. */
    private static String process(String text, int shift) {
        StringBuilder result = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c >= 'A' && c <= 'Z') {
                int offset = (c - 'A' + shift % ALPHA_COUNT + ALPHA_COUNT) % ALPHA_COUNT;
                result.append((char) ('A' + offset));
            } else if (c >= 'a' && c <= 'z') {
                int offset = (c - 'a' + shift % ALPHA_COUNT + ALPHA_COUNT) % ALPHA_COUNT;
                result.append((char) ('a' + offset));
            } else if (c >= KOREAN_START && c <= KOREAN_END) {
                int offset = c - KOREAN_START;
                int newOffset = ((offset + shift) % KOREAN_COUNT + KOREAN_COUNT) % KOREAN_COUNT;
                result.append((char) (KOREAN_START + newOffset));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}
