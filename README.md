# Java-Chat-System 

## 프로그램 개요

JavaFX 기반의 실시간 멀티클라이언트 채팅 애플리케이션입니다.  
기존 오픈소스 채팅 프로젝트를 클론하여 아래 다섯 가지 기능을 새롭게 설계·구현하였습니다.

1. **회원가입 / 로그인 시스템** — SHA-256 비밀번호 해싱, 파일 기반 자격증명 저장
2. **채팅봇 명령어 시스템** — `/help`, `/time`, `/encrypt` 등 서버 봇 자동 응답
3. **AES-128-CBC 암호화** — `javax.crypto.Cipher` 기반 실제 암호화
4. **Observer 패턴** — 유저 접속/퇴장 이벤트를 등록된 관찰자에게 자동 전파
5. **Producer-Consumer 패턴** — `LinkedBlockingQueue`로 메시지 브로드캐스트를 비동기 처리

---

## 사용한 주요 자바 개념

| 개념 | 적용 파일 | 설명 |
|------|-----------|------|
| **함수형 인터페이스 / 람다** | `BotCommand.java`, `CommandHandler.java` | `@FunctionalInterface`로 명령어 전략을 람다로 등록 |
| **Stream API** | `CommandHandler.java` | `/users` 명령어에서 `stream().map().collect()`로 유저 목록 가공 |
| **제네릭 (Generics)** | `CommandHandler.java`, `UserRegistry.java` | `Map<String, BotCommand>`, `ConcurrentHashMap<String, User>` |
| **디자인 패턴 - Strategy** | `BotCommand` + `CommandHandler` | 명령어마다 다른 실행 전략을 인터페이스로 캡슐화 |
| **디자인 패턴 - Singleton** | `CommandHandler`, `UserRegistry`, `ChatEventPublisher`, `MessageBroker`, `UserCredentialStore` | 서버 전체에서 단일 인스턴스 공유 |
| **디자인 패턴 - Observer** | `ChatObserver`, `ChatEventPublisher`, `ServerLogger` | 유저 이벤트를 Subject→Observer 구조로 전파 |
| **멀티스레드 - ExecutorService** | `Server.java` | `Executors.newFixedThreadPool(50)`으로 스레드 풀 관리 |
| **멀티스레드 - BlockingQueue** | `MessageBroker.java` | `LinkedBlockingQueue`로 Producer-Consumer 비동기 브로드캐스트 |
| **스레드 안전 컬렉션** | `Server.java`, `UserRegistry.java`, `ChatEventPublisher.java` | `CopyOnWriteArraySet`, `ConcurrentHashMap`, `CopyOnWriteArrayList` |
| **volatile** | `ServerLogger.java` | 여러 스레드에서 카운터를 읽고 쓸 때 메모리 가시성 보장 |
| **Optional** | `CommandHandler.java`, `Server.java` | 명령어 응답의 null 안전 처리 |
| **인터페이스 추상화** | `Message.java` | `setUserlist(HashMap)` → `setUserlist(Map)`으로 상위 타입 추상화 |
| **SHA-256 해싱** | `PasswordUtil.java` | `MessageDigest`로 비밀번호를 단방향 해시 → 평문 비밀번호 비전송 |
| **AES-128-CBC 암호화** | `AESCipher.java` | `javax.crypto.Cipher` 표준 라이브러리로 실제 암호화 구현 |
| **SecureRandom / IV** | `AESCipher.java` | 암호학적으로 안전한 난수로 초기화 벡터(IV) 생성 |
| **Base64 인코딩** | `AESCipher.java` | 바이너리 암호문을 채팅창에 표시 가능한 문자열로 변환 |
| **Caesar Cipher 알고리즘** | `CaesarCipher.java` | 한글(0xAC00~0xD7A3) + 영어 알파벳에 모듈러 연산 적용 |
| **Properties 파일 I/O** | `UserCredentialStore.java` | `java.util.Properties`로 자격증명을 파일에 영속 저장 |

---

## 클래스 구성

