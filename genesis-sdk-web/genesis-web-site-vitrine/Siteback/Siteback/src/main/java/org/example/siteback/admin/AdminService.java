package org.example.siteback.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.example.siteback.models.TAdmin;
import org.example.siteback.models.TAdminConnecte;
import org.example.siteback.models.TStatus;
import org.example.siteback.repositories.TAccesAdminRepository;
import org.example.siteback.repositories.TAdminConnecteRepository;
import org.example.siteback.repositories.TAdminRepository;
import org.example.siteback.repositories.TStatusRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Accès et connexion à l'administration, avec double vérification par email :
 *   1. verifierAcces : le raccourci clavier tapé correspond-il à t_acces_admin ?
 *   2. login         : email + mot de passe → ligne EN_ATTENTE + code à 6 chiffres envoyé à l'email de l'admin
 *   3. verifier      : l'admin tape le code reçu → nouvelle ligne CONNECTE (valable 8 h)
 *      renvoyerCode  : nouveau code (l'ancien ne marche plus)
 *   4. etat          : le navigateur vérifie avec sa clé où en est la connexion
 *   5. logout        : nouvelle ligne DECONNECTE
 * t_admin_connecte garde une ligne par étape (EN_ATTENTE, CONNECTE, DECONNECTE ou EXPIRE) avec sa date :
 * c'est l'historique des connexions. La clé du navigateur passe d'une ligne à la suivante.
 * Seules les empreintes SHA-256 sont en base : token_session = sha256(clé),
 * token_confirmation = sha256(clé + ":" + code) — le code seul ne suffit donc pas, il faut aussi la clé de l'onglet.
 */
@Service
public class AdminService {
	static final Duration DUREE_CODE = Duration.ofMinutes(10);
	static final Duration DUREE_SESSION = Duration.ofHours(8);
	static final Duration DELAI_RENVOI = Duration.ofSeconds(60);
	static final int ESSAIS_MAX = 5;

	private final TAdminRepository adminRepository;
	private final TAdminConnecteRepository connecteRepository;
	private final TAccesAdminRepository accesRepository;
	private final TStatusRepository statusRepository;
	private final MailService mailService;
	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final java.time.format.DateTimeFormatter DATE_FR =
			java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");
	/** Mauvais codes tapés par demande (clé = sha256 de la clé) ; en mémoire, pas besoin de colonne en plus */
	private final Map<String, Integer> essais = new ConcurrentHashMap<>();

	public AdminService(TAdminRepository adminRepository, TAdminConnecteRepository connecteRepository,
			TAccesAdminRepository accesRepository, TStatusRepository statusRepository, MailService mailService) {
		this.adminRepository = adminRepository;
		this.connecteRepository = connecteRepository;
		this.accesRepository = accesRepository;
		this.statusRepository = statusRepository;
		this.mailService = mailService;
	}

	/** Code à 6 chiffres (000000 à 999999) */
	static String nouveauCode() {
		return String.format("%06d", RANDOM.nextInt(1_000_000));
	}

	static String empreinteCode(String cle, String code) {
		return Tokens.sha256(cle + ":" + code);
	}

	/** Nouvelle ligne d'historique pour un admin (étape datée) */
	private TAdminConnecte etape(TAdmin admin, String statut, String tokenSession, LocalDateTime expiration) {
		TAdminConnecte ligne = new TAdminConnecte();
		ligne.setAdmin(admin);
		ligne.setDate(LocalDateTime.now());
		ligne.setStatus(status(statut));
		ligne.setTokenSession(tokenSession);
		ligne.setDateExpiration(expiration);
		return connecteRepository.save(ligne);
	}

	/** Retire les jetons d'une ligne (enregistré tout de suite : la clé peut passer à la ligne suivante) */
	private void viderJetons(TAdminConnecte ligne) {
		ligne.setTokenConfirmation(null);
		ligne.setTokenSession(null);
		connecteRepository.saveAndFlush(ligne);
	}

	/** Résultat de la vérification d'une clé : etat = CONNECTE, EN_ATTENTE ou null (clé inconnue / expirée) */
	public record Session(String etat, TAdmin admin, LocalDateTime expiration) {}

	public TStatus status(String nom) {
		return statusRepository.findByNom(nom)
				.orElseThrow(() -> new IllegalStateException("Statut manquant dans t_status : " + nom));
	}

	public String hash(String motDePasse) {
		return encoder.encode(motDePasse);
	}

	/** "shift + CTRL+g" → "ctrl+shift+g" : même écriture quel que soit l'ordre des touches */
	static String normaliser(String commande) {
		if (commande == null) return "";
		String[] touches = commande.toLowerCase(Locale.ROOT).replace(" ", "").split("\\+");
		String modifs = Arrays.stream(touches)
				.filter(t -> t.equals("ctrl") || t.equals("alt") || t.equals("shift") || t.equals("meta"))
				.sorted((a, b) -> ordre(a) - ordre(b))
				.collect(Collectors.joining("+"));
		String autres = Arrays.stream(touches)
				.filter(t -> !(t.equals("ctrl") || t.equals("alt") || t.equals("shift") || t.equals("meta")))
				.collect(Collectors.joining("+"));
		return modifs.isEmpty() ? autres : modifs + "+" + autres;
	}

	private static int ordre(String modif) {
		return switch (modif) { case "ctrl" -> 0; case "alt" -> 1; case "shift" -> 2; default -> 3; };
	}

	public boolean verifierAcces(String commande) {
		String tapee = normaliser(commande);
		return !tapee.isEmpty() && accesRepository.findAll().stream()
				.anyMatch(a -> normaliser(a.getCommande()).equals(tapee));
	}

	/** Vérifie email + mot de passe, crée la ligne EN_ATTENTE, envoie le code à l'admin. Renvoie la clé du navigateur. */
	@Transactional
	public String login(String email, String motDePasse, String adresseIp) {
		TAdmin admin = adminRepository.findByEmailIgnoreCase(email == null ? "" : email.trim()).orElse(null);
		if (admin == null || motDePasse == null || !encoder.matches(motDePasse, admin.getMdp())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
		}
		String cle = Tokens.random();
		String code = nouveauCode();
		TAdminConnecte demande = new TAdminConnecte();
		demande.setAdmin(admin);
		demande.setDate(LocalDateTime.now());
		demande.setStatus(status(TStatus.EN_ATTENTE));
		demande.setTokenConfirmation(empreinteCode(cle, code));
		demande.setTokenSession(Tokens.sha256(cle));
		demande.setDateExpiration(LocalDateTime.now().plus(DUREE_CODE));
		connecteRepository.save(demande);
		mailService.envoyerCode(admin.getEmail(), code, demande.getDate().format(DATE_FR), adresseIp);
		return cle;
	}

	/** Demande EN_ATTENTE liée à la clé du navigateur (exception 401 sinon) */
	private TAdminConnecte demandeEnAttente(String cle) {
		if (cle == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Connexion non commencée");
		TAdminConnecte demande = connecteRepository.findByTokenSession(Tokens.sha256(cle)).orElse(null);
		if (demande == null || !TStatus.EN_ATTENTE.equals(demande.getStatus().getNom())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Demande de connexion introuvable, reconnectez-vous");
		}
		return demande;
	}

	/** Met fin à une demande (code expiré ou trop d'essais) : ligne EXPIRE */
	private void expirer(TAdminConnecte demande) {
		essais.remove(demande.getTokenSession());
		viderJetons(demande);
		etape(demande.getAdmin(), TStatus.EXPIRE, null, LocalDateTime.now());
	}

	/** Code tapé par l'admin : s'il est bon, nouvelle ligne CONNECTE (8 h). Renvoie l'email de l'admin. */
	@Transactional(noRollbackFor = ResponseStatusException.class)
	public String verifier(String authorization, String code) {
		String cle = Tokens.bearer(authorization);
		TAdminConnecte demande = demandeEnAttente(cle);
		String cleHash = demande.getTokenSession();
		if (demande.getDateExpiration().isBefore(LocalDateTime.now())) {
			expirer(demande);
			throw new ResponseStatusException(HttpStatus.GONE, "Code expiré, reconnectez-vous");
		}
		String tape = code == null ? "" : code.replaceAll("\\s", "");
		boolean bon = tape.matches("\\d{6}") && MessageDigest.isEqual(
				empreinteCode(cle, tape).getBytes(StandardCharsets.UTF_8),
				demande.getTokenConfirmation() == null ? new byte[0] : demande.getTokenConfirmation().getBytes(StandardCharsets.UTF_8));
		if (!bon) {
			int n = essais.merge(cleHash, 1, Integer::sum);
			if (n >= ESSAIS_MAX) {
				expirer(demande);
				throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Trop de codes incorrects, reconnectez-vous");
			}
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Code incorrect (" + (ESSAIS_MAX - n) + " essai" + (ESSAIS_MAX - n > 1 ? "s" : "") + " restant" + (ESSAIS_MAX - n > 1 ? "s" : "") + ")");
		}
		essais.remove(cleHash);
		viderJetons(demande);                                  // code utilisable une seule fois
		etape(demande.getAdmin(), TStatus.CONNECTE, cleHash, LocalDateTime.now().plus(DUREE_SESSION));
		return demande.getAdmin().getEmail();
	}

	/** Nouveau code pour la même demande (au plus un par minute) ; le délai de 10 min repart de zéro */
	@Transactional
	public void renvoyerCode(String authorization, String adresseIp) {
		String cle = Tokens.bearer(authorization);
		TAdminConnecte demande = demandeEnAttente(cle);
		LocalDateTime dernierEnvoi = demande.getDateExpiration().minus(DUREE_CODE);
		if (dernierEnvoi.plus(DELAI_RENVOI).isAfter(LocalDateTime.now())) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Attendez une minute avant de redemander un code");
		}
		String code = nouveauCode();
		demande.setTokenConfirmation(empreinteCode(cle, code));
		demande.setDateExpiration(LocalDateTime.now().plus(DUREE_CODE));
		connecteRepository.save(demande);
		essais.remove(demande.getTokenSession());
		mailService.envoyerCode(demande.getAdmin().getEmail(), code, LocalDateTime.now().format(DATE_FR), adresseIp);
	}

	/** Vérification en base : la demande liée à cette clé est-elle vérifiée (CONNECTE) ou attend-elle le code (EN_ATTENTE) ? */
	@Transactional
	public Session etat(String authorization) {
		String cle = Tokens.bearer(authorization);
		if (cle == null) return new Session(null, null, null);
		TAdminConnecte demande = connecteRepository.findByTokenSession(Tokens.sha256(cle)).orElse(null);
		if (demande == null) return new Session(null, null, null);
		String etat = demande.getStatus().getNom();
		boolean active = TStatus.EN_ATTENTE.equals(etat) || TStatus.CONNECTE.equals(etat);
		if (!active) return new Session(null, null, null);
		if (demande.getDateExpiration().isBefore(LocalDateTime.now())) {
			expirer(demande);
			return new Session(null, null, null);
		}
		return new Session(etat, demande.getAdmin(), demande.getDateExpiration());
	}

	/** Admin connecté (code vérifié, session non expirée) ou null */
	@Transactional
	public TAdmin adminConnecte(String authorization) {
		Session s = etat(authorization);
		return TStatus.CONNECTE.equals(s.etat()) ? s.admin() : null;
	}

	@Transactional
	public void logout(String authorization) {
		String cle = Tokens.bearer(authorization);
		if (cle == null) return;
		connecteRepository.findByTokenSession(Tokens.sha256(cle)).ifPresent(d -> {
			essais.remove(d.getTokenSession());
			viderJetons(d);
			etape(d.getAdmin(), TStatus.DECONNECTE, null, LocalDateTime.now());
		});
	}
}
