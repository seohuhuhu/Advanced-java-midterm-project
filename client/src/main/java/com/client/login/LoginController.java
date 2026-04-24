package com.client.login;

import com.client.chatwindow.ChatController;
import com.client.chatwindow.Listener;
import com.client.util.ResizeHelper;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.Random;
import java.util.ResourceBundle;

/**
 * 로그인 화면 컨트롤러.
 * 아이디·비밀번호 입력을 받아 서버에 로그인 요청을 전송하고,
 * 인증 결과에 따라 채팅 화면으로 전환하거나 에러를 표시한다.
 */
public class LoginController implements Initializable {

    @FXML private ImageView Defaultview;
    @FXML private ImageView Sarahview;
    @FXML private ImageView Dominicview;
    @FXML public  TextField hostnameTextfield;
    @FXML private TextField portTextfield;
    @FXML private TextField usernameTextfield;
    @FXML private PasswordField passwordField;
    @FXML private ChoiceBox imagePicker;
    @FXML private Label selectedPicture;
    public static ChatController con;
    @FXML private BorderPane borderPane;
    private double xOffset;
    private double yOffset;
    private Scene scene;

    private static LoginController instance;

    public LoginController() {
        instance = this;
    }

    public static LoginController getInstance() {
        return instance;
    }

    /** 로그인 버튼 클릭 시 입력값을 검증하고 서버에 로그인 요청을 전송한다. */
    public void loginButtonAction() throws IOException {
        String hostname = hostnameTextfield.getText();
        int port        = Integer.parseInt(portTextfield.getText());
        String username = usernameTextfield.getText().trim();
        String password = passwordField.getText();
        String picture  = selectedPicture.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showErrorDialog("아이디와 비밀번호를 입력해주세요.");
            return;
        }

