package com.server;

import com.messages.User;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 채팅봇 명령어 처리 클래스.
 * 명령어 이름과 실행 전략을 Map으로 관리하며, 새 명령어 추가 시 registerCommands()에만 한 줄 추가하면 된다.
 */
public class CommandHandler {

    private static CommandHandler instance;

    /** 명령어 이름 → 실행 전략 매핑 */
    private final Map<String, BotCommand> commands = new HashMap<>();

    private CommandHandler() {
        registerCommands();
    }

    public static synchronized CommandHandler getInstance() {
        if (instance == null) {
            instance = new CommandHandler();
        }
        return instance;
    }

    /** 모든 명령어를 람다로 등록한다. */
    private void registerCommands() {

        commands.put("help", args ->
                "=== 봇 명령어 목록 ===\n" +
                "/help   - 명령어 목록\n" +
                "/time   - 서버 현재 시각\n" +
                "/users  - 접속 중인 유저 목록\n" +
                "/count  - 현재 접속자 수\n" +
                "/echo [텍스트] - 텍스트 반복\n" +
                "/reverse [텍스트] - 텍스트 뒤집기\n" +
                "/encrypt [비밀키] [텍스트] - AES 암호화\n" +
                "/decrypt [비밀키] [암호문] - AES 복호화"
        );

        commands.put("time", args -> {
            String now = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            return "🕐 서버 시각: " + now;
        });

        commands.put("count", args -> {
            int count = UserRegistry.getInstance().getUserCount();
            return "👥 현재 접속자: " + count + "명";
        });

        commands.put("users", args -> {
            Collection<User> users = UserRegistry.getInstance().getUsers();
            if (users.isEmpty()) {
                return "접속 중인 유저가 없습니다.";
            }
            String userList = users.stream()
                    .map(u -> "• " + u.getName() + " [" + u.getStatus() + "]")
                    .collect(Collectors.joining("\n"));
            return "=== 접속 중인 유저 ===\n" + userList;
        });

        commands.put("echo", args -> {
            if (args.isEmpty()) return "[echo] 반복할 텍스트를 입력하세요. 예) /echo 안녕";
            return "🔁 " + args;
        });

        commands.put("reverse", args -> {
            if (args.isEmpty()) return "[reverse] 뒤집을 텍스트를 입력하세요. 예) /reverse hello";
            return "🔄 " + new StringBuilder(args).reverse().toString();
        });

        commands.put("encrypt", args -> {
            String[] parts = args.split(" ", 2);
            if (parts.length < 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
                return "[encrypt] 사용법: /encrypt [비밀키] [텍스트]  예) /encrypt mykey 안녕하세요";
            }
            try {
                String encrypted = AESCipher.encrypt(parts[1], parts[0]);
                return "🔒 AES 암호화 완료:\n" + encrypted;
            } catch (Exception e) {
                return "[encrypt] 암호화 실패: " + e.getMessage();
            }
        });

        commands.put("decrypt", args -> {
            String[] parts = args.split(" ", 2);
            if (parts.length < 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
                return "[decrypt] 사용법: /decrypt [비밀키] [암호문]  예) /decrypt mykey [암호문]";
            }
            try {
                String decrypted = AESCipher.decrypt(parts[1], parts[0]);
                return "🔓 AES 복호화 완료: " + decrypted;
            } catch (Exception e) {
                return "[decrypt] 복호화 실패 - 키가 틀렸거나 잘못된 암호문입니다.";
            }
        });
    }

    /**
     * 입력된 메시지가 명령어인지 확인하고, 맞으면 봇 응답을 반환한다.
     * 명령어가 아니면 Optional.empty()를 반환한다.
     */
    public Optional<String> handle(String message) {
        if (message == null || !message.startsWith("/")) {
            return Optional.empty();
        }

        String[] parts = message.trim().substring(1).split(" ", 2);
        String command = parts[0].toLowerCase();
        String args = parts.length > 1 ? parts[1] : "";

        BotCommand botCommand = commands.get(command);
        if (botCommand == null) {
            return Optional.of("❓ 알 수 없는 명령어: /" + command + "  (도움말: /help)");
        }

        return Optional.of(botCommand.execute(args));
    }

    /** 명령어를 동적으로 추가한다. */
    public void registerCommand(String name, BotCommand command) {
        commands.put(name.toLowerCase(), command);
    }
}
