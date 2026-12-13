package gui;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import model.*;
import services.*;

import java.io.File;
import java.util.*;

public class MainView {
    private final BorderPane root = new BorderPane();
    private final Stage owner;

    private final Label incomeLbl = new Label("Prihod: 0 KM");
    private final Label ticketsLbl = new Label("Prodate karte: 0");

    private final ComboBox<String> startCity = new ComboBox<>();
    private final ComboBox<String> endCity   = new ComboBox<>();
    private final ComboBox<OptimizationCriteria> criteria = new ComboBox<>();
    private final Button findBtn = new Button("Pronađi rutu");
    private final Button top5Btn = new Button("Top 5 ruta");
    private final Button buyBtn  = new Button("Kupi kartu");

    private final MapPane mapPane = new MapPane(5,5);
    private final GraphPane graphPane = new GraphPane();

    private final RouteTableView routeTable = new RouteTableView();

    private TransportNetwork network;
    private RouteFinder routeFinder;
    private Route lastRoute;
    private ReceiptService receiptService;

    public MainView(Stage owner) {
        this.owner = owner;
        root.setStyle(Theme.root());
        this.receiptService = new ReceiptService();

        var top = buildTopBar();
        root.setTop(top);

        SplitPane center = new SplitPane(mapPane.getRoot(), graphPane.getRoot());
        center.setOrientation(Orientation.HORIZONTAL);
        center.setDividerPositions(0.45);
        root.setCenter(center);

        VBox bottom = new VBox(10);
        bottom.setPadding(new Insets(12));
        bottom.setStyle(Theme.card());

        HBox control = new HBox(12);
        control.setAlignment(Pos.CENTER_LEFT);

        startCity.setPromptText("Početni grad");
        endCity.setPromptText("Odredišni grad");
        criteria.getItems().addAll(OptimizationCriteria.values());
        criteria.getSelectionModel().selectFirst();

        findBtn.setStyle(Theme.btnPrimary());
        top5Btn.setStyle(Theme.btnPrimary());
        buyBtn.setStyle(Theme.btnAccent());

        control.getChildren().addAll(
                new Label("Od:"), startCity,
                new Label("Do:"), endCity,
                new Label("Kriterijum:"), criteria,
                findBtn, top5Btn, buyBtn
        );

        bottom.getChildren().addAll(control, routeTable.getTable());
        root.setBottom(bottom);

        hookHandlers();
    }

    private HBox buildTopBar() {
        HBox bar = new HBox(10);
        bar.setPadding(new Insets(10));
        bar.setStyle(Theme.bar());
        bar.setAlignment(Pos.CENTER_LEFT);

        TextField rows = new TextField(); rows.setPromptText("Redovi");
        TextField cols = new TextField(); cols.setPromptText("Kolone");
        Button genBtn = new Button("Generiši mrežu");
        genBtn.setStyle(Theme.btnAccent());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        bar.getChildren().addAll(
                new Label("Dimenzije:"), rows, cols, genBtn,
                new Separator(Orientation.VERTICAL),
                spacer,
                ticketsLbl, new Separator(Orientation.VERTICAL), incomeLbl
        );

        genBtn.setOnAction(e -> {
            try {
                int r = Integer.parseInt(rows.getText().trim());
                int c = Integer.parseInt(cols.getText().trim());
                System.out.println("Generiše mreža " + r + "x" + c);

                TransportDataGenerator gen = new TransportDataGenerator(r, c);
                network = gen.generateData();

                // AUTOMATSKO ČUVANJE JSON-a
                try {
                    File jsonFile = new File("generated_network.json");
                    System.out.println("Pokušavam da sačuvam JSON u: " + jsonFile.getAbsolutePath());

                    gen.saveToJson(network, "generated_network.json");

                    if (jsonFile.exists()) {
                        System.out.println("✓ JSON uspješno sačuvan! Veličina fajla: " + jsonFile.length() + " bajtova");
                    } else {
                        System.err.println("✗ JSON fajl se nije kreirao iako nema greške!");
                    }
                } catch (Exception ex) {
                    System.err.println("Greška pri automatskom čuvanju JSON: " + ex.getMessage());
                }

                routeFinder = new RouteFinder(network);
                afterNetworkLoaded(r, c);

                System.out.println("Mreža kreirana sa " + network.getAllCities().size() +
                        " gradova i " + network.getTotalDepartures() + " polazaka");
            } catch (Exception ex) {
                System.err.println("Greška pri generisanju: " + ex.getMessage());
                ex.printStackTrace();
                alert("Greška", "Unesi validne dimenzije (pozitivni brojevi).");
            }
        });

        try {
            ReceiptService.Stats stats = receiptService.loadStats();
            updateTotals(stats.revenue, stats.sold);
        } catch (Exception ignored) {
            updateTotals(0, 0);
        }

        return bar;
    }