```
JavaFX-Chat-master/
├── server/
│   └── src/main/java/com/
│       ├── server/
│       │   ├── Server.java               ← 서버 메인 (스레드 풀, 로그인/회원가입, 봇, Observer, Broker)
│       │   ├── BotCommand.java           ← [신규] 함수형 인터페이스 (Strategy 패턴)
│       │   ├── CommandHandler.java       ← [신규] 명령어 등록·실행 (싱글톤 + 람다)
│       │   ├── UserRegistry.java         ← [신규] 유저 관리 싱글톤 (ConcurrentHashMap)
│       │   ├── UserCredentialStore.java  ← [신규] 회원가입/로그인 자격증명 저장 (Properties)
│       │   ├── AESCipher.java            ← [신규] AES-128-CBC 암호화/복호화
│       │   ├── CaesarCipher.java         ← [신규] Caesar Cipher 알고리즘 (비교용)
│       │   ├── ChatObserver.java         ← [신규] Observer 인터페이스
│       │   ├── ChatEventPublisher.java   ← [신규] Observer Subject (싱글톤)
│       │   ├── ServerLogger.java         ← [신규] Observer 구현체 (접속/퇴장 로깅)
│       │   └── MessageBroker.java        ← [신규] Producer-Consumer 브로드캐스트 브로커
│       ├── messages/
│       │   ├── Message.java              ← 메시지 직렬화 객체 (passwordHash 필드 추가)
│       │   ├── MessageType.java          ← 메시지 타입 enum (AUTH_FAILED, REGISTER 추가)
│       │   ├── Status.java               ← 유저 상태 enum
│       │   └── User.java                 ← 유저 정보 객체
│       └── exception/
│           └── DuplicateUsernameException.java
│
└── client/
    └── src/main/java/com/
        ├── client/
        │   ├── chatwindow/
        │   │   ├── ChatController.java   ← 채팅 화면 컨트롤러 (우클릭 복사 기능 추가)
        │   │   ├── Listener.java         ← 서버 메시지 수신 (로그인/회원가입 분기 추가)
        │   │   └── CellRenderer.java     ← 유저 목록 렌더러
        │   ├── login/
        │   │   ├── LoginController.java  ← 로그인 화면 컨트롤러
        │   │   ├── RegisterController.java ← [신규] 회원가입 화면 컨트롤러
        │   │   └── MainLauncher.java     ← JavaFX 진입점
        │   └── util/
        │       └── PasswordUtil.java     ← [신규] SHA-256 비밀번호 해싱 유틸리티
        └── messages/                     ← 서버와 공유하는 메시지 클래스
    └── src/main/resources/views/
        ├── LoginView.fxml                ← 로그인 화면 (회원가입 버튼 추가)
        └── RegisterView.fxml             ← [신규] 회원가입 화면
```

---

## 실행 방법

### Step 1 — Liberica JDK Full Edition 설치

이 프로젝트는 **JavaFX가 포함된 JDK** 가 필요합니다.  
Oracle JDK / OpenJDK는 JavaFX가 빠져 있어 실행이 안 되므로 반드시 아래 링크에서 **Liberica JDK Full** 을 설치해야 합니다.

1. 다운로드 페이지 접속: **https://bell-sw.com/pages/downloads/**
2. 버전 선택: `JDK 21 LTS` 또는 `JDK 17 LTS` 권장
3. Package 항목에서 반드시 **Full JDK** 선택 (Standard JDK ❌)
4. Windows `.msi` 설치 파일 다운로드 후 실행
5. java가 없다면 java도 추가로 설치
   1) https://adoptium.net/ 에서 JDK 21 다운로드
   2) 설치 시 "Add to PATH" 옵션 체크
   3) 터미널 재시작 후 java -version 재시도

설치 확인:
```powershell
java -version
# 출력 예시: OpenJDK version "21.0.x" ... Liberica
```

---

### Step 2 — Maven 설치

Maven이 없으면 빌드가 안 됩니다.

1. 다운로드: **https://maven.apache.org/download.cgi**
2. `Binary zip archive` 다운로드 (예: `apache-maven-3.9.x-bin.zip`)
3. 압축 해제 후 원하는 폴더에 저장 (예: `C:\maven`)
4. 환경 변수 등록:
   - 윈도우 검색 → **시스템 환경 변수 편집** → **환경 변수**
   - **시스템 변수** → **새로 만들기**: `MAVEN_HOME` = `C:\maven`
   - **Path** 편집 → **새로 만들기**: `%MAVEN_HOME%\bin`
5. 터미널 재시작 후 확인:
```powershell
mvn -version
# 출력 예시: Apache Maven 3.9.x
```

---

### Step 3 — 프로젝트 클론

```powershell
git clone https://github.com/seohuhuhu/Advanced-java-midterm-project.git
cd Advanced-java-midterm-project
```

Git이 없다면 https://git-scm.com 에서 설치하거나, GitHub 페이지에서 **Code → Download ZIP** 으로 다운로드해도 됩니다.

---

### Step 4 — JAVA_HOME 설정 및 빌드

터미널을 열 때마다 JAVA_HOME을 Liberica JDK 경로로 지정해야 합니다.

