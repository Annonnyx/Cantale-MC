package fr.cantale.plugin.ui.inventory;

enum ListingAction {
    BUY("§aCliquer pour acheter (confirmation)"),
    OWN("§eVotre annonce · voir Mes ventes"),
    CANCEL("§eCliquer pour annuler la vente (confirmation)");

    final String hint;
    ListingAction(String hint) { this.hint = hint; }
    static ListingAction forViewer(boolean management, boolean seller) {
        if (!seller) return BUY;
        return management ? CANCEL : OWN;
    }
}
