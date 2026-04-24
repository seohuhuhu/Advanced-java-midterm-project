package com.server;

import com.messages.User;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 유저 이벤트를 등록된 옵저버들에게 전파하는 발행자(Subject).
 * 싱글톤으로 서버 전역에서 동일한 인스턴스를 공유한다.
 */
public class ChatEventPublisher {

    private static ChatEventPublisher instance;

    /**
     * 이벤트 발행(읽기) 중 옵저버 등록/해제(쓰기)가 동시에 발생해도 안전하도록
     * CopyOnWriteArrayList를 사용한다.
     */
    private final List<ChatObserver> observers = new CopyOnWriteArrayList<>();

    private ChatEventPublisher() {}

    public static synchronized ChatEventPublisher getInstance() {
        if (instance == null) {
            instance = new ChatEventPublisher();
        }
        return instance;
    }

    /** 옵저버를 등록한다. 등록 후부터 이벤트를 수신한다. */
    public void register(ChatObserver observer) {
        observers.add(observer);
    }

    /** 옵저버를 해제한다. 해제 후 이벤트를 수신하지 않는다. */
    public void unregister(ChatObserver observer) {
        observers.remove(observer);
    }

    /** 유저 접속 이벤트를 모든 옵저버에게 전파한다. */
    public void notifyUserJoined(User user) {
        observers.forEach(observer -> observer.onUserJoined(user));
    }

    /** 유저 퇴장 이벤트를 모든 옵저버에게 전파한다. */
    public void notifyUserLeft(User user) {
        observers.forEach(observer -> observer.onUserLeft(user));
    }

    /** 현재 등록된 옵저버 수를 반환한다. */
    public int getObserverCount() {
        return observers.size();
    }
}