**Liberica JDK 설치 경로 확인 방법:**
- 윈도우 탐색기에서 `C:\Program Files\BellSoft\` 폴더 열기
- 설치된 폴더 이름 확인 (예: `LibericaJDK-21-Full`, `LibericaJDK-17-Full` 등)

```powershell
# ↓ 본인 PC의 Liberica JDK 설치 경로로 변경
$env:JAVA_HOME = "C:\Program Files\BellSoft\LibericaJDK-21-Full"   # ← 여기 수정
$env:PATH = "$env:JAVA_HOME\bin;" + $env:PATH

# 설정 확인 (Liberica 가 출력되면 정상)
java -version

# 빌드
mvn clean package
```

> **빌드 성공 확인:** `BUILD SUCCESS` 메시지가 출력되면 됩니다.

---

### Step 5 — 서버 실행

```powershell
java -jar server\target\server-1.0-SNAPSHOT-jar-with-dependencies.jar
```

서버가 정상 실행되면 아래와 같은 로그가 출력됩니다:
```
채팅 서버 시작 | 포트: 9001
Observer 등록 완료
MessageBroker 초기화 완료
UserCredentialStore 초기화 완료
```

> 서버를 실행한 폴더에 `users.properties` 파일이 자동 생성되며, 회원가입한 유저의 아이디와 SHA-256 해시가 저장됩니다.

---

### Step 6 — 클라이언트 실행

**새 터미널**을 열고 실행합니다. (서버 터미널은 그대로 유지)

```powershell
# ↓ Step 4 와 동일하게 본인 경로로 변경
$env:JAVA_HOME = "C:\Program Files\BellSoft\LibericaJDK-21-Full"   # ← 여기 수정
$env:PATH = "$env:JAVA_HOME\bin;" + $env:PATH
java -jar client\target\client-1.0-SNAPSHOT-jar-with-dependencies.jar
```

여러 명이 채팅하려면 새 터미널을 열어서 클라이언트 명령어를 반복 실행하면 됩니다.

---

### 처음 실행 시 순서

```
1. 클라이언트 실행
2. 회원가입 버튼 클릭 → 아이디 / 비밀번호 입력 → 회원가입
3. 이후 로그인 버튼으로 접속
4. Hostname: localhost / Port: 9001 (같은 PC에서 테스트 시)
```

> 다른 PC에서 접속할 경우 Hostname에 서버 PC의 IP 주소를 입력합니다.  
> IP 확인: 서버 PC에서 `ipconfig` 실행 → IPv4 주소 확인

---

### 자주 발생하는 오류

| 오류 | 원인 | 해결 |
|------|------|------|
| `Error: JavaFX runtime components are missing` | JavaFX 미포함 JDK 사용 | Liberica JDK **Full** 버전으로 재설치 |
| `No compiler is provided` | JAVA_HOME이 JRE를 가리킴 | JAVA_HOME을 Liberica JDK 경로로 변경 |
| `Could not connect to server` | 서버가 실행 중이 아님 | 서버 먼저 실행 후 클라이언트 실행 |
| `mvn: command not found` | Maven PATH 미등록 | Step 2의 환경 변수 설정 재확인 |
| `BUILD FAILURE` | 빌드 중 서버 JAR 실행 중 | 서버 종료 후 다시 빌드 |

---

## 주요 기능 설명

### 기존 기능 (원본 프로젝트)

- 멀티클라이언트 실시간 채팅
- 유저 프로필 사진 선택
- 온라인 / 자리비움 / 바쁨 상태 표시
- 음성 메시지 전송
- 접속/퇴장 알림 트레이 노티피케이션

---

### 신규 구현 기능 ① — 회원가입 / 로그인 시스템

로그인 화면과 회원가입 화면을 분리하여 직관적인 인증 흐름을 구현하였습니다.

```
[로그인 화면]
  로그인 버튼  → 아이디 + 비밀번호 검증
               - 미등록 아이디 → "먼저 회원가입을 해주세요" 에러
               - 비밀번호 불일치 → "비밀번호가 올바르지 않습니다" 에러
               - 성공 → 채팅 화면 입장
  회원가입 버튼 → 회원가입 화면으로 이동

[회원가입 화면]
  회원가입 버튼 → 아이디 + 비밀번호 + 비밀번호 확인 검증
               - 비밀번호 불일치 → 클라이언트에서 즉시 에러
               - 아이디 중복 → "이미 사용 중인 아이디" 에러
               - 성공 → 채팅 화면 바로 입장
  로그인으로 버튼 → 로그인 화면으로 돌아가기
