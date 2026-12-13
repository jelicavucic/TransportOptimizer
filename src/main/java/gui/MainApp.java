package gui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {
    @Override
    public void start(Stage stage) {
        MainView view = new MainView(stage);
        Scene scene = new Scene(view.getRoot(), 1200, 780);
        stage.setTitle("Transport Planner");
        stage.setScene(scene);
        stage.show();

        view.showStartDialog();
    }

    public static void main(String[] args) {
        launch(args);
    }
}