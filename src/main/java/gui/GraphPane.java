package gui;

import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import model.Route;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class GraphPane {
    private final VBox root = new VBox(10);
    private final Label routeLabel = new Label("Graf rute će biti prikazan ovdje");

    private final StackPane canvasHolder = new StackPane();
    private final Canvas canvas = new Canvas(900, 520);

    // dimenzije mreže
    private int rows = 1, cols = 1;

    public GraphPane() {
        root.setStyle(Theme.card());
        root.setPadding(new Insets(12));

        // postavka platna
        canvasHolder.getChildren().add(canvas);
        root.getChildren().addAll(routeLabel, canvasHolder);

        // prilagodi canvas kada se root promijeni
        root.widthProperty().addListener((o, oldV, newV) -> fitCanvas());
        root.heightProperty().addListener((o, oldV, newV) -> fitCanvas());

        redraw(null);
    }

    /**dimenzijama mreže (obavezno pozvati poslije generisanja mreže) */
    public void setGridSize(int rows, int cols) {
        this.rows = Math.max(1, rows);
        this.cols = Math.max(1, cols);
        redraw(null);
    }

    /**
     * Prikazuje rutu na grafu – zadržava tvoj tekstualni opis i dodatno crta liniju.
     */
    public void showRoute(Route route) {
        if (route != null) {
            StringBuilder sb = new StringBuilder("Ruta: ");
            try {
                sb.append(route.getStartCity().getId())
                        .append(" → ")
                        .append(route.getEndCity().getId());
            } catch (Exception ignored) {
                sb.append("(start) → (end)");
            }
            try {
                sb.append("\nSegmenti: ").append(route.getSegments().size());
            } catch (Exception ignored) {}
            try {
                sb.append("\nTrajanje: ").append(route.getTotalDuration()).append(" min");
            } catch (Exception ignored) {}

            routeLabel.setText(sb.toString());

            // Iscrtaj putanju iz segmenata (refleksijom do "from"/"to")
            redraw(extractPathPointsFromRoute(route));
        }
    }

    /** Iscrtaj rutu koristeći redove iz tabele (From/To polja) */
    public void drawPathFromRows(Iterable<RouteRow> routeRows) {
        if (routeRows == null) {
            redraw(null);
            return;
        }
        List<int[]> pts = new ArrayList<>();
        for (RouteRow r : routeRows) {
            int[] a = parseCoord(r.getFrom());
            int[] b = parseCoord(r.getTo());
            if (a != null) pts.add(a);
            if (b != null) pts.add(b);
        }
        redraw(pts);
    }

    /** Briše prikaz linije rute, ostavlja samo mrežu. */
    public void clear() {
        routeLabel.setText("Graf rute će biti prikazan ovdje");
        redraw(null);
    }

    public VBox getRoot() {
        return root;
    }

    /* ==================== Interno crtanje ==================== */

    private void fitCanvas() {
        double w = Math.max(300, root.getWidth() - 24);
        double h = Math.max(220, root.getHeight() - 60);
        canvas.setWidth(w);
        canvas.setHeight(h);
        redraw(null);
    }

    private static final Pattern ID = Pattern.compile("(\\d+)_(\\d+)");

    private int[] parseCoord(String id) {
        if (id == null) return null;
        Matcher m = ID.matcher(id);
        if (m.find()) {
            try {
                int r = Integer.parseInt(m.group(1));
                int c = Integer.parseInt(m.group(2));
                return new int[]{r, c};
            } catch (Exception ignored) {}
        }
        return null;
    }

    /** refleksijom izvući [row,col] iz objekta čvora (from/to). */
    private int[] coordFromNodeObject(Object node) {
        if (node == null) return null;
        // 1) getId() -> "G_2_3"
        try {
            Method m = node.getClass().getMethod("getId");
            Object v = m.invoke(node);
            if (v != null) {
                int[] xy = parseCoord(v.toString());
                if (xy != null) return xy;
            }
        } catch (Exception ignored) {}

        // 2) getRow()/getCol() ili row()/col()
        Integer r = tryInt(node, "getRow", "row", "getR");
        Integer c = tryInt(node, "getCol", "col", "getC");
        if (r != null && c != null) return new int[]{r, c};

        return null;
    }

    /** Izvuci tačke rute iz segmenata Route objekta, tolerantno na imena gettera. */
    private List<int[]> extractPathPointsFromRoute(Route route) {
        List<int[]> pts = new ArrayList<>();
        if (route == null) return pts;
        try {
            Method getSegments = route.getClass().getMethod("getSegments");
            Object segsObj = getSegments.invoke(route);
            if (segsObj instanceof Iterable<?> segs) {
                for (Object seg : segs) {
                    Object from = tryObj(seg, "getFrom", "getFromStation", "getStart", "getSource", "getStartCity");
                    Object to   = tryObj(seg, "getTo",   "getToStation",   "getEnd",   "getTarget", "getEndCity");
                    int[] a = coordFromNodeObject(from);
                    int[] b = coordFromNodeObject(to);
                    if (a != null) pts.add(a);
                    if (b != null) pts.add(b);
                }
            }
        } catch (Exception ignored) {}
        return pts;
    }

    private void redraw(List<int[]> pathPts) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double W = canvas.getWidth(), H = canvas.getHeight();

        // pozadina
        g.setFill(Color.web("#faf7fd"));
        g.fillRect(0, 0, W, H);

        // margine
        double pad = 30;
        double w = Math.max(1, W - 2 * pad);
        double h = Math.max(1, H - 2 * pad);

        // razmak rešetke
        double dx = cols <= 1 ? 0 : w / (cols - 1);
        double dy = rows <= 1 ? 0 : h / (rows - 1);

        // mreža
        g.setStroke(Color.web("#e6d8fb"));
        g.setLineWidth(1.0);
        for (int i = 0; i < rows; i++) {
            double y = pad + i * dy;
            g.strokeLine(pad, y, pad + (cols - 1) * dx, y);
        }
        for (int j = 0; j < cols; j++) {
            double x = pad + j * dx;
            g.strokeLine(x, pad, x, pad + (rows - 1) * dy);
        }

        // čvorovi
        g.setFill(Color.web("#8b5cf6"));
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                double x = pad + j * dx;
                double y = pad + i * dy;
                g.fillOval(x - 3.5, y - 3.5, 7, 7);
            }
        }

        // ruta (ako postoji)
        if (pathPts != null && !pathPts.isEmpty()) {
            g.setStroke(Color.web("#f59e0b")); // žuta
            g.setLineWidth(4.0);
            int[] prev = null;
            for (int[] p : pathPts) {
                if (p == null) continue;
                double x = pad + p[1] * dx;
                double y = pad + p[0] * dy;
                if (prev != null) {
                    double x2 = pad + prev[1] * dx;
                    double y2 = pad + prev[0] * dy;
                    g.strokeLine(x2, y2, x, y);
                }
                prev = p;
            }
            // start / end markeri
            int[] start = pathPts.get(0);
            int[] end = pathPts.get(pathPts.size() - 1);
            g.setFill(Color.web("#22c55e")); // zeleno
            g.fillOval(pad + start[1] * dx - 6, pad + start[0] * dy - 6, 12, 12);
            g.setFill(Color.web("#ef4444")); // crveno
            g.fillOval(pad + end[1] * dx - 6, pad + end[0] * dy - 6, 12, 12);
        }
    }

    /* ==================== Maleni refleksioni utili ==================== */

    private static Object tryObj(Object o, String... names) {
        for (String m : names) {
            try {
                Method mm = o.getClass().getMethod(m);
                return mm.invoke(o);
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static Integer tryInt(Object o, String... names) {
        for (String m : names) {
            try {
                Method mm = o.getClass().getMethod(m);
                Object v = mm.invoke(o);
                if (v instanceof Number n) return n.intValue();
                if (v != null) return Integer.parseInt(v.toString());
            } catch (Exception ignored) {}
        }
        return null;
    }
}
