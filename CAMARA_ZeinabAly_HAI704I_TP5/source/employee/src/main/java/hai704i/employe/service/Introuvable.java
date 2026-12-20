package hai704i.employe.service;

/** L'employé demandé n'existe pas. Se traduit par un 404. */
public class Introuvable extends RuntimeException {
    public Introuvable(String message) {
        super(message);
    }
}
