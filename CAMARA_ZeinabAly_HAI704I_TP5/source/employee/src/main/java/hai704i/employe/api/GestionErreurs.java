package hai704i.employe.api;

import java.net.URI;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import hai704i.employe.service.Conflit;
import hai704i.employe.service.Introuvable;
import hai704i.employe.service.PreconditionEchouee;

/**
 * Un seul endroit traduit les fautes du métier en réponses HTTP.
 *
 * <p>Le format est celui de la RFC 9457 : {@code application/problem+json},
 * avec un {@code type} qui identifie la CLASSE de problème, un {@code title}
 * stable, un {@code detail} lisible et le {@code status}.
 *
 * <p>{@code ProblemDetail} est natif depuis Spring Framework 6 ; il n'y a
 * aucune dépendance à ajouter, et le {@code Content-Type} devient
 * {@code application/problem+json} automatiquement.
 */
@RestControllerAdvice
public class GestionErreurs extends ResponseEntityExceptionHandler {

    private static final String BASE = "https://hai704i.umontpellier.fr/probleme/";

    private static ProblemDetail probleme(HttpStatus statut, String type, String titre,
                                          String detail) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(statut, detail);
        p.setType(URI.create(BASE + type));
        p.setTitle(titre);
        return p;
    }

    @ExceptionHandler(Introuvable.class)
    ProblemDetail introuvable(Introuvable e) {
        return probleme(HttpStatus.NOT_FOUND, "employe-inconnu",
                "Employé inconnu", e.getMessage());
    }

    @ExceptionHandler(Conflit.class)
    ProblemDetail conflit(Conflit e) {
        return probleme(HttpStatus.CONFLICT, "matricule-deja-utilise",
                "Conflit avec l'état courant", e.getMessage());
    }

    @ExceptionHandler(PreconditionEchouee.class)
    ProblemDetail precondition(PreconditionEchouee e) {
        return probleme(HttpStatus.PRECONDITION_FAILED, "precondition-echouee",
                "Précondition non satisfaite", e.getMessage());
    }

    /**
     * Échec de validation associé au code 422 parce que la syntaxe JSON est correcte et
     * c'est le CONTENU qui est inacceptable.
     * Un corps illisible mérite un 400 (Spring le rend déjà pour nous).
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders entetes,
            HttpStatusCode statut, WebRequest requete) {

        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .reduce((a, b) -> a + " ; " + b)
                .orElse("demande invalide");
        return ResponseEntity.unprocessableEntity()
                .body(probleme(HttpStatus.UNPROCESSABLE_ENTITY, "demande-invalide",
                        "Demande invalide", detail));
    }
}
