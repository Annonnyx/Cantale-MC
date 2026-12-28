package fr.cantale.plugin.network;

/**
 * Plage Java S1 : 1.21 minimum (protocole 767). En dessous, kick clair.
 * ViaVersion expose le protocole réel du client ; sans Via, Paper 26.3 refuse déjà
 * les handshakes trop anciens.
 */
public final class ProtocolRules {

    /** Minecraft 1.21.0. */
    public static final int MIN_JAVA_PROTOCOL = 767;

    private ProtocolRules() {
    }

    public static boolean isSupportedJavaProtocol(int protocol) {
        return protocol >= MIN_JAVA_PROTOCOL;
    }
}
