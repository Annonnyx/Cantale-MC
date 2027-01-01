package fr.cantale.plugin.ui.inventory;

enum TraceAction {
    START("§eActiver le mode trace", "Créatif et inventaire vidé jusqu’à l’arrêt.", "Actions enregistrées pendant la trace."),
    STOP("§eArrêter le mode trace", "Restaurer inventaire et position.", "Un rapport de modération sera généré.");

    final String title;
    final String warning;
    final String detail;

    TraceAction(String title, String warning, String detail) {
        this.title = title;
        this.warning = warning;
        this.detail = detail;
    }

    static TraceAction forState(boolean tracing) {
        return tracing ? STOP : START;
    }
}
