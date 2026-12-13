package gui;

final class Theme {
    private Theme(){}

    static final String BG_SOFT      = "#faf7fd";
    static final String LILAC        = "#e9d5ff";
    static final String LAVENDER     = "#f3e8ff";
    static final String VIOLET       = "#c084fc";
    static final String VIOLET_DARK  = "#8b5cf6";
    static final String YELLOW_SOFT  = "#fef9c3";
    static final String YELLOW       = "#facc15";

    static String btnPrimary() {
        return "-fx-background-color: " + LILAC + "; -fx-border-color: " + VIOLET + "; -fx-font-weight: bold;";
    }
    static String btnAccent() {
        return "-fx-background-color: " + YELLOW_SOFT + "; -fx-border-color: " + YELLOW + "; -fx-font-weight: bold;";
    }
    static String card() {
        return "-fx-background-color: " + LAVENDER + "; -fx-border-color: " + VIOLET + "; -fx-background-radius: 12; -fx-border-radius: 12;";
    }
    static String bar() {
        return "-fx-background-color: " + LILAC + "; -fx-border-color: " + VIOLET + ";";
    }
    static String root() {
        return "-fx-background-color: " + BG_SOFT + ";";
    }
}

