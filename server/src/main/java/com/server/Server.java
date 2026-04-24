package com.server;

import com.exception.DuplicateUsernameException;
import com.messages.Message;
import com.messages.MessageType;
import com.messages.Status;
import com.messages.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 채팅 서버 메인 클래스.
 * 클라이언트 연결을 스레드 풀로 처리하고, 메시지 브로드캐스트와 유저 이벤트를 관리한다.
 */
public class Server {

    private static final int PORT = 9001;

    /** 접속 중인 클라이언트 출력 스트림 목록 */
    private static final CopyOnWriteArraySet<ObjectOutputStream> writers = new CopyOnWriteArraySet<>();

    /** 접속 순서를 유지하는 유저 목록 */
    private static final ArrayList<User> users = new ArrayList<>();

    /** 최대 50개 클라이언트를 동시에 처리하는 스레드 풀 */
    private static final ExecutorService threadPool = Executors.newFixedThreadPool(50);

    static Logger logger = LoggerFactory.getLogger(Server.class);

    public static void main(String[] args) throws Exception {
        logger.info("채팅 서버 시작 | 포트: " + PORT);

        // ServerLogger를 옵저버로 등록 — 유저 접속/퇴장 시 자동으로 로그를 기록한다
        ServerLogger serverLogger = new ServerLogger();
        ChatEventPublisher.getInstance().register(serverLogger);
        logger.info("Observer 등록 완료 | 옵저버 수: " + ChatEventPublisher.getInstance().getObserverCount());

        // MessageBroker 초기화 — 싱글톤 접근 시 Consumer 스레드가 자동으로 시작된다
        MessageBroker.getInstance();
        logger.info("MessageBroker 초기화 완료");

        // UserCredentialStore 초기화 — users.properties 파일에서 자격증명을 불러온다
        UserCredentialStore.getInstance();
        logger.info("UserCredentialStore 초기화 완료");

        ServerSocket listener = new ServerSocket(PORT);
        try {
            while (true) {
                Socket socket = listener.accept();
                threadPool.execute(new Handler(socket));
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            threadPool.shutdown();
            listener.close();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────

    /** 클라이언트 연결 하나를 담당하는 핸들러. 스레드 풀에서 실행된다. */
    private static class Handler implements Runnable {

        private String name;
        private Socket socket;
        private User user;
        private ObjectInputStream input;
        private OutputStream os;
        private ObjectOutputStream output;
        private InputStream is;

        private final Logger logger = LoggerFactory.getLogger(Handler.class);

        private final UserRegistry        registry        = UserRegistry.getInstance();
        private final CommandHandler      commandHandler  = CommandHandler.getInstance();
        private final ChatEventPublisher  publisher       = ChatEventPublisher.getInstance();
        private final MessageBroker       broker          = MessageBroker.getInstance();
        private final UserCredentialStore credentialStore = UserCredentialStore.getInstance();

        public Handler(Socket socket) throws IOException {
            this.socket = socket;
        }

        @Override
        public void run() {
            logger.info("클라이언트 연결 시도...");
            try {
                is     = socket.getInputStream();
                input  = new ObjectInputStream(is);
                os     = socket.getOutputStream();
                output = new ObjectOutputStream(os);

                Message firstMessage = (Message) input.readObject();

                // 로그인 또는 회원가입 처리 — 실패 시 AUTH_FAILED를 전송하고 연결을 종료한다
                if (firstMessage.getType() == MessageType.REGISTER) {
                    if (!handleRegister(firstMessage)) {
                        closeQuietly(is);
                        closeQuietly(os);
                        return;
                    }
                } else {
                    if (!checkCredentials(firstMessage)) {
                        closeQuietly(is);
                        closeQuietly(os);
                        return;
                    }
                }

                checkDuplicateUsername(firstMessage);
                writers.add(output);
                sendNotification(firstMessage);
                addToList();

                // 유저 접속 이벤트를 등록된 옵저버들에게 알린다
                publisher.notifyUserJoined(user);

                while (socket.isConnected()) {
                    Message inputmsg = (Message) input.readObject();
                    if (inputmsg != null) {
                        logger.info(inputmsg.getType() + " - " + inputmsg.getName() + ": " + inputmsg.getMsg());
                        switch (inputmsg.getType()) {
                            case USER:
                                // '/'로 시작하면 봇 명령어로 처리, 아니면 일반 메시지로 브로드캐스트
                                Optional<String> botReply = commandHandler.handle(inputmsg.getMsg());
                                if (botReply.isPresent()) {
                                    sendBotMessage(botReply.get());
                                } else {
                                    write(inputmsg);
                                }
                                break;
                            case VOICE:
                                write(inputmsg);
                                break;
                            case CONNECTED:
                                addToList();
                                break;
                            case STATUS:
                                changeStatus(inputmsg);
                                break;
                        }
                    }
                }
            } catch (SocketException socketException) {
                logger.error("소켓 연결 끊김: " + name);
            } catch (DuplicateUsernameException duplicateException) {
                logger.error("중복 유저명: " + name);
            } catch (Exception e) {
                logger.error("Handler 오류 (유저: " + name + ")", e);
            } finally {
                closeConnections();
            }
        }

        /**
         * 회원가입 요청을 처리한다.
         * 이미 존재하는 아이디면 AUTH_FAILED를 전송하고 false를 반환한다.
         */
        private boolean handleRegister(Message firstMessage) {
            String username    = firstMessage.getName();
            String passwordHash = firstMessage.getPasswordHash();

            if (passwordHash == null || passwordHash.isEmpty()) {
                sendAuthFailed("비밀번호를 입력해주세요.");
                return false;
            }
            if (!credentialStore.register(username, passwordHash)) {
                sendAuthFailed("이미 사용 중인 아이디입니다: " + username);
                return false;
            }
            logger.info("회원가입 성공: " + username);
            return true;
        }

        /**
         * 로그인 요청 시 비밀번호 해시를 검증한다.
         * 아이디가 없거나 비밀번호가 틀리면 AUTH_FAILED를 전송하고 false를 반환한다.
         */
        private boolean checkCredentials(Message firstMessage) {
            String username    = firstMessage.getName();
            String passwordHash = firstMessage.getPasswordHash();

            if (passwordHash == null || passwordHash.isEmpty()) {
                sendAuthFailed("비밀번호를 입력해주세요.");
                return false;
            }
            if (!credentialStore.exists(username)) {
                sendAuthFailed("존재하지 않는 아이디입니다. 먼저 회원가입을 해주세요.");
                return false;
            }
            if (!credentialStore.login(username, passwordHash)) {
                sendAuthFailed("비밀번호가 올바르지 않습니다.");
                return false;
            }
            return true;
        }

        /** 인증 실패 시 클라이언트에게 AUTH_FAILED 메시지를 직접 전송한다. */
        private void sendAuthFailed(String reason) {
            try {
                Message msg = new Message();
                msg.setType(MessageType.AUTH_FAILED);
                msg.setMsg(reason);
                msg.setName("SERVER");
                output.writeObject(msg);
                output.flush();
                logger.warn("AUTH_FAILED 전송: " + reason);
            } catch (IOException e) {
                logger.error("AUTH_FAILED 전송 실패", e);
            }
        }

        /** 봇 응답을 SERVER 타입으로 전체 브로드캐스트한다. */
        private void sendBotMessage(String reply) {
            Message botMsg = new Message();
            botMsg.setName("SERVER");
            botMsg.setType(MessageType.SERVER);
            botMsg.setMsg("[봇] " + reply);
            write(botMsg);
        }

        private void changeStatus(Message inputmsg) {
            Message msg = new Message();
            msg.setName(user.getName());
            msg.setType(MessageType.STATUS);
            msg.setMsg("");
            User userObj = registry.get(name);
            userObj.setStatus(inputmsg.getStatus());
            write(msg);
        }

        private synchronized void checkDuplicateUsername(Message firstMessage)
                throws DuplicateUsernameException {
            logger.info(firstMessage.getName() + " 접속 시도");
            if (!registry.contains(firstMessage.getName())) {
                this.name = firstMessage.getName();
                user = new User();
                user.setName(firstMessage.getName());
                user.setStatus(Status.ONLINE);
                user.setPicture(firstMessage.getPicture());

                users.add(user);
                registry.add(name, user);
                logger.info(name + " 등록 완료");
            } else {
                throw new DuplicateUsernameException(firstMessage.getName() + " already connected");
            }
        }

        private void sendNotification(Message firstMessage) {
            Message msg = new Message();
            msg.setMsg("has joined the chat.");
            msg.setType(MessageType.NOTIFICATION);
            msg.setName(firstMessage.getName());
            msg.setPicture(firstMessage.getPicture());
            write(msg);
        }

        private void removeFromList() {
            Message msg = new Message();
            msg.setMsg("has left the chat.");
            msg.setType(MessageType.DISCONNECTED);
            msg.setName("SERVER");
            msg.setUserlist(registry.getRawMap());
            write(msg);
        }

        private void addToList() {
            Message msg = new Message();
            msg.setMsg("Welcome! You have joined the server. Type /help for commands.");
            msg.setType(MessageType.CONNECTED);
            msg.setName("SERVER");
            write(msg);
        }

        /**
         * 메시지를 MessageBroker 큐에 넣는다 (Producer 역할).
         * Handler 스레드는 큐에 넣기만 하고 즉시 반환하며,
         * 실제 전송은 Consumer 스레드가 처리한다.
         */
        private void write(Message msg) {
            msg.setUserlist(registry.getRawMap());
            msg.setUsers(users);
            msg.setOnlineCount(registry.getUserCount());
            broker.produce(msg, writers);
        }

        private synchronized void closeConnections() {
            logger.info("연결 종료: " + name);

            // 유저 퇴장 이벤트를 등록된 옵저버들에게 알린다
            if (user != null) {
                publisher.notifyUserLeft(user);
            }

            if (name != null)   registry.remove(name);
            if (user != null)   users.remove(user);
            if (output != null) writers.remove(output);

            closeQuietly(is);
            closeQuietly(os);
            closeQuietly(input);

            try { removeFromList(); } catch (Exception ignored) {}
        }

        private void closeQuietly(Closeable c) {
            if (c != null) {
                try { c.close(); } catch (IOException e) { e.printStackTrace(); }
            }
        }
    }
}
