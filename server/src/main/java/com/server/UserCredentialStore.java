package com.server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.Properties;

/**
 * 유저 자격증명을 파일(users.properties)에 저장·검증하는 싱글톤 클래스.
 *
 * 파일 형식: username=SHA256_hash (Base64)
 *
 * register() — 신규 유저 등록. 이미 존재하는 아이디면 실패를 반환한다.
 * login()    — 기존 유저 인증. 아이디가 없거나 비밀번호가 틀리면 실패를 반환한다.
 */
public class UserCredentialStore {

    private static final Logger logger = LoggerFactory.getLogger(UserCredentialStore.class);
    private static final String FILE_PATH = "users.properties";

    private static UserCredentialStore instance;
    private final Properties credentials = new Properties();

    private UserCredentialStore() {
        loadFromFile();
    }

    public static synchronized UserCredentialStore getInstance() {
        if (instance == null) {
            instance = new UserCredentialStore();
        }
        return instance;
    }

    /** 서버 시작 시 파일에서 자격증명을 불러온다. 파일이 없으면 빈 상태로 시작한다. */
    private void loadFromFile() {
        File file = new File(FILE_PATH);
        if (!file.exists()) {
            logger.info("자격증명 파일 없음 — 새로 생성됩니다: " + FILE_PATH);
            return;
        }
        try (InputStream in = new FileInputStream(file)) {
            credentials.load(in);
            logger.info("자격증명 파일 로드 완료 | 등록 유저 수: " + credentials.size());
        } catch (IOException e) {
            logger.error("자격증명 파일 로드 실패", e);
        }
    }

    /** 변경된 자격증명을 파일에 저장한다. */
    private synchronized void saveToFile() {
        try (OutputStream out = new FileOutputStream(FILE_PATH)) {
            credentials.store(out, "JavaFX Chat - User Credentials (SHA-256 hashed)");
        } catch (IOException e) {
            logger.error("자격증명 파일 저장 실패", e);
        }
    }

    /**
     * 신규 유저를 등록한다.
     * 이미 존재하는 아이디면 false를 반환한다.
     *
     * @param username     등록할 아이디
     * @param passwordHash SHA-256 해시된 비밀번호
     * @return 등록 성공 여부
     */
    public synchronized boolean register(String username, String passwordHash) {
        if (credentials.containsKey(username)) {
            logger.warn("회원가입 실패 — 이미 존재하는 아이디: " + username);
            return false;
        }
        credentials.setProperty(username, passwordHash);
        saveToFile();
        logger.info("회원가입 완료: " + username);
        return true;
    }

    /**
     * 기존 유저의 자격증명을 검증한다.
     * 아이디가 없거나 비밀번호가 틀리면 false를 반환한다.
     *
     * @param username     로그인 아이디
     * @param passwordHash SHA-256 해시된 비밀번호
     * @return 로그인 성공 여부
     */
    public synchronized boolean login(String username, String passwordHash) {
        if (!credentials.containsKey(username)) {
            logger.warn("로그인 실패 — 존재하지 않는 아이디: " + username);
            return false;
        }
        boolean match = credentials.getProperty(username).equals(passwordHash);
        if (!match) {
            logger.warn("로그인 실패 — 비밀번호 불일치: " + username);
        } else {
            logger.info("로그인 성공: " + username);
        }
        return match;
    }

    /** 해당 아이디가 이미 등록되어 있는지 확인한다. */
    public boolean exists(String username) {
        return credentials.containsKey(username);
    }
}
