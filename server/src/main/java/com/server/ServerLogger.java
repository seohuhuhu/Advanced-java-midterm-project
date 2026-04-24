package com.server;

import com.messages.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 유저 접속/퇴장 이벤트를 기록하는 서버 로거.
 * ChatObserver를 구현하여 ChatEventPublisher에 등록하면 이벤트를 자동으로 수신한다.
 */
public class ServerLogger implements ChatObserver {

    private static final Logger logger = LoggerFactory.getLogger(ServerLogger.class);
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 여러 Handler 스레드가 동시에 수정할 수 있으므로 volatile로 가시성을 보장한다. */
    private volatile int joinCount  = 0;
    private volatile int leaveCount = 0;

    @Override
    public void onUserJoined(User user) {
        joinCount++;
        String time = LocalDateTime.now().format(FORMATTER);
        logger.info("[접속] " + time + " | " + user.getName()
                + " | 상태: " + user.getStatus() + " | 누적 접속: " + joinCount + "회");
    }

    @Override
    public void onUserLeft(User user) {
        leaveCount++;
        String time = LocalDateTime.now().format(FORMATTER);
        logger.info("[퇴장] " + time + " | " + user.getName()
                + " | 누적 퇴장: " + leaveCount + "회");
    }

    /** 서버 운영 통계를 반환한다. */
    public String getStats() {
        return "총 접속: " + joinCount + "회 | 총 퇴장: " + leaveCount + "회";
    }
}
