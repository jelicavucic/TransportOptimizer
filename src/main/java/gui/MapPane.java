package gui;

import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.util.function.BiConsumer;

public class MapPane {
    private final VBox root = new VBox(8);
    private final GridPane grid = new GridPane();
    private final ScrollPane scroller = new ScrollPane(grid);

    private int rows;
    private int cols;
    private BiConsumer<Integer, Integer> onCityClicked;

    public MapPane(int rows, int cols) {
        root.setStyle(Theme.card());
        root.setPadding(new Insets(12));

        grid.setHgap(8);
        grid.setVgap(8);
        grid.setPadding(new Insets(8));
        grid.setAlignment(Pos.TOP_LEFT);

        scroller.setFitToWidth(true);
        scroller.setFitToHeight(true);
        scroller.setPannable(true);
        scroller.setStyle("-fx-background: transparent; -fx-background-color: transparent;");

        root.getChildren().add(scroller);
        rebuild(rows, cols);
    }

    /** Ponovno izgradi mrežu dugmadi za date dimenzije. */
    public void rebuild(int rows, int cols) {
        this.rows = Math.max(1, rows);
        this.cols = Math.max(1, cols);

        grid.getChildren().clear();
        grid.getRowConstraints().clear();
        grid.getColumnConstraints().clear();

        // Dinamička veličina ćelije: zadrži pregledno, a ScrollPane omogući skrol za veće mreže
        double cell = Math.max(36, Math.min(120, 900.0 / Math.max(this.rows, this.cols)));

        for (int r = 0; r < this.rows; r++) {
            RowConstraints rc = new RowConstraints();
            rc.setMinHeight(cell);
            rc.setPrefHeight(cell);
            grid.getRowConstraints().add(rc);
        }
        for (int c = 0; c < this.cols; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setMinWidth(cell);
            cc.setPrefWidth(cell);
            grid.getColumnConstraints().add(cc);
        }

        for (int r = 0; r < this.rows; r++) {
            for (int c = 0; c < this.cols; c++) {
                Button b = cityButton(r, c, cell);
                grid.add(b, c, r);
                GridPane.setHalignment(b, HPos.CENTER);
            }
        }
    }

    private Button cityButton(int r, int c, double cell) {
        Button b = new Button("G_" + r + "_" + c);
        b.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        b.setPrefSize(cell, cell * 0.6);

        // Blagi “card” izgled na dugmadi
        b.setBackground(new Background(new BackgroundFill(Color.WHITE, new CornerRadii(8), Insets.EMPTY)));
        b.setBorder(new Border(new BorderStroke(
                Color.web("#c084fc"), BorderStrokeStyle.SOLID, new CornerRadii(8), new BorderWidths(1)
        )));

        b.setOnAction(e -> {
            if (onCityClicked != null) onCityClicked.accept(r, c);
        });
        return b;
    }

    /** Registruj callback koji prima (row, col) kliknutog grada. */
    public void setOnCityClicked(BiConsumer<Integer, Integer> callback) {
        this.onCityClicked = callback;
    }

    public Pane getRoot() {
        return root;
    }
}