        FXMLLoader fmxlLoader = new FXMLLoader(getClass().getResource("/views/ChatView.fxml"));
        Parent window = (Pane) fmxlLoader.load();
        con = fmxlLoader.<ChatController>getController();
        Listener listener = new Listener(hostname, port, username, password, picture, con, false);
        new Thread(listener).start();
        this.scene = new Scene(window);
    }

    /** 회원가입 화면으로 전환한다. */
    public void goToRegister() {
        Platform.runLater(() -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/RegisterView.fxml"));
                Parent window = loader.load();
                Stage stage = MainLauncher.getPrimaryStage();
                stage.setScene(new Scene(window));
                stage.centerOnScreen();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    /** 인증 성공 후 채팅 화면으로 전환한다. */
    public void showScene() throws IOException {
        Platform.runLater(() -> {
            Stage stage = MainLauncher.getPrimaryStage();
            stage.setResizable(true);
            stage.setWidth(1040);
            stage.setHeight(620);
            stage.setOnCloseRequest((WindowEvent e) -> {
                Platform.exit();
                System.exit(0);
            });
            stage.setScene(this.scene);
            stage.setMinWidth(800);
            stage.setMinHeight(300);
            ResizeHelper.addResizeListener(stage);
            stage.centerOnScreen();
            con.setUsernameLabel(usernameTextfield.getText().trim());
            con.setImageLabel(selectedPicture.getText());
        });
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        imagePicker.getSelectionModel().selectFirst();
        selectedPicture.textProperty().bind(imagePicker.getSelectionModel().selectedItemProperty());
        selectedPicture.setVisible(false);

        /* 창 드래그 이동 */
        borderPane.setOnMousePressed(event -> {
            xOffset = MainLauncher.getPrimaryStage().getX() - event.getScreenX();
            yOffset = MainLauncher.getPrimaryStage().getY() - event.getScreenY();
            borderPane.setCursor(Cursor.CLOSED_HAND);
        });
        borderPane.setOnMouseDragged(event -> {
            MainLauncher.getPrimaryStage().setX(event.getScreenX() + xOffset);
            MainLauncher.getPrimaryStage().setY(event.getScreenY() + yOffset);
        });
        borderPane.setOnMouseReleased(event -> {
            borderPane.setCursor(Cursor.DEFAULT);
        });

        /* 프로필 사진 선택 시 해당 이미지만 표시 */
        imagePicker.getSelectionModel().selectedItemProperty().addListener(new ChangeListener<String>() {
            @Override
            public void changed(ObservableValue<? extends String> selected, String oldPicture, String newPicture) {
                if (oldPicture != null) {
                    switch (oldPicture) {
                        case "Default":  Defaultview.setVisible(false);  break;
                        case "Dominic":  Dominicview.setVisible(false);  break;
                        case "Sarah":    Sarahview.setVisible(false);    break;
                    }
                }
                if (newPicture != null) {
                    switch (newPicture) {
                        case "Default":  Defaultview.setVisible(true);   break;
                        case "Dominic":  Dominicview.setVisible(true);   break;
                        case "Sarah":    Sarahview.setVisible(true);     break;
                    }
                }
            }
        });

        /* 배경 애니메이션 — 30개의 사각형이 무작위 방향으로 이동한다 */
        int numberOfSquares = 30;
        while (numberOfSquares > 0) {
            generateAnimation();
            numberOfSquares--;
        }
    }

    /**
     * 로그인 배경에 무작위 크기·속도·방향의 사각형 애니메이션 하나를 생성한다.
     * Timeline을 무한 반복(INDEFINITE)·자동 역재생(autoReverse)으로 설정한다.
     */
    public void generateAnimation() {
        Random rand = new Random();
        int sizeOfSquare  = rand.nextInt(50) + 1;
        int speedOfSquare = rand.nextInt(10) + 5;
        int startXPoint   = rand.nextInt(420);
        int startYPoint   = rand.nextInt(350);
        int direction     = rand.nextInt(5) + 1;

        KeyValue moveXAxis = null;
        KeyValue moveYAxis = null;
        Rectangle r1       = null;

        switch (direction) {
            case 1: // 왼쪽 → 오른쪽
                r1 = new Rectangle(0, startYPoint, sizeOfSquare, sizeOfSquare);
                moveXAxis = new KeyValue(r1.xProperty(), 350 - sizeOfSquare);
                break;
            case 2: // 위 → 아래
                r1 = new Rectangle(startXPoint, 0, sizeOfSquare, sizeOfSquare);
                moveYAxis = new KeyValue(r1.yProperty(), 420 - sizeOfSquare);
                break;
            case 3: // 대각선 (왼쪽 위 → 오른쪽 아래)
                r1 = new Rectangle(startXPoint, 0, sizeOfSquare, sizeOfSquare);
                moveXAxis = new KeyValue(r1.xProperty(), 350 - sizeOfSquare);
                moveYAxis = new KeyValue(r1.yProperty(), 420 - sizeOfSquare);
                break;
            case 4: // 아래 → 위
                r1 = new Rectangle(startXPoint, 420 - sizeOfSquare, sizeOfSquare, sizeOfSquare);
                moveYAxis = new KeyValue(r1.xProperty(), 0);
                break;
            case 5: // 오른쪽 → 왼쪽
                r1 = new Rectangle(420 - sizeOfSquare, startYPoint, sizeOfSquare, sizeOfSquare);
                moveXAxis = new KeyValue(r1.xProperty(), 0);
                break;
            default:
                break;
        }

        r1.setFill(Color.web("#F89406"));
        r1.setOpacity(0.1);

        KeyFrame keyFrame = new KeyFrame(Duration.millis(speedOfSquare * 1000), moveXAxis, moveYAxis);
        Timeline timeline = new Timeline();
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.setAutoReverse(true);
        timeline.getKeyFrames().add(keyFrame);
        timeline.play();
        borderPane.getChildren().add(borderPane.getChildren().size() - 1, r1);
    }

    /** 애플리케이션을 종료한다. */
    public void closeSystem() {
        Platform.exit();
        System.exit(0);
    }

    /** 창을 최소화한다. */
    public void minimizeWindow() {
        MainLauncher.getPrimaryStage().setIconified(true);
    }

    /** 경고 다이얼로그를 표시한다. */
    public void showErrorDialog(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("알림");
            alert.setHeaderText(message);
            alert.showAndWait();
        });
    }
}
