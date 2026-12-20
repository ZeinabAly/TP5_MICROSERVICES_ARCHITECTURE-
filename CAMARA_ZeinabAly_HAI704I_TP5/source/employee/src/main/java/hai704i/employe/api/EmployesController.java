package hai704i.employe.api;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;

import hai704i.employe.api.vue.DemandeCreation;
import hai704i.employe.api.vue.DemandeModification;
import hai704i.employe.api.vue.DemandeRemplacement;
import hai704i.employe.api.vue.EmployeVue;
import hai704i.employe.api.vue.PageVue;
import hai704i.employe.domaine.Employe;
import hai704i.employe.service.ServiceEmploye;

/**
 * Le point d'accès HTTP.
 *
 * <p>Il ne contient AUCUNE règle métier.
 * Il traduit une requête HTTP en appel de service,
 * puis un résultat de service en réponse HTTP.
 * Tout ce qui est écrit ici relève du protocole
 * (codes de statut, en-têtes, URI).
 *
 * <p>Les quatre méthodes d'écriture ne sont pas interchangeables :
 * <ul>
 *   <li><b>POST</b> crée une ressource ; le serveur en indique l'URI dans
 *       {@code Location}. Non idempotent par nature, il le devient ici grâce à
 *       {@code Idempotency-Key}.</li>
 *   <li><b>PUT</b> remplace intégralement. Idempotent, et donc le répéter avec le
 *       même corps laisse le même état.</li>
 *   <li><b>PATCH</b> modifie partiellement. Il n'est pas idempotent en
 *       général.</li>
 *   <li><b>DELETE</b> supprime. L'EFFET visé est idempotent.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/employes")
public class EmployesController {

    private final ServiceEmploye service;

    EmployesController(ServiceEmploye service) {
        this.service = service;
    }

    private static String base() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
    }

    private static String etag(Employe e) {
        return "\"" + e.version() + "\"";
    }

    @GetMapping
    public PageVue<EmployeVue> lister(
            @RequestParam(required = false) String departement,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int taille) {

        List<Employe> trouves = service.lister(departement);
        String base = base();
        int debut = Math.min(page * taille, trouves.size());
        int fin = Math.min(debut + taille, trouves.size());
        List<EmployeVue> vues = trouves.subList(debut, fin).stream()
                .map(e -> EmployeVue.depuis(e, base))
                .toList();
        return new PageVue<>(vues, page, taille, trouves.size(),
                Map.of("self", base + "/api/v1/employes"));
    }

    @GetMapping("/{matricule}")
    public ResponseEntity<EmployeVue> un(@PathVariable String matricule) {
        Employe e = service.parMatricule(matricule);
        return ResponseEntity.ok().eTag(etag(e)).body(EmployeVue.depuis(e, base()));
    }

    @PostMapping
    public ResponseEntity<EmployeVue> creer(
            @Valid @RequestBody DemandeCreation demande,
            @RequestHeader(name = "Idempotency-Key", required = false) String cle) {

        var creation = service.creer(demande.matricule(), demande.nom(), demande.prenom(),
                demande.courriel(), demande.departement(), demande.salaireMensuel(), cle);
        Employe e = creation.employe();
        EmployeVue vue = EmployeVue.depuis(e, base());
        URI emplacement = URI.create(base() + "/api/v1/employes/" + e.matricule());

        // Un rejeu ne crée rien (200, non 201).
        if (creation.rejeu()) {
            return ResponseEntity.ok()
                    .location(emplacement)
                    .eTag(etag(e))
                    .header("Idempotent-Replay", "true")
                    .body(vue);
        }
        return ResponseEntity.created(emplacement).eTag(etag(e)).body(vue);
    }

    @PutMapping("/{matricule}")
    public ResponseEntity<EmployeVue> remplacer(
            @PathVariable String matricule,
            @Valid @RequestBody DemandeRemplacement demande,
            @RequestHeader(name = "If-Match", required = false) String ifMatch) {

        Employe e = service.remplacer(matricule, demande.nom(), demande.prenom(),
                demande.courriel(), demande.departement(), demande.salaireMensuel(), ifMatch);
        return ResponseEntity.ok().eTag(etag(e)).body(EmployeVue.depuis(e, base()));
    }

    @PatchMapping("/{matricule}")
    public ResponseEntity<EmployeVue> modifier(
            @PathVariable String matricule,
            @Valid @RequestBody DemandeModification demande,
            @RequestHeader(name = "If-Match", required = false) String ifMatch) {

        Employe e = service.modifier(matricule, demande.nom(), demande.prenom(),
                demande.courriel(), demande.departement(), demande.salaireMensuel(), ifMatch);
        return ResponseEntity.ok().eTag(etag(e)).body(EmployeVue.depuis(e, base()));
    }

    @DeleteMapping("/{matricule}")
    public ResponseEntity<Void> supprimer(@PathVariable String matricule) {
        service.supprimer(matricule);
        return ResponseEntity.noContent().build();
    }
}
