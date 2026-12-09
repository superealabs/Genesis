package org.example.siteback.admin;

import java.time.Duration;
import java.util.Locale;

import org.example.siteback.models.TParametrageDuree;
import org.example.siteback.repositories.TParametrageDureeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Lit les durées et limites de la connexion admin dans t_parametrage_duree.
 * Lu à chaque connexion : une modification en base s'applique tout de suite, sans redémarrer Siteback.
 * Si une ligne manque ou est invalide, la valeur par défaut est utilisée (et un avertissement est écrit dans les logs).
 */
@Service
public class ParametrageDureeService {
	private static final Logger log = LoggerFactory.getLogger(ParametrageDureeService.class);

	public static final String DUREE_CODE = "DUREE_CODE";
	public static final String DUREE_SESSION = "DUREE_SESSION";
	public static final String DELAI_RENVOI = "DELAI_RENVOI";
	public static final String ESSAIS_MAX = "ESSAIS_MAX";

	private final TParametrageDureeRepository repository;

	public ParametrageDureeService(TParametrageDureeRepository repository) {
		this.repository = repository;
	}

	public Duration dureeCode() { return duree(DUREE_CODE, Duration.ofMinutes(10)); }


	public Duration dureeSession() { return duree(DUREE_SESSION, Duration.ofHours(8)); }

	public Duration delaiRenvoi() { return duree(DELAI_RENVOI, Duration.ofSeconds(60)); }

	public int essaisMax() {
		TParametrageDuree p = ligne(ESSAIS_MAX);
		return p == null ? 5 : p.getValeur();
	}

	private Duration duree(String code, Duration defaut) {
		TParametrageDuree p = ligne(code);
		if (p == null) return defaut;
		return switch (p.getUnite().trim().toUpperCase(Locale.ROOT)) {
			case "SECONDES" -> Duration.ofSeconds(p.getValeur());
			case "MINUTES" -> Duration.ofMinutes(p.getValeur());
			case "HEURES" -> Duration.ofHours(p.getValeur());
			default -> {
				log.warn("t_parametrage_duree : unité inconnue « {} » pour {}, valeur par défaut utilisée", p.getUnite(), code);
				yield defaut;
			}
		};
	}

	private TParametrageDuree ligne(String code) {
		TParametrageDuree p = repository.findByCode(code).orElse(null);
		if (p == null || p.getValeur() == null || p.getValeur() <= 0 || p.getUnite() == null) {
			log.warn("t_parametrage_duree : {} absent ou invalide, valeur par défaut utilisée", code);
			return null;
		}
		return p;
	}
}
