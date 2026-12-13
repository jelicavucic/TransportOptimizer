package gui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.util.Optional;

public class StartDialog {

    // Alternativa 1: Obična klasa umjesto record
    public static class GridSize {
        public final int rows;
        public final int cols;

        public GridSize(int rows, int cols) {
            this.rows = rows;
            this.cols = cols;
        }

        public int rows() { return rows; }
        public int cols() { return cols; }
    }

    public static Optional<GridSize> show() {
        Dialog<GridSize> dialog = new Dialog<>();
        dialog.setTitle("Dimenzije mape");
        dialog.setHeaderText("Unesi broj redova i kolona");

        ButtonType okType = new ButtonType("Kreni", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okType, ButtonType.CANCEL);

        TextField rows = new TextField();
        rows.setPromptText("Redovi ");
        TextField cols = new TextField();
        cols.setPromptText("Kolone ");

        GridPane gp = new GridPane();
        gp.setHgap(10);
        gp.setVgap(10);
        gp.setPadding(new Insets(10));
        gp.add(new Label("Redovi:"), 0, 0);
        gp.add(rows, 1, 0);
        gp.add(new Label("Kolone:"), 0, 1);
        gp.add(cols, 1, 1);

        dialog.getDialogPane().setContent(gp);

        dialog.setResultConverter(btn -> {
            if (btn == okType) {
                try {
                    int r = Integer.parseInt(rows.getText().trim());
                    int c = Integer.parseInt(cols.getText().trim());
                    if (r <= 0 || c <= 0) throw new NumberFormatException();
                    return new GridSize(r, c);
                } catch (Exception e) {
                    return null;
                }
            }
            return null;
        });

        return dialog.showAndWait();
    }
}