package org.example.siteback.admin;

import java.time.LocalDateTime;
import java.util.Set;

import org.example.siteback.models.TAdmin;
import org.example.siteback.models.TStatus;
import org.example.siteback.models.TTraceModifAdmin;
import org.example.siteback.repositories.TStatusRepository;
import org.example.siteback.repositories.TTraceModifAdminRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Enregistre une ligne dans t_trace_modif_admin (appelé par POST /admin/traces, depuis addTracesContent du frontend).
 * page_modif = nom de la table (t_content, t_equipe...), id_content_or_equipe = id de la ligne :
 * les deux ensemble permettent de retrouver l'élément modifié.
 */
@Service
public class TraceService {
	public static final Set<String> PAGES = Set.of("t_content", "t_equipe", "t_navbar", "t_charte_graphique", "t_langue", "fichier");
	static final Set<String> STATUTS = Set.of(TStatus.AJOUT, TStatus.MODIFICATION, TStatus.SUPPRESSION);

	private final TTraceModifAdminRepository traceRepository;
	private final TStatusRepository statusRepository;

	public TraceService(TTraceModifAdminRepository traceRepository, TStatusRepository statusRepository) {
		this.traceRepository = traceRepository;
		this.statusRepository = statusRepository;
	}

	public TTraceModifAdmin enregistrer(TAdmin admin, String pageModif, Integer id, String statut, String description) {
		if (pageModif == null || !PAGES.contains(pageModif)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page_modif invalide : " + pageModif);
		}
		if (statut == null || !STATUTS.contains(statut)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statut invalide : " + statut + " (AJOUT, MODIFICATION ou SUPPRESSION)");
		}
		TTraceModifAdmin t = new TTraceModifAdmin();
		t.setAdmin(admin);
		t.setDate(LocalDateTime.now());
		t.setPageModif(pageModif);
		t.setIdContentOrEquipe(id);
		t.setStatus(statusRepository.findByNom(statut)
				.orElseThrow(() -> new IllegalStateException("Statut manquant dans t_status : " + statut)));
		t.setDescription(description == null ? null : description.substring(0, Math.min(500, description.length())));
		return traceRepository.save(t);
	}
}
