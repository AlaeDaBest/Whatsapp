package ma.ensi.messagerie.common;

import java.nio.ByteBuffer;

/**
 * Un paquet UDP de son ou d'image : un en-tête de 13 octets, puis les données.
 * Le détail est dans docs/PROTOCOLE.md (§6).
 */
public class PaquetMedia {

    // Les types de paquets
    public static final byte HELLO = 0;   // sans données : fait connaître notre adresse au serveur
    public static final byte AUDIO = 1;
    public static final byte VIDEO = 2;

    public static final int TAILLE_ENTETE = 13;    // 1 octet (type) + 3 int de 4 octets
    public static final int TAILLE_MAX = 65507;    // le maximum permis par UDP

    private byte type;
    private int idAppel;
    private int idUtilisateur;   // qui envoie ce paquet
    private int numero;          // augmente à chaque paquet
    private byte[] donnees;

    public PaquetMedia(byte type, int idAppel, int idUtilisateur, int numero, byte[] donnees) {
        this.type = type;
        this.idAppel = idAppel;
        this.idUtilisateur = idUtilisateur;
        this.numero = numero;
        this.donnees = donnees;
    }

    /** Transforme ce paquet en octets prêts à être envoyés. */
    public byte[] toOctets() {
        ByteBuffer buffer = ByteBuffer.allocate(TAILLE_ENTETE + donnees.length);
        buffer.put(type);
        buffer.putInt(idAppel);
        buffer.putInt(idUtilisateur);
        buffer.putInt(numero);
        buffer.put(donnees);
        return buffer.array();
    }

    /** Transforme les octets reçus en paquet. Renvoie null s'il n'y a même pas un en-tête complet. */
    public static PaquetMedia lire(byte[] octets, int longueur) {
        if (longueur < TAILLE_ENTETE) {
            return null;
        }
        // on relit les champs dans le même ordre que toOctets()
        ByteBuffer buffer = ByteBuffer.wrap(octets, 0, longueur);
        byte type = buffer.get();
        int idAppel = buffer.getInt();
        int idUtilisateur = buffer.getInt();
        int numero = buffer.getInt();
        byte[] donnees = new byte[longueur - TAILLE_ENTETE];
        buffer.get(donnees);
        return new PaquetMedia(type, idAppel, idUtilisateur, numero, donnees);
    }

    public byte getType() {
        return type;
    }

    public int getIdAppel() {
        return idAppel;
    }

    public int getIdUtilisateur() {
        return idUtilisateur;
    }

    public int getNumero() {
        return numero;
    }

    public byte[] getDonnees() {
        return donnees;
    }
}
