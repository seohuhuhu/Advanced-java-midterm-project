package com.server;

import com.messages.User;

/**
 * 유저 이벤트를 구독하는 옵저버 인터페이스.
 * 이 인터페이스를 구현하면 유저 접속/퇴장 이벤트를 받을 수 있다.
 */
public interface ChatObserver {

    /**
     * 유저가 서버에 접속했을 때 호출된다.
     *
     * @param user 접속한 유저 정보
     */
    void onUserJoined(User user);

    /**
     * 유저가 서버에서 퇴장했을 때 호출된다.
     *
     * @param user 퇴장한 유저 정보
     */
    void onUserLeft(User user);
}
