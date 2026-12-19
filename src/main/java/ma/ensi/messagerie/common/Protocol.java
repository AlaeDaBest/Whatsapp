package ma.ensi.messagerie.common;

import java.time.format.DateTimeFormatter;

/**
 * Les noms des commandes échangées entre le client et le serveur.
 * Le détail de chaque commande (paramètres, réponses) est dans docs/PROTOCOLE.md.
 */
public class Protocol {

    // Ports
    public static final int PORT_TCP = 5000;
    public static final int PORT_UDP = 5001;

    // Format des dates, exemple : 2026-12-17T22:15:03
    public static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    // Comptes et connexion
    public static final String REGISTER = "REGISTER";
    public static final String REGISTER_OK = "REGISTER_OK";
    public static final String REGISTER_FAIL = "REGISTER_FAIL";
    public static final String LOGIN = "LOGIN";
    public static final String LOGIN_OK = "LOGIN_OK";
    public static final String LOGIN_FAIL = "LOGIN_FAIL";
    public static final String LOGOUT = "LOGOUT";

    // Raisons d'un REGISTER_FAIL
    public static final String EMAIL_EXISTE = "EMAIL_EXISTE";
    public static final String CHAMPS_INVALIDES = "CHAMPS_INVALIDES";

    // Raisons d'un LOGIN_FAIL
    public static final String IDENTIFIANTS_INCORRECTS = "IDENTIFIANTS_INCORRECTS";
    public static final String DEJA_CONNECTE = "DEJA_CONNECTE";

    // Utilisateurs connectés
    public static final String USER_ONLINE = "USER_ONLINE";
    public static final String USER_OFFLINE = "USER_OFFLINE";
    public static final String USER_SEARCH = "USER_SEARCH";
    public static final String USER_ITEM = "USER_ITEM";
    public static final String USER_SEARCH_END = "USER_SEARCH_END";

    // Conversations et messages
    public static final String CONV_OPEN = "CONV_OPEN";
    public static final String CONV_OPENED = "CONV_OPENED";
    public static final String CONV_LIST = "CONV_LIST";
    public static final String CONV_ITEM = "CONV_ITEM";
    public static final String MSG_SEND = "MSG_SEND";
    public static final String MSG_SENT = "MSG_SENT";
    public static final String MSG_RECEIVE = "MSG_RECEIVE";
    public static final String HISTORY = "HISTORY";
    public static final String HISTORY_ITEM = "HISTORY_ITEM";
    public static final String HISTORY_END = "HISTORY_END";

    // Appels 1-1
    public static final String CALL_REQUEST = "CALL_REQUEST";
    public static final String CALL_RINGING = "CALL_RINGING";
    public static final String CALL_INCOMING = "CALL_INCOMING";
    public static final String CALL_ACCEPT = "CALL_ACCEPT";
    public static final String CALL_REFUSE = "CALL_REFUSE";
    public static final String CALL_START = "CALL_START";
    public static final String CALL_REFUSED = "CALL_REFUSED";
    public static final String CALL_END = "CALL_END";

    // Types d'un appel
    public static final String AUDIO = "AUDIO";
    public static final String VIDEO = "VIDEO";

    // Raisons d'un CALL_REFUSED
    public static final String REFUSE = "REFUSE";
    public static final String OCCUPE = "OCCUPE";
    public static final String HORS_LIGNE = "HORS_LIGNE";
    public static final String PAS_DE_REPONSE = "PAS_DE_REPONSE";

    // Groupes (V2)
    public static final String GROUP_CREATE = "GROUP_CREATE";
    public static final String GROUP_INFO = "GROUP_INFO";
    public static final String GROUP_MEMBERS = "GROUP_MEMBERS";
    public static final String GROUP_MEMBER = "GROUP_MEMBER";
    public static final String GROUP_MEMBERS_END = "GROUP_MEMBERS_END";
    public static final String GROUP_ADD = "GROUP_ADD";
    public static final String GROUP_MEMBER_ADDED = "GROUP_MEMBER_ADDED";
    public static final String GROUP_REMOVE = "GROUP_REMOVE";
    public static final String GROUP_LEAVE = "GROUP_LEAVE";
    public static final String GROUP_MEMBER_REMOVED = "GROUP_MEMBER_REMOVED";

    // Réunions de groupe (V2)
    public static final String MEETING_START = "MEETING_START";
    public static final String MEETING_STARTED = "MEETING_STARTED";
    public static final String MEETING_INVITE = "MEETING_INVITE";
    public static final String MEETING_JOIN = "MEETING_JOIN";
    public static final String MEETING_DECLINE = "MEETING_DECLINE";
    public static final String MEETING_PARTICIPANT = "MEETING_PARTICIPANT";
    public static final String MEETING_LEAVE = "MEETING_LEAVE";
    public static final String MEETING_PARTICIPANT_LEFT = "MEETING_PARTICIPANT_LEFT";
    public static final String MEETING_ENDED = "MEETING_ENDED";

    // Erreurs : ERROR|commande|code|message
    public static final String ERROR = "ERROR";
    public static final String COMMANDE_INCONNUE = "COMMANDE_INCONNUE";
    public static final String FORMAT_INVALIDE = "FORMAT_INVALIDE";
    public static final String NON_CONNECTE = "NON_CONNECTE";
    public static final String INTROUVABLE = "INTROUVABLE";
    public static final String PAS_PARTICIPANT = "PAS_PARTICIPANT";
    public static final String PAS_ADMIN = "PAS_ADMIN";
    public static final String ERREUR_SERVEUR = "ERREUR_SERVEUR";
}
