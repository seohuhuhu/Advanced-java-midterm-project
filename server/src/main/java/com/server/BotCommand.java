package com.server;

/**
 * 채팅봇 명령어 전략 인터페이스.
 * 각 명령어의 실행 로직을 람다 표현식으로 등록할 수 있다.
 */
@FunctionalInterface
public interface BotCommand {

    /**
     * 명령어를 실행하고 봇 응답 문자열을 반환한다.
     *
     * @param args 명령어 뒤에 오는 인자 (예: "/echo 안녕" → args = "안녕")
     * @return 채팅창에 출력할 봇 응답 메시지
     */
    String execute(String args);
}
