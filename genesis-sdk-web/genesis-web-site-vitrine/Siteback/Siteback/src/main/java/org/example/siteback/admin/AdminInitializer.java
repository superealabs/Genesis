package org.example.siteback.admin;

import org.example.siteback.models.TAccesAdmin;
import org.example.siteback.models.TAdmin;
import org.example.siteback.repositories.TAccesAdminRepository;
import org.example.siteback.repositories.TAdminRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Au démarrage, si les tables sont vides :
 *   t_admin       ← ADMIN_EMAIL + ADMIN_PASSWORD (le mot de passe est enregistré en BCrypt)
 *   t_acces_admin ← ADMIN_COMMANDE (par défaut Ctrl+Shift+G)
 * Aucun mot de passe n'est écrit dans le code ni dans data.sql.
 */
@Component
public class AdminInitializer implements ApplicationRunner {
	private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

	private final TAdminRepository adminRepository;
	private final TAccesAdminRepository accesRepository;
	private final AdminService adminService;
	private final String email;
	private final String motDePasse;
	private final String commande;

	public AdminInitializer(TAdminRepository adminRepository, TAccesAdminRepository accesRepository, AdminService adminService,
			@Value("${admin.email:}") String email,
			@Value("${admin.password:}") String motDePasse,
			@Value("${admin.commande:Ctrl+Shift+G}") String commande) {
		this.adminRepository = adminRepository;
		this.accesRepository = accesRepository;
		this.adminService = adminService;
		this.email = email;
		this.motDePasse = motDePasse;
		this.commande = commande;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (adminRepository.count() == 0) {
			if (email.isBlank() || motDePasse.isBlank()) {
				log.warn("Aucun admin dans t_admin : définissez ADMIN_EMAIL et ADMIN_PASSWORD puis redémarrez Siteback.");
			} else {
				TAdmin admin = new TAdmin();
				admin.setEmail(email.trim());
				admin.setMdp(adminService.hash(motDePasse));
				adminRepository.save(admin);
				log.info("Admin créé : {}", admin.getEmail());
			}
		}
		if (accesRepository.count() == 0) {
			TAccesAdmin acces = new TAccesAdmin();
			acces.setCommande(commande);
			accesRepository.save(acces);
			log.info("Raccourci d'accès à l'administration enregistré dans t_acces_admin.");
		}
	}
}
