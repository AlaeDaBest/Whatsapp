package ma.ensi.messagerie.common;

/**
 * Une commande du protocole : son nom et ses paramètres.
 * Exemple : MSG_SEND|5|Salut  ->  commande "MSG_SEND", paramètres "5" et "Salut".
 */
public class Packet {

    private String commande;
    private String[] params;

    // String... : on peut donner autant de paramètres qu'on veut
    public Packet(String commande, String... params) {
        this.commande = commande;
        this.params = params;
    }

    /** Transforme une ligne reçue en Packet. */
    public static Packet parse(String ligne) {
        // "\\|" : le caractère | ; -1 : garder aussi les champs vides à la fin
        String[] champs = ligne.split("\\|", -1);

        // champs[0] est la commande, le reste ce sont les paramètres
        String[] params = new String[champs.length - 1];
        for (int i = 0; i < params.length; i++) {
            params[i] = desechapper(champs[i + 1]);
        }
        return new Packet(champs[0], params);
    }

    /** Transforme ce Packet en une ligne prête à être envoyée. */
    public String toLigne() {
        String ligne = commande;
        for (String param : params) {
            ligne += "|" + echapper(param);
        }
        return ligne;
    }

    public String getCommande() {
        return commande;
    }

    public int getNbParams() {
        return params.length;
    }

    public String get(int i) {
        return params[i];
    }

    /** Pour les identifiants. Lève NumberFormatException si ce n'est pas un nombre. */
    public int getInt(int i) {
        return Integer.parseInt(params[i]);
    }

    /** Remplace les caractères qui casseraient la ligne. Le \ doit être remplacé en premier. */
    private static String echapper(String texte) {
        return texte.replace("\\", "\\\\")
                .replace("|", "\\p")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    /** Fait l'inverse de echapper(). */
    private static String desechapper(String texte) {
        StringBuilder resultat = new StringBuilder();
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            if (c == '\\' && i + 1 < texte.length()) {
                i++; // on regarde le caractère qui suit le \
                switch (texte.charAt(i)) {
                    case 'p': resultat.append('|'); break;
                    case 'n': resultat.append('\n'); break;
                    case 'r': resultat.append('\r'); break;
                    default: resultat.append(texte.charAt(i));
                }
            } else {
                resultat.append(c);
            }
        }
        return resultat.toString();
    }
}