    private void afterNetworkLoaded(int rows, int cols) {
        mapPane.rebuild(rows, cols);
        fillCityCombos(rows, cols);
        graphPane.setGridSize(rows, cols);
        graphPane.clear();
        routeTable.clear();
        lastRoute = null;
    }

    private void fillCityCombos(int rows, int cols) {
        List<String> ids = new ArrayList<>();
        for (int i=0;i<rows;i++) for (int j=0;j<cols;j++) ids.add("G_" + i + "_" + j);
        startCity.getItems().setAll(ids);
        endCity.getItems().setAll(ids);
        if (!ids.isEmpty()) {
            startCity.getSelectionModel().select(0);
            endCity.getSelectionModel().select(Math.min(1, ids.size()-1));
        }
    }

    private void hookHandlers() {
        final boolean[] pickingStart = {true};
        mapPane.setOnCityClicked((r,c) -> {
            String id = "G_" + r + "_" + c;
            if (pickingStart[0]) startCity.getSelectionModel().select(id);
            else                 endCity.getSelectionModel().select(id);
            pickingStart[0] = !pickingStart[0];
        });

        findBtn.setOnAction(e -> doFindBest());
        top5Btn.setOnAction(e -> doTop5());
        buyBtn.setOnAction(e -> doBuy());
    }

    private void doFindBest() {
        if (network == null || routeFinder == null) {
            alert("Nema mreže", "Prvo generiši mrežu.");
            return;
        }
        String a = startCity.getValue();
        String b = endCity.getValue();
        if (a == null || b == null) {
            alert("Nedostaje izbor", "Izaberi početni i odredišni grad.");
            return;
        }

        System.out.println("Traži rutu od " + a + " do " + b);

        OptimizationCriteria crit = criteria.getValue();
        var res = routeFinder.bestRouteBetweenCities(a, b, crit);
        if (res.isEmpty()) {
            System.out.println("Nema rute između " + a + " i " + b);
            alert("Nema rute", "Nije pronađena ruta za zadate parametre.");
            routeTable.clear();
            graphPane.clear();
            lastRoute = null;
            return;
        }

        lastRoute = res.get();
        System.out.println("Pronađena ruta sa " + lastRoute.getSegments().size() + " segmenata");
        System.out.println("Ukupno presjedanja u ruti: " + lastRoute.getTransferCount());

        List<RouteRow> tableRows = new ArrayList<>();
        List<RouteSegment> segments = lastRoute.getSegments();

        for (int i = 0; i < segments.size(); i++) {
            RouteSegment segment = segments.get(i);

            // Za svaki segment dodaj informaciju o presjedanjima
            // Prvi segment ima 0 presjedanja, ostali segmenti predstavljaju presjedanje
            int segmentTransfers = (i == 0) ? 0 : 1;

            tableRows.add(new RouteRow(
                    segment.getFromStation().getId(),
                    segment.getToStation().getId(),
                    segment.getDeparture().getDepartureTime().toString(),
                    segment.getDeparture().getArrivalTime().toString(),
                    segment.getDeparture().getDuration(),
                    segment.getDeparture().getPrice(),
                    segmentTransfers // dodaj broj presjedanja
            ));

            System.out.println("Segment " + (i+1) + ": " +
                    segment.getFromStation().getId() + " -> " + segment.getToStation().getId() +
                    ", cijena: " + segment.getDeparture().getPrice() +
                    ", presjedanja: " + segmentTransfers);
        }

        // Dodaj UKUPNO red na kraju
        tableRows.add(new RouteRow(
                "UKUPNO",
                "",
                "",
                "",
                lastRoute.getTotalDuration(),
                lastRoute.getTotalPrice(),
                lastRoute.getTransferCount()
        ));

        routeTable.setRows(tableRows);

        // Ukloni sažetak jer sada imamo UKUPNO red
        routeTable.setSummary("");

        // Vizualizacija grafa
        List<RouteRow> routeRowsForGraph = new ArrayList<>();
        for (RouteSegment segment : lastRoute.getSegments()) {
            routeRowsForGraph.add(new RouteRow(
                    segment.getFromStation().getId(),
                    segment.getToStation().getId(),
                    "", "", 0, 0, 0
            ));
        }
        graphPane.drawPathFromRows(routeRowsForGraph);

        System.out.println("Tabela popunjena sa " + tableRows.size() + " redova");
        System.out.println("Ukupna cijena: " + lastRoute.getTotalPrice() + " KM");
        System.out.println("Ukupno trajanje: " + lastRoute.getTotalDuration() + " min");
        System.out.println("Ukupno presjedanja: " + lastRoute.getTransferCount());
    }