```

**보안 처리:**
- 클라이언트는 비밀번호를 SHA-256으로 해싱한 뒤에만 서버로 전송 → 평문 비밀번호 네트워크 비전송
- 서버는 `users.properties`에 해시값만 저장 → 파일이 노출되어도 원본 비밀번호 복원 불가

---

### 신규 구현 기능 ② — 채팅봇 명령어 시스템

채팅창에 `/명령어`를 입력하면 서버 봇이 자동으로 응답합니다.

| 명령어 | 기능 |
|--------|------|
| `/help` | 사용 가능한 명령어 목록 출력 |
| `/time` | 서버 현재 시각 출력 |
| `/users` | 현재 접속 중인 유저 목록 및 상태 출력 |
| `/count` | 현재 접속자 수 출력 |
| `/echo [텍스트]` | 입력한 텍스트 그대로 반복 |
| `/reverse [텍스트]` | 입력한 텍스트 뒤집기 |
| `/encrypt [비밀키] [텍스트]` | AES-128-CBC로 텍스트 암호화 |
| `/decrypt [비밀키] [암호문]` | AES-128-CBC로 암호문 복호화 |

**설계:** `BotCommand` (`@FunctionalInterface`) + `CommandHandler` (Singleton)  
→ Strategy 패턴으로 각 명령어를 람다로 등록하여 새 명령어 추가 시 기존 코드 수정 불필요

---

### 신규 구현 기능 ③ — AES-128-CBC 암호화

`javax.crypto.Cipher`를 활용한 실제 암호화 기능입니다.

**사용 예시:**

```
# 1. 암호화 (키: mykey, 평문: 안녕하세요)
/encrypt mykey 안녕하세요

# 봇 응답 예시
[봇] 🔒 AES 암호화 완료: OdzrIQ2YNCfzcZyzrm+3VGIYDCCBAG3a2/5AVgfDOdc=

# 2. 복호화 — /decrypt [암호화할 때 쓴 키] [암호문]
/decrypt mykey OdzrIQ2YNCfzcZyzrm+3VGIYDCCBAG3a2/5AVgfDOdc=

# 봇 응답 예시
[봇] 🔓 AES 복호화 완료: 안녕하세요
```

> 💡 암호문에 공백이 없으므로 키와 암호문 사이 띄어쓰기 한 칸만 구분하면 됩니다.  
> 암호문을 복사할 때는 말풍선 우클릭 → `📋 텍스트 복사` 기능을 활용하세요.

- 키가 다르면 복호화 실패 → 실제 보안 동작 확인 가능
- 매번 다른 IV(초기화 벡터)를 사용하므로 동일한 평문도 암호화할 때마다 결과가 달라짐

**Caesar Cipher와의 비교:**

| | Caesar Cipher | AES-128-CBC |
|--|---------------|-------------|
| 방식 | 문자 단순 치환 | 수학적 블록 암호화 |
| 보안성 | 패턴 분석으로 즉시 해독 가능 | 키 없이 해독 불가 |
| 실사용 | 알고리즘 이해용 예시 | 실제 보안 표준 |

---

### 신규 구현 기능 ④ — Observer 패턴 (유저 이벤트 알림)

유저가 접속하거나 퇴장할 때 이벤트를 발행하고, 등록된 관찰자들이 자동으로 통보받는 구조입니다.

```
[Handler] → publisher.notifyUserJoined(user)
               ↓
         ChatEventPublisher (Subject / Singleton)
               ↓  forEach → onUserJoined()
         ServerLogger (Observer) → 타임스탬프 + 통계 로깅
```

- 새로운 관찰자 추가 시 `publisher.register(new 관찰자())` 한 줄만 추가하면 됨 (개방-폐쇄 원칙)

---

### 신규 구현 기능 ⑤ — Producer-Consumer 패턴 (비동기 메시지 브로드캐스트)

메시지 전송을 Handler 스레드에서 분리하여 Consumer 스레드가 독립적으로 처리합니다.

```
[Handler Thread (Producer)]
    broker.produce(msg, writers)  →  LinkedBlockingQueue
                                           ↓  queue.take() (자동 블로킹)
                               [MessageConsumer Thread (Consumer)]
                                    BroadcastTask.broadcast()
                                    → 모든 클라이언트에 전송
