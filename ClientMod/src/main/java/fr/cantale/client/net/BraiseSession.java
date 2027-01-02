package fr.cantale.client.net;

import com.google.gson.JsonObject;
import fr.cantale.client.data.ServerDataStore;
import fr.cantale.client.ui.BraiseScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;

import java.util.ArrayDeque;
import java.util.List;

/** Données de présentation d'une connexion. Aucune action économique sur ce canal. */
public final class BraiseSession {
    private static JsonObject prefs = new JsonObject();
    private static final ArrayDeque<String> journal = new ArrayDeque<>();
    private static boolean active;
    public static String world = "", quest = "";
    public static int done, goal;
    private static String toast = "";
    private static long until;
    private static boolean urgent;
    private static int deferred;
    private static String lastDeferred="";
    private static java.nio.file.Path localCopy;
    private static int expected;
    private static final java.util.LinkedHashMap<String,Integer> pending=new java.util.LinkedHashMap<>();
    private static final java.util.Set<String> flags=java.util.Set.of("classic","left","hideMap","hideCoords","hideQuest","muteEvents","reduceMotion",
            "panelClosed","noClaims","noWarps","noHomes","noCustom","noSpawn","noBeams");
    private static JsonObject validated(JsonObject raw){
        JsonObject clean=new JsonObject();
        for(var e:raw.entrySet()){
            String key=e.getKey();
            if(!e.getValue().isJsonPrimitive() || !e.getValue().getAsJsonPrimitive().isNumber())continue;
            int n=e.getValue().getAsInt();
            boolean ok=switch(key){
                case "revision"->n>=0;
                case "scale"->n>=70 && n<=120 && n%10==0;
                case "mapY","hudY","toastY"->n>=0 && n<=100;
                case "zoom"->n>=0 && n<=4;
                case "period"->n>=0 && n<=3;
                case "shortcut"->n>=0 && n<6;
                default->flags.contains(key) && (n==0 || n==1);
            };
            if(ok)clean.addProperty(key,n);
        }
        return clean;
    }
    public static void restoreLocal(Minecraft client){
        var server=client.getCurrentServer();
        if(server==null || client.player==null)return;
        String id=client.player.getUUID()+"@"+server.ip;
        String file=java.util.UUID.nameUUIDFromBytes(id.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".json";
        localCopy=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("cantale/braise-v1").resolve(file);
        try{
            if(java.nio.file.Files.isRegularFile(localCopy) && java.nio.file.Files.size(localCopy)<=4096)
                prefs=validated(com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(localCopy)).getAsJsonObject());
        } catch(Exception ignored){prefs=new JsonObject();}
    }
    private static void storeLocal(JsonObject snapshot){
        if(localCopy==null)return;
        try{
            java.nio.file.Files.createDirectories(localCopy.getParent());
            java.nio.file.Files.writeString(localCopy,snapshot.toString());
        }catch(java.io.IOException ex){
            fr.cantale.client.CantaleMod.LOGGER.warn("Copie locale de Braise indisponible");
        }
    }
    public static boolean synced(){return pending.isEmpty();}
    public static int vertical(String key,int max){
        return Math.max(0,max)*get(key)/100;
    }

    private BraiseSession() {}
    public static void reset() {
        prefs = new JsonObject();
        active = false;
        world = quest = toast = "";
        done = goal = deferred = 0;
        until = 0;
        journal.clear();
        urgent=false;
        pending.clear();
        expected=0;
        localCopy=null;
        lastDeferred="";
    }
    public static void welcome(JsonObject packet) {
        world = string(packet, "activeWorld");
        active = packet.has("settings");
        if (active) receive("settings", packet);
    }
    public static boolean active() { return active; }
    public static int get(String key) {
        return prefs.has(key) ? prefs.get(key).getAsInt() : switch(key){
            case "scale","toastY"->100;
            case "zoom"->Minecraft.getInstance().options.getEffectiveRenderDistance() >= 16 ? 1 : 0;
            default->0;
        };
    }
    public static boolean on(String key) { return get(key) != 0; }
    public static void set(String key, int value) {
        if(get(key)==value)return;
        prefs.addProperty(key,value);
        if(active) {
            pending.put(key,value);
            CantaleNetworkHandler.preference(key,value,expected);
            expected=expected==Integer.MAX_VALUE?1:expected+1;
        }
    }
    public static void toggle(String key) { set(key, on(key) ? 0 : 1); }
    public static String string(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonPrimitive()) return "";
        String s = obj.get(key).getAsString();
        return s.substring(0, Math.min(256, s.length()));
    }
    public static boolean fighting() {
        var hud = ServerDataStore.hud();
        return hud != null && System.currentTimeMillis() - hud.receivedAtMs() < hud.combatRemainingMs();
    }
    public static void hud(JsonObject packet) {
        quest = string(packet,"quest");
        goal = packet.has("goal") ? packet.get("goal").getAsInt() : 0;
        done = packet.has("done") ? packet.get("done").getAsInt() : 0;
    }
    public static List<String> history() { return List.copyOf(journal); }
    public static String toast() {
        return System.currentTimeMillis() < until && (urgent || !fighting()) ? toast : "";
    }
    public static void tick(Minecraft client) {
        if (deferred > 0 && !fighting() && (!urgent || until < System.currentTimeMillis())) {
            toast = deferred == 1 ? lastDeferred : deferred + " nouvelles notifications";
            until = System.currentTimeMillis() + 5000;
            deferred = 0;
            urgent = false;
        }
    }
    public static void receive(String type, JsonObject msg) {
        if (!active) return;
        switch (type) {
            case "settings" -> {
                JsonObject clean=validated(msg.getAsJsonObject("settings"));
                storeLocal(clean);
                boolean conflict=msg.has("conflict") && msg.get("conflict").getAsBoolean();
                if(conflict){
                    pending.clear();
                    journal.addFirst("Réglages mis à jour ailleurs · version du serveur restaurée");
                    if(journal.size()>60)journal.removeLast();
                }
                pending.entrySet().removeIf(e->clean.has(e.getKey()) && clean.get(e.getKey()).getAsInt()==e.getValue());
                if(pending.isEmpty())expected=clean.has("revision")?clean.get("revision").getAsInt():0;
                pending.forEach(clean::addProperty);
                prefs=clean;
            }
            case "notice" -> {
                String s = string(msg,"text");
                if (s.isBlank()) return;
                journal.addFirst(s);
                if (journal.size() > 60) journal.removeLast();
                boolean priority = msg.has("urgent") && msg.get("urgent").getAsBoolean();
                if (!priority && (fighting() || urgent && until > System.currentTimeMillis())) {
                    lastDeferred=s;
                    deferred++;
                    return;
                }
                urgent = priority;
                toast = s;
                until = System.currentTimeMillis() + 5000;
            }
            case "menu" -> {
                var client = Minecraft.getInstance();
                if (on("classic") || client.player == null || !(client.gui.screen() instanceof ContainerScreen screen)
                        || screen instanceof BraiseScreen || screen.getMenu() != client.player.containerMenu
                        || !screen.getMenu().getCarried().isEmpty()
                        || screen.getMenu().getRowCount() * 9 != msg.get("slots").getAsInt()
                        || !BraiseScreen.plain(screen.getTitle().getString()).equals(string(msg, "title"))
                        || !BraiseScreen.supports(string(msg, "kind"))) return;
                client.gui.setScreen(new BraiseScreen(screen, client.player.getInventory(), msg));
            }
        }
    }
}