    private void doTop5() {
        if (network == null || routeFinder == null) {
            alert("Nema mreže", "Prvo generiši mrežu.");
            return;
        }
        String a = startCity.getValue();
        String b = endCity.getValue();
        if (a == null || b == null) {
            alert("Nedostaje izbor", "Izaberi početni i odredišni grad.");
            return;
        }

        System.out.println("=== TOP 5 RUTA POZIV ===");
        System.out.println("Traži top 5 ruta od " + a + " do " + b);

        OptimizationCriteria crit = criteria.getValue();

        try {
            List<Route> routes = routeFinder.topKRoutesBetweenCities(a, b, crit, 5);

            System.out.println("RouteFinder vratio " + routes.size() + " ruta");

            if (routes.isEmpty()) {
                System.out.println("Nema ruta - prikazujem alert");
                alert("Top 5", "Nema ruta između odabranih gradova.");
                return;
            }

            if (routes.size() == 1) {
                info("Top 5", "Pronađena je samo jedna ruta između " + a + " i " + b +
                        ". Algoritam ne može pronaći alternative. Pokušajte sa udaljenijim gradovima.");
            }

            List<RouteRow> summaryRows = new ArrayList<>();
            for (int i = 0; i < routes.size(); i++) {
                Route route = routes.get(i);

                String firstDep = route.getSegments().isEmpty() ? "" :
                        route.getSegments().get(0).getDeparture().getDepartureTime().toString();
                String lastArr = route.getSegments().isEmpty() ? "" :
                        route.getSegments().get(route.getSegments().size()-1).getDeparture().getArrivalTime().toString();

                summaryRows.add(new RouteRow(
                        "Ruta " + (i+1) + ": " + route.getStartCity().getId(),
                        route.getEndCity().getId(),
                        firstDep,
                        lastArr,
                        route.getTotalDuration(),
                        route.getTotalPrice(),
                        route.getTransferCount() // dodaj broj presjedanja za celu rutu
                ));

                System.out.println("Ruta " + (i+1) + ": " + route.getSegments().size() +
                        " segmenata, trajanje=" + route.getTotalDuration() +
                        " min, cijena=" + route.getTotalPrice() +
                        " KM, presjedanja=" + route.getTransferCount());
            }

            System.out.println("Postavljanje " + summaryRows.size() + " redova u tabelu");
            routeTable.setRows(summaryRows);

            // UKLONI SAŽETAK za Top 5 jer svaki red već ima ukupne podatke
            routeTable.setSummary("");

            System.out.println("Top 5 tabela postavljena");

        } catch (Exception ex) {
            System.err.println("GREŠKA u doTop5: " + ex.getMessage());
            ex.printStackTrace();
            alert("Greška", "Problem pri pronalaženju top 5 ruta: " + ex.getMessage());
        }
    }

    private void doBuy() {
        if (lastRoute == null) {
            alert("Nema rute", "Prvo pronaći rutu.");
            return;
        }
        try {
            System.out.println("Kupovina karte za rutu:");
            System.out.println("Od: " + lastRoute.getStartCity().getId());
            System.out.println("Do: " + lastRoute.getEndCity().getId());
            System.out.println("Cijena: " + lastRoute.getTotalPrice() + " KM");
            System.out.println("Presjedanja: " + lastRoute.getTransferCount());

            receiptService.saveReceipt(lastRoute);
            ReceiptService.Stats stats = receiptService.loadStats();
            updateTotals(stats.revenue, stats.sold);
            info("Kupovina uspješna", "Račun je sačuvan u folderu 'racuni'.\n" +
                    "Cijena: " + lastRoute.getTotalPrice() + " KM\n" +
                    "Presjedanja: " + lastRoute.getTransferCount());
        } catch (Exception ex) {
            System.err.println("Greška pri kupovini: " + ex.getMessage());
            ex.printStackTrace();
            alert("Greška pri kupovini", ex.getMessage());
        }
    }

    // Helper metoda za formatiranje vremena
    private String formatTime(int minutes) {
        int hours = minutes / 60;
        int mins = minutes % 60;
        return (hours > 0 ? hours + "h " : "") + mins + "m";
    }

    private void updateTotals(int totalAmount, int count) {
        incomeLbl.setText("Prihod: " + totalAmount + " KM");
        ticketsLbl.setText("Prodate karte: " + count);
        System.out.println("Statistike ažurirane - Prodate karte: " + count + ", Prihod: " + totalAmount + " KM");
    }

    private void alert(String title, String msg) {
        var a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }

    private void info(String title, String msg) {
        var a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }

    public BorderPane getRoot() { return root; }

    public void showStartDialog() {
        StartDialog.show().ifPresent(size -> {
            try {
                TransportDataGenerator gen = new TransportDataGenerator(size.rows(), size.cols());
                network = gen.generateData();

                try {
                    gen.saveToJson(network, "startup_network.json");
                    System.out.println("Početna mreža automatski sačuvana u 'startup_network.json'");
                } catch (Exception ex) {
                    System.err.println("Greška pri automatskom čuvanju početne mreže: " + ex.getMessage());
                }

                routeFinder = new RouteFinder(network);
                afterNetworkLoaded(size.rows(), size.cols());
            } catch (Exception ex) {
                alert("Greška", ex.getMessage());
            }
        });
    }
}