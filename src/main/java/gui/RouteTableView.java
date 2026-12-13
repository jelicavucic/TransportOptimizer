package gui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

public class RouteTableView {
    private final TableView<RouteRow> table = new TableView<>();
    private final ObservableList<RouteRow> items = FXCollections.observableArrayList();
    private final ScrollPane scrollPane = new ScrollPane();
    private final Label summaryLabel = new Label();
    private final VBox container = new VBox(5);

    public RouteTableView() {
        TableColumn<RouteRow, String> colFrom = new TableColumn<>("Od");
        colFrom.setCellValueFactory(new PropertyValueFactory<>("from"));
        colFrom.setMinWidth(80);
        colFrom.setPrefWidth(80);

        TableColumn<RouteRow, String> colTo = new TableColumn<>("Do");
        colTo.setCellValueFactory(new PropertyValueFactory<>("to"));
        colTo.setMinWidth(80);
        colTo.setPrefWidth(80);

        TableColumn<RouteRow, String> colDep = new TableColumn<>("Polazak");
        colDep.setCellValueFactory(new PropertyValueFactory<>("dep"));
        colDep.setMinWidth(60);
        colDep.setPrefWidth(60);

        TableColumn<RouteRow, String> colArr = new TableColumn<>("Dolazak");
        colArr.setCellValueFactory(new PropertyValueFactory<>("arr"));
        colArr.setMinWidth(60);
        colArr.setPrefWidth(60);

        TableColumn<RouteRow, Integer> colDur = new TableColumn<>("Vrijeme");
        colDur.setCellValueFactory(new PropertyValueFactory<>("duration"));
        colDur.setMinWidth(65);
        colDur.setPrefWidth(65);
        colDur.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Integer m, boolean empty) {
                super.updateItem(m, empty);
                setText(empty ? "" : fmtMin(m));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });

        TableColumn<RouteRow, Integer> colPrice = new TableColumn<>("Cijena");
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colPrice.setMinWidth(70);
        colPrice.setPrefWidth(70);
        colPrice.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Integer p, boolean empty) {
                super.updateItem(p, empty);
                setText(empty ? "" : fmtBAM(p));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });

        // Nova kolona za presjedanja
        TableColumn<RouteRow, Integer> colTransfers = new TableColumn<>("Presjedanja");
        colTransfers.setCellValueFactory(new PropertyValueFactory<>("transfers"));
        colTransfers.setMinWidth(80);
        colTransfers.setPrefWidth(80);
        colTransfers.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Integer transfers, boolean empty) {
                super.updateItem(transfers, empty);
                if (empty || transfers == null) {
                    setText("");
                } else {
                    setText(transfers.toString());
                }
                setAlignment(Pos.CENTER);
            }
        });

        table.getColumns().setAll(colFrom, colTo, colDep, colArr, colDur, colPrice, colTransfers);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        table.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 8;
            -fx-border-color: #c084fc;
            -fx-border-radius: 8;
            -fx-cell-size: 28px;
            -fx-font-size: 11px;
        """);

        table.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(RouteRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setStyle("-fx-background-color: white;");
                } else if (item != null && "UKUPNO".equals(item.getFrom())) {
                    // Stilizacija za UKUPNO red
                    setStyle("-fx-background-color: #e9d5ff; -fx-font-weight: bold; -fx-text-fill: #7c3aed;");
                } else {
                    setStyle(getIndex()%2==0 ? "-fx-background-color: white;"
                            : "-fx-background-color: #f6f0ff;");
                }
            }
        });

        table.setItems(items);

        // Summary label setup
        summaryLabel.setStyle("""
            -fx-background-color: #e9d5ff;
            -fx-border-color: #c084fc;
            -fx-border-radius: 5;
            -fx-background-radius: 5;
            -fx-padding: 8;
            -fx-font-weight: bold;
            -fx-font-size: 12px;
            -fx-text-fill: #7c3aed;
        """);
        summaryLabel.setAlignment(Pos.CENTER);
        summaryLabel.setMaxWidth(Double.MAX_VALUE);

        scrollPane.setContent(table);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(false);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setPrefHeight(200);
        scrollPane.setStyle("-fx-background: white; -fx-background-color: transparent;");

        container.getChildren().addAll(scrollPane, summaryLabel);

        summaryLabel.setVisible(false);
        summaryLabel.setManaged(false);
    }

    public void setRows(Iterable<RouteRow> rows) {
        var list = new java.util.ArrayList<RouteRow>();
        if (rows != null) for (RouteRow r : rows) list.add(r);
        items.setAll(list);

        System.out.println("RouteTableView.setRows: postavlio " + list.size() + " redova u tabelu");

        int rowCount = list.size();
        double rowHeight = 28;
        double headerHeight = 30;
        double padding = 10;

        int maxVisibleRows = 8;
        double maxHeight = (maxVisibleRows * rowHeight) + headerHeight + padding;
        double totalHeight = (rowCount * rowHeight) + headerHeight + padding;

        double finalHeight = Math.max(120, Math.min(maxHeight, totalHeight));
        scrollPane.setPrefHeight(finalHeight);

        System.out.println("Tabela visina postavljena na: " + finalHeight + " za " + rowCount + " redova");
    }

    public void setSummary(String summary) {
        if (summary == null || summary.trim().isEmpty()) {
            summaryLabel.setVisible(false);
            summaryLabel.setManaged(false);
            summaryLabel.setText("");
        } else {
            summaryLabel.setText(summary);
            summaryLabel.setVisible(true);
            summaryLabel.setManaged(true);
        }
        System.out.println("Sažetak postavljen: " + summary);
    }

    public void clear() {
        items.clear();
        scrollPane.setPrefHeight(120);
        setSummary("");
        System.out.println("RouteTableView.clear: tabela obrisana");
    }

    public VBox getTable() { return container; }

    private static String fmtMin(Integer m) {
        if (m == null) return "";
        int h = m / 60, mm = m % 60;
        return (h > 0 ? (h + "h" + mm + "m") : (mm + "m"));
    }

    private static String fmtBAM(Integer p) {
        if (p == null) return "";
        return p + "KM";
    }
}