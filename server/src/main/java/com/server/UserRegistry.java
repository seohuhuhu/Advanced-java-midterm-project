package com.server;

import com.messages.User;

import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 접속 중인 유저를 관리하는 싱글톤 레지스트리.
 * 멀티스레드 환경에서 안전하게 유저를 추가/삭제/조회한다.
 */
public class UserRegistry {

    private static UserRegistry instance;

    /** 여러 Handler 스레드가 동시에 접근해도 안전한 Map */
    private final ConcurrentHashMap<String, User> userMap = new ConcurrentHashMap<>();

    private UserRegistry() {}

    public static synchronized UserRegistry getInstance() {
        if (instance == null) {
            instance = new UserRegistry();
        }
        return instance;
    }

    public void add(String name, User user) {
        userMap.put(name, user);
    }

    public void remove(String name) {
        userMap.remove(name);
    }

    public boolean contains(String name) {
        return userMap.containsKey(name);
    }

    public User get(String name) {
        return userMap.get(name);
    }

    /** 외부에서 수정할 수 없는 읽기 전용 컬렉션을 반환한다. */
    public Collection<User> getUsers() {
        return Collections.unmodifiableCollection(userMap.values());
    }

    public int getUserCount() {
        return userMap.size();
    }

    public ConcurrentHashMap<String, User> getRawMap() {
        return userMap;
    }
}
