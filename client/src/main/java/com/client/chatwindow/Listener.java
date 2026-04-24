package com.client.chatwindow;

import com.client.login.LoginController;
import com.client.login.RegisterController;
import com.client.util.PasswordUtil;
import com.messages.Message;
import com.messages.MessageType;
import com.messages.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;

import static com.messages.MessageType.CONNECTED;

public class Listener implements Runnable {

    private static final String HASCONNECTED = "has connected";

    private static String picture;
    private Socket socket;
    public String hostname;
    public int port;
    public static String username;
    /** SHA-256 해시 후 저장 — 평문 비밀번호는 보관하지 않는다. */
    private static String passwordHash;
    /** true = 회원가입, false = 로그인 */
    private final boolean isRegister;
    public ChatController controller;
    private static ObjectOutputStream oos;
    private InputStream is;
    private ObjectInputStream input;
    private OutputStream outputStream;
    Logger logger = LoggerFactory.getLogger(Listener.class);

    public Listener(String hostname, int port, String username, String password,
                    String picture, ChatController controller, boolean isRegister) {
        this.hostname = hostname;
        this.port = port;
        Listener.username = username;
        // 평문 비밀번호를 즉시 SHA-256으로 해싱하여 저장한다
        Listener.passwordHash = PasswordUtil.hash(password);
        Listener.picture = picture;
        this.controller = controller;
        this.isRegister = isRegister;
    }

    public void run() {
        try {
            socket = new Socket(hostname, port);
            outputStream = socket.getOutputStream();
            oos = new ObjectOutputStream(outputStream);
            is = socket.getInputStream();
            input = new ObjectInputStream(is);
        } catch (IOException e) {
            showError("서버에 연결할 수 없습니다.");
            logger.error("Could not Connect");
            return;
        }
        logger.info("Connection accepted " + socket.getInetAddress() + ":" + socket.getPort());

        try {
            // 로그인 또는 회원가입 메시지를 서버에 전송한다
            if (isRegister) {
                sendRegister();
            } else {
                connect();
            }
            logger.info("Auth message sent — waiting for response");

            // 서버의 인증 응답을 먼저 확인한 뒤 화면 전환 여부를 결정한다
            Message authResponse = (Message) input.readObject();
            if (authResponse == null) return;

            if (authResponse.getType() == MessageType.AUTH_FAILED) {
                // 인증 실패 → 에러 메시지 표시 후 현재 화면 유지
                logger.warn("Auth failed: " + authResponse.getMsg());
                showError(authResponse.getMsg());
                closeSocket();
                return;
            }

            // 인증 성공 → 채팅 화면으로 전환하고 첫 응답을 처리한다
            if (isRegister) {
                RegisterController.getInstance().showScene();
            } else {
                LoginController.getInstance().showScene();
            }
            handleMessage(authResponse);

            logger.info("Chat session started");
            while (socket.isConnected()) {
                Message message = (Message) input.readObject();
                if (message != null) {
                    logger.debug("Message received: " + message.getMsg()
                            + " Type: " + message.getType()
                            + " Name: " + message.getName());
                    handleMessage(message);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            controller.logoutScene();
        }
    }

    /** 수신된 메시지 타입에 따라 적절한 컨트롤러 메서드를 호출한다. */
    private void handleMessage(Message message) {
        switch (message.getType()) {
            case USER:
                controller.addToChat(message);
                break;
            case VOICE:
                controller.addToChat(message);
                break;
            case NOTIFICATION:
                controller.newUserNotification(message);
                break;
            case SERVER:
                controller.addAsServer(message);
                break;
            case CONNECTED:
                controller.setUserList(message);
                break;
            case DISCONNECTED:
                controller.setUserList(message);
                break;
            case STATUS:
                controller.setUserList(message);
                break;
        }
    }

    /** 에러 메시지를 현재 화면 (로그인 또는 회원가입) 에 표시한다. */
    private void showError(String message) {
        if (isRegister && RegisterController.getInstance() != null) {
            RegisterController.getInstance().showErrorDialog(message);
        } else {
            LoginController.getInstance().showErrorDialog(message);
        }
    }

    private void closeSocket() {
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
    }

    /** 일반 텍스트 메시지를 서버에 전송한다. */
    public static void send(String msg) throws IOException {
        Message createMessage = new Message();
        createMessage.setName(username);
        createMessage.setType(MessageType.USER);
        createMessage.setStatus(Status.AWAY);
        createMessage.setMsg(msg);
        createMessage.setPicture(picture);
        oos.writeObject(createMessage);
        oos.flush();
    }

    /** 음성 메시지를 서버에 전송한다. */
    public static void sendVoiceMessage(byte[] audio) throws IOException {
        Message createMessage = new Message();
        createMessage.setName(username);
        createMessage.setType(MessageType.VOICE);
        createMessage.setStatus(Status.AWAY);
        createMessage.setVoiceMsg(audio);
        createMessage.setPicture(picture);
        oos.writeObject(createMessage);
        oos.flush();
    }

    /** 유저 상태 변경을 서버에 전송한다. */
    public static void sendStatusUpdate(Status status) throws IOException {
        Message createMessage = new Message();
        createMessage.setName(username);
        createMessage.setType(MessageType.STATUS);
        createMessage.setStatus(status);
        createMessage.setPicture(picture);
        oos.writeObject(createMessage);
        oos.flush();
    }

    /** 비밀번호 해시를 포함한 로그인 메시지를 서버에 전송한다. */
    public static void connect() throws IOException {
        Message createMessage = new Message();
        createMessage.setName(username);
        createMessage.setType(CONNECTED);
        createMessage.setMsg(HASCONNECTED);
        createMessage.setPicture(picture);
        createMessage.setPasswordHash(passwordHash);
        oos.writeObject(createMessage);
        oos.flush();
    }

    /** 비밀번호 해시를 포함한 회원가입 메시지를 서버에 전송한다. */
    public static void sendRegister() throws IOException {
        Message createMessage = new Message();
        createMessage.setName(username);
        createMessage.setType(MessageType.REGISTER);
        createMessage.setMsg(HASCONNECTED);
        createMessage.setPicture(picture);
        createMessage.setPasswordHash(passwordHash);
        oos.writeObject(createMessage);
        oos.flush();
    }
}
