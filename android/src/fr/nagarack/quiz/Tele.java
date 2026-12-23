package fr.nagarack.quiz;

/** Une télé trouvée sur le Wi-Fi. */
final class Tele {
    static final int SAMSUNG = 1, LG = 2, CAST = 3;
    final int type; final String ip; final int port; final String nom;
    Tele(int type, String ip, int port, String nom) { this.type = type; this.ip = ip; this.port = port; this.nom = nom; }
    String cle() { return type + "/" + ip; }
}
