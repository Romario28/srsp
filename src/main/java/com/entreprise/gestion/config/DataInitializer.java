package com.entreprise.gestion.config;

import com.entreprise.gestion.entite.*;
import com.entreprise.gestion.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rôles : créés s'ils manquent (toute base). Jeu de démonstration : base sans compte uniquement.
 *   admin@gmail.com            ADMIN : accès total
 *   sophie.martin@gmail.com    CHEF : ministère 21 ; voit aussi la liste des comptes de son périmètre
 *   hanta.rabe@gmail.com       RH : ministère 21
 *   jean.rakoto@gmail.com      AGENT lié au matricule MATRICULE_AGENT_DEMO (agent du ministère 21), lecture seule
 * Les codes de périmètre sont des textes libres : ils prendront effet une fois les référentiels importés.
 * [MODIFIÉ] Chef en ministère 21 (était : 05), pour superviser les comptes RH et Agent.
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    /** [NOUVEAU] Matricule du compte Agent de démonstration : à remplacer par un matricule du fichier agents dont MIN_CODE = 21. */
    private static final String MATRICULE_AGENT_DEMO = "123456";
    /** [NOUVEAU] Ministère du compte RH de démonstration. */
    private static final String MINISTERE_DEMO = "21";

    private final RoleRepository                  roleRepository;
    private final UtilisateurRepository           utilisateurRepository;
    private final PerimetreUtilisateurRepository  perimetreRepository;
    private final DepartementRepository           departementRepository;
    private final PasswordEncoder                 passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        Role roleAdmin = role("ROLE_ADMIN", "Accès complet");
        Role roleChef  = role("ROLE_CHEF", "Chef / Supérieur : anticipation et comptes de son périmètre");
        Role roleRh    = role("ROLE_RH", "Utilisateur RH : anticipation dans son périmètre");
        Role roleAgent = role("ROLE_AGENT", "Agent : son propre espace");

        if (utilisateurRepository.count() > 0) return;

        // démonstration seulement : sans département, la page publique de demande ne peut pas être envoyée
        if (departementRepository.count() == 0) {
            departementRepository.save(Departement.builder()
                    .libelle("(SRSP) Service Regional de la Solde et des Pensions").build());
        }

        compte("admin@gmail.com", "Admin123!", null, null, null, roleAdmin);   // [MODIFIÉ]

        Utilisateur sophie = compte("sophie.martin@gmail.com", "Chef123!", "Sophie", "Martin", null, roleChef);   // [MODIFIÉ]
        perimetre(sophie, DimensionPerimetre.MINISTERE, MINISTERE_DEMO);   // [MODIFIÉ]

        Utilisateur hanta = compte("hanta.rabe@gmail.com", "Rh123!", "Hanta", "Rabe", null, roleRh);   // [MODIFIÉ]
        perimetre(hanta, DimensionPerimetre.MINISTERE, MINISTERE_DEMO);   // [MODIFIÉ] était : 05 + FIV L01

        compte("jean.rakoto@gmail.com", "Agent123!", "Jean", "Rakoto", MATRICULE_AGENT_DEMO, roleAgent);   // [MODIFIÉ]

        String motDePasseSecours = System.getenv().getOrDefault("SUPERADMIN_PASSWORD", "SuperSecret_ChangeMe_2024!");
        utilisateurRepository.save(Utilisateur.builder()
                .email("superadmin@gmail.com").motDePasseHash(passwordEncoder.encode(motDePasseSecours))   // [MODIFIÉ]
                .role(roleAdmin)
                .statut(StatutUtilisateur.ACTIF).compteSysteme(true).build());

        System.out.println("""

            ╔══════════════════════════════════════════════════════════════╗
            ║ admin@gmail.com           Admin123!   ADMIN                  ║
            ║ sophie.martin@gmail.com   Chef123!    CHEF (ministère 21)    ║
            ║ hanta.rabe@gmail.com      Rh123!      RH (ministère 21)      ║
            ║ jean.rakoto@gmail.com     Agent123!   AGENT (matricule %s) ║
            ╚══════════════════════════════════════════════════════════════╝
            """.formatted(MATRICULE_AGENT_DEMO));   // [MODIFIÉ] Chef : ministère 21
    }

    private Role role(String nom, String desc) {
        return roleRepository.findByNomRole(nom)
                .orElseGet(() -> roleRepository.save(Role.builder().nomRole(nom).description(desc).build()));
    }

    private Utilisateur compte(String email, String motDePasse, String prenom, String nom, String matricule, Role role) {
        return utilisateurRepository.save(Utilisateur.builder()
                .email(email).motDePasseHash(passwordEncoder.encode(motDePasse))
                .prenom(prenom).nom(nom).matriculeAgent(matricule)
                .role(role)
                .statut(StatutUtilisateur.ACTIF).compteSysteme(false).build());
    }

    private void perimetre(Utilisateur u, DimensionPerimetre dimension, String code) {
        perimetreRepository.save(PerimetreUtilisateur.builder().utilisateur(u).dimension(dimension).code(code).build());
    }
}
