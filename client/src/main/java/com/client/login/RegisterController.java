package com.client.login;

import com.client.chatwindow.ChatController;
import com.client.chatwindow.Listener;
import com.client.util.ResizeHelper;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * 회원가입 화면 컨트롤러.
 * 아이디 / 비밀번호 / 비밀번호 확인을 검증한 뒤 서버에 REGISTER 메시지를 전송한다.
 */
public class RegisterController implements Initializable {

    @FXML private TextField usernameTextfield;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML public  TextField hostnameTextfield;
    @FXML private TextField portTextfield;
    @FXML private BorderPane borderPane;

    private Scene chatScene;
    private static RegisterController instance;

    public RegisterController() {
        instance = this;
    }

    public static RegisterController getInstance() {
        return instance;
    }

    /** 회원가입 버튼 클릭 시 호출된다. */
    public void registerButtonAction() throws IOException {
        String username        = usernameTextfield.getText().trim();
        String password        = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // 빈 값 검증
        if (username.isEmpty() || password.isEmpty()) {
            showErrorDialog("아이디와 비밀번호를 입력해주세요.");
            return;
        }

        // 비밀번호 일치 확인
        if (!password.equals(confirmPassword)) {
            showErrorDialog("비밀번호가 일치하지 않습니다.");
            return;
        }

        String hostname = hostnameTextfield.getText();
        int port = Integer.parseInt(portTextfield.getText());

        // ChatView 미리 로드 — 인증 성공 후 showScene()에서 화면 전환에 사용한다
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/ChatView.fxml"));
        Parent window = (Pane) loader.load();
        ChatController con = loader.getController();
        LoginController.con = con;

        Listener listener = new Listener(hostname, port, username, password, "Default", con, true);
        new Thread(listener).start();
        this.chatScene = new Scene(window);
    }

    /** 인증 성공 후 채팅 화면으로 전환한다. */
    public void showScene() {
        Platform.runLater(() -> {
            Stage stage = (Stage) usernameTextfield.getScene().getWindow();
            stage.setResizable(true);
            stage.setWidth(1040);
            stage.setHeight(620);
            stage.setOnCloseRequest((WindowEvent e) -> {
                Platform.exit();
                System.exit(0);
            });
            stage.setScene(chatScene);
            stage.setMinWidth(800);
            stage.setMinHeight(300);
            ResizeHelper.addResizeListener(stage);
            stage.centerOnScreen();
            LoginController.con.setUsernameLabel(usernameTextfield.getText().trim());
            LoginController.con.setImageLabel("Default");
        });
    }

    /** 로그인 화면으로 돌아간다. */
    public void goToLogin() {
        Platform.runLater(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/LoginView.fxml"));
                Parent window = loader.load();
                Stage stage = (Stage) borderPane.getScene().getWindow();
                stage.setScene(new Scene(window));
                stage.centerOnScreen();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    /** 에러 다이얼로그를 표시한다. */
    public void showErrorDialog(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("알림");
            alert.setHeaderText(message);
            alert.showAndWait();
        });
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        /* 창 드래그 이동 */
        borderPane.setOnMousePressed(event -> {
            borderPane.setCursor(Cursor.CLOSED_HAND);
        });
        borderPane.setOnMouseReleased(event -> {
            borderPane.setCursor(Cursor.DEFAULT);
        });
    }

    public void closeSystem() {
        Platform.exit();
        System.exit(0);
    }

    public void minimizeWindow() {
        MainLauncher.getPrimaryStage().setIconified(true);
    }
}
