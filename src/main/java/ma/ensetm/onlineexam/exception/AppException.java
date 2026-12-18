package ma.ensetm.onlineexam.exception;

/**
 * Exception métier portant un code HTTP et un message destiné à l'utilisateur.
 * Les contrôleurs la convertissent en réponse JSON {"erreur": "..."}.
 */
public class AppException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int statut;

    public AppException(int statut, String message) {
        super(message);
        this.statut = statut;
    }

    public int getStatut() {
        return statut;
    }

    public static AppException requeteInvalide(String message) {
        return new AppException(400, message);
    }

    public static AppException nonAuthentifie(String message) {
        return new AppException(401, message);
    }

    public static AppException interdit(String message) {
        return new AppException(403, message);
    }

    public static AppException introuvable(String message) {
        return new AppException(404, message);
    }

    public static AppException conflit(String message) {
        return new AppException(409, message);
    }

    public static AppException tropDeRequetes(String message) {
        return new AppException(429, message);
    }
}
