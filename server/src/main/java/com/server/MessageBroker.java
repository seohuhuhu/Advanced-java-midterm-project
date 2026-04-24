package com.server;

import com.messages.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * 메시지 브로드캐스트를 Producer-Consumer 패턴으로 처리하는 브로커.
 *
 * Producer: Handler 스레드가 produce()로 메시지를 큐에 넣는다.
 * Consumer: 단일 백그라운드 스레드가 큐에서 메시지를 꺼내 전체 클라이언트에게 전송한다.
 *
 * take()는 큐가 빌 때 자동으로 블로킹되므로 CPU를 낭비하지 않는다.
 */
public class MessageBroker {

    private static final Logger logger = LoggerFactory.getLogger(MessageBroker.class);
    private static MessageBroker instance;

    private final BlockingQueue<BroadcastTask> queue = new LinkedBlockingQueue<>();

    private MessageBroker() {
        startConsumer();
    }

    public static synchronized MessageBroker getInstance() {
        if (instance == null) {
            instance = new MessageBroker();
        }
        return instance;
    }

    /** Consumer 스레드를 시작한다. 서버 종료 시 함께 종료되도록 데몬 스레드로 설정한다. */
    private void startConsumer() {
        Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "MessageConsumer-Thread");
            t.setDaemon(true);
            return t;
        }).execute(() -> {
            logger.info("MessageConsumer 스레드 시작");
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    // 큐가 빌 때까지 블로킹 대기 후 꺼내서 브로드캐스트
                    BroadcastTask task = queue.take();
                    task.broadcast();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
    }

    /**
     * 메시지를 큐에 추가한다 (Producer).
     * Handler 스레드에서 호출되며 큐에 넣은 뒤 즉시 반환한다.
     *
     * @param message 브로드캐스트할 메시지
     * @param writers 현재 접속 중인 클라이언트 스트림
     */
    public void produce(Message message, Set<ObjectOutputStream> writers) {
        // writers 스냅샷을 찍어 저장 — 이후 writers가 변경되어도 영향 없음
        queue.offer(new BroadcastTask(message, new HashSet<>(writers)));
    }

    /** 현재 큐에 대기 중인 메시지 수를 반환한다. */
    public int getQueueSize() {
        return queue.size();
    }

    // ─────────────────────────────────────────────────────────────────────────

    /**
     * 브로드캐스트 작업 단위.
     * 메시지와 전송 대상 writers 스냅샷을 묶어 큐에 저장한다.
     */
    static class BroadcastTask {

        private final Message message;
        private final Set<ObjectOutputStream> writerSnapshot;

        BroadcastTask(Message message, Set<ObjectOutputStream> writers) {
            this.message        = message;
            this.writerSnapshot = writers;
        }

        /** 모든 클라이언트에게 메시지를 전송한다. 연결이 끊긴 클라이언트는 무시한다. */
        void broadcast() {
            for (ObjectOutputStream writer : writerSnapshot) {
                try {
                    writer.writeObject(message);
                    writer.reset();
                } catch (IOException e) {
                    logger.debug("브로드캐스트 실패 (연결 끊김): " + e.getMessage());
                }
            }
        }
    }
}