```

- `queue.take()`는 큐가 빌 때 자동 블로킹 → CPU 낭비 없이 대기
- `writers` 스냅샷을 큐에 저장 → 브로드캐스트 중 접속자 변동에 영향받지 않음

---

### 신규 구현 기능 ⑥ — 채팅 메시지 우클릭 복사

채팅 말풍선 클릭 → 우클릭 → `📋 텍스트 복사`로 메시지를 클립보드에 복사합니다.  
암호화된 Base64 텍스트를 `/decrypt` 명령어에 바로 붙여넣기 할 때 유용합니다.

---

## 본인이 구현한 부분

**`PasswordUtil.java`**  
`MessageDigest.getInstance("SHA-256")`으로 비밀번호를 단방향 해싱하는 유틸리티 클래스입니다. 평문 비밀번호는 클라이언트 메모리에서 즉시 해시로 변환되며, 네트워크에는 해시값만 전송됩니다.

**`UserCredentialStore.java`**  
회원가입/로그인 자격증명을 `users.properties` 파일에 영속 저장하는 싱글톤 클래스입니다. `register()`는 아이디 중복을 검사하고, `login()`은 저장된 해시와 비교합니다. 서버 재시작 후에도 기존 계정이 유지됩니다.

**`RegisterController.java` + `RegisterView.fxml`**  
회원가입 전용 화면입니다. 비밀번호 확인 필드로 오입력을 방지하고, 서버 응답(성공/실패)에 따라 채팅 화면으로 전환하거나 에러 다이얼로그를 표시합니다.

**`BotCommand.java`**  
`@FunctionalInterface`로 선언한 Strategy 인터페이스입니다. 각 명령어의 실행 로직을 람다 표현식으로 정의할 수 있도록 합니다.

**`CommandHandler.java`**  
`Map<String, BotCommand>`에 명령어를 람다로 등록하고, 유저 입력이 들어오면 해당 명령어를 찾아 실행하는 싱글톤 클래스입니다. Stream API로 유저 목록을 가공하고, `Optional`로 null을 안전하게 처리합니다.

**`UserRegistry.java`**  
`ConcurrentHashMap`으로 멀티스레드 환경에서 안전하게 유저를 관리하는 싱글톤 클래스입니다.

**`AESCipher.java`**  
`javax.crypto.Cipher`로 AES-128-CBC 암호화/복호화를 구현한 유틸리티 클래스입니다. `SecureRandom`으로 매 암호화마다 새로운 IV를 생성합니다.

**`CaesarCipher.java`**  
한글 유니코드 범위(0xAC00~0xD7A3)와 영어 알파벳에 모듈러 연산을 적용한 문자 치환 알고리즘입니다.

**`ChatObserver.java` / `ChatEventPublisher.java` / `ServerLogger.java`**  
Observer 패턴 구현체입니다. `CopyOnWriteArrayList`로 멀티스레드 환경에서 안전하게 옵저버를 관리합니다.

**`MessageBroker.java`**  
`LinkedBlockingQueue`와 단일 Consumer 스레드로 메시지 브로드캐스트를 비동기 처리하는 싱글톤 클래스입니다.

**`Server.java` 수정**
- `new Thread().start()` → `ExecutorService` 스레드 풀
- `HashSet` → `CopyOnWriteArraySet`
- 로그인/회원가입 분기 처리 (`REGISTER` / `CONNECTED` 타입)
- `ChatEventPublisher`, `MessageBroker`, `UserCredentialStore` 연동

**`LoginController.java` 수정** — 회원가입 화면 전환 버튼 추가  
**`Listener.java` 수정** — 로그인/회원가입 분기, AUTH_FAILED 처리  
**`ChatController.java` 수정** — 우클릭 복사 ContextMenu 추가  
**`Message.java` 수정** — `passwordHash` 필드 추가, `setUserlist(Map)` 타입 추상화

---

## AI 활용 여부 및 활용 범위 (바이브코딩)

본 프로젝트는 **Claude (Anthropic)** AI를 활용하여 개발하였습니다.

**AI가 수행한 작업:**
- 프로젝트 빌드 오류 원인 분석 및 해결 (JDK 버전, JavaFX 누락, slf4j 버전 등)
- 신규 파일 전체 코드 작성 (회원가입/로그인, 봇 명령어, 암호화, Observer, Producer-Consumer)
- 기존 파일 리팩토링 (Server.java, LoginController.java, Listener.java 등)
- 자바 개념 설계 방향 제안

**본인이 판단하고 결정한 부분:**
- 추가할 기능 선택 (회원가입/로그인 분리, 채팅봇, AES 암호화, Observer, Producer-Consumer)
- Caesar Cipher에서 AES로 교체 결정
- 로그인/회원가입 화면 분리 결정
- 전체 프로젝트 구조 이해 및 제출

---

## 원본 프로젝트

본 프로젝트는 아래 오픈소스를 클론하여 기능을 추가하였습니다.

**원본 URL:** https://github.com/DomHeal/JavaFX-Chat
