package org.example.siteback.controllers;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.example.siteback.admin.AdminAuthFilter;
import org.example.siteback.admin.AdminService;
import org.example.siteback.admin.TraceService;
import org.example.siteback.dto.RestResponse;
import org.example.siteback.models.TAdmin;
import org.example.siteback.models.TTraceModifAdmin;
import org.example.siteback.repositories.TContentRepository;
import org.example.siteback.repositories.TEquipeRepository;
import org.example.siteback.repositories.TTraceModifAdminRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Administration du site : accès par raccourci clavier, connexion en deux étapes (mot de passe + code reçu par email),
 * déconnexion et historique des modifications (t_trace_modif_admin).
 */
@RestController
@RequestMapping("/admin")
@Tag(name = "Admin", description = "Accès, connexion et historique de l'administration")
public class AdminController {
	private final AdminService adminService;
	private final TraceService traceService;
	private final TTraceModifAdminRepository traceRepository;
	private final TContentRepository contentRepository;
	private final TEquipeRepository equipeRepository;

	public AdminController(AdminService adminService, TraceService traceService, TTraceModifAdminRepository traceRepository,
			TContentRepository contentRepository, TEquipeRepository equipeRepository) {
		this.adminService = adminService;
		this.traceService = traceService;
		this.traceRepository = traceRepository;
		this.contentRepository = contentRepository;
		this.equipeRepository = equipeRepository;
	}

	public record AccesRequest(String commande) {}
	public record LoginRequest(String email, String mdp) {}
	public record CodeRequest(String code) {}
	public record TraceRequest(String pageModif, Integer idContentOrEquipe, String status, String description) {}

	@Operation(summary = "Vérifie le raccourci clavier tapé (t_acces_admin)")
	@PostMapping("/acces")
	public ResponseEntity<RestResponse<Map<String, Boolean>>> acces(@RequestBody AccesRequest body) {
		boolean ok = adminService.verifierAcces(body == null ? null : body.commande());
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, ok ? "Accès autorisé" : "Accès refusé",
				Map.of("acces", ok)));
	}

	private static String adresseIp(HttpServletRequest request) {
		String ip = request.getHeader("X-Forwarded-For");
		return ip == null || ip.isBlank() ? request.getRemoteAddr() : ip.split(",")[0].trim();
	}

	@Operation(summary = "Étape 1 — email + mot de passe : envoie un code à 6 chiffres à l'email de l'admin et renvoie la clé du navigateur")
	@PostMapping("/login")
	public ResponseEntity<RestResponse<Map<String, String>>> login(@RequestBody LoginRequest body, HttpServletRequest request) {
		String cle = adminService.login(body.email(), body.mdp(), adresseIp(request));
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK,
				"Un code de vérification a été envoyé à votre adresse email", Map.of("cle", cle)));
	}

	@Operation(summary = "Étape 2 — code reçu par email (Authorization: Bearer <clé>) : ouvre la session de 8 h")
	@PostMapping("/verifier")
	public ResponseEntity<RestResponse<Map<String, String>>> verifier(
			@RequestHeader(value = "Authorization", required = false) String authorization, @RequestBody CodeRequest body) {
		String email = adminService.verifier(authorization, body == null ? null : body.code());
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "Connexion vérifiée", Map.of("email", email)));
	}

	@Operation(summary = "Renvoie un nouveau code (au plus une fois par minute)")
	@PostMapping("/renvoyer-code")
	public ResponseEntity<RestResponse<Void>> renvoyerCode(
			@RequestHeader(value = "Authorization", required = false) String authorization, HttpServletRequest request) {
		adminService.renvoyerCode(authorization, adresseIp(request));
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "Un nouveau code a été envoyé", null));
	}

	@Operation(summary = "État de la connexion liée à la clé : EN_ATTENTE (code pas encore tapé) ou CONNECTE")
	@GetMapping("/session")
	public ResponseEntity<RestResponse<Map<String, Object>>> session(@RequestHeader(value = "Authorization", required = false) String authorization) {
		AdminService.Session s = adminService.etat(authorization);
		if (s.etat() == null) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(RestResponse.buildErrorResponse(HttpStatus.UNAUTHORIZED, "Non connecté", null));
		}
		Map<String, Object> data = new LinkedHashMap<>();
		data.put("etat", s.etat());
		data.put("email", s.admin().getEmail());
		data.put("expiration", s.expiration());
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, s.etat(), data));
	}

	@Operation(summary = "Déconnexion")
	@PostMapping("/logout")
	public ResponseEntity<RestResponse<Void>> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
		adminService.logout(authorization);
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "Déconnecté", null));
	}

	@Operation(summary = "Historique des modifications, avec filtres (admin connecté)")
	@GetMapping("/traces")
	public ResponseEntity<RestResponse<Page<TTraceModifAdmin>>> traces(
			@RequestParam(required = false) String pageModif,
			@RequestParam(required = false) String status,
			@RequestParam(required = false) String email,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "50") int size) {
		Specification<TTraceModifAdmin> spec = (root, query, cb) -> {
			List<Predicate> p = new ArrayList<>();
			if (pageModif != null && !pageModif.isBlank()) p.add(cb.equal(root.get("pageModif"), pageModif));
			if (status != null && !status.isBlank()) p.add(cb.equal(root.get("status").get("nom"), status));
			if (email != null && !email.isBlank()) p.add(cb.like(cb.lower(root.get("admin").get("email")), "%" + email.toLowerCase() + "%"));
			if (debut != null) p.add(cb.greaterThanOrEqualTo(root.get("date"), debut.atStartOfDay()));
			if (fin != null) p.add(cb.lessThan(root.get("date"), fin.plusDays(1).atStartOfDay()));
			return cb.and(p.toArray(new Predicate[0]));
		};
		Page<TTraceModifAdmin> traces = traceRepository.findAll(spec,
				PageRequest.of(page, Math.min(size, 200), Sort.by(Sort.Direction.DESC, "date")));
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "Historique", traces));
	}

	@Operation(summary = "Élément modifié par une trace : t_content ou t_equipe retrouvé grâce à page_modif + id_content_or_equipe")
	@GetMapping("/traces/{id}/element")
	public ResponseEntity<RestResponse<Object>> element(@PathVariable Integer id) {
		TTraceModifAdmin t = traceRepository.findById(id).orElse(null);
		Object element = null;
		if (t != null && t.getIdContentOrEquipe() != null) {
			element = switch (t.getPageModif()) {
				case "t_content" -> contentRepository.findById(t.getIdContentOrEquipe()).orElse(null);
				case "t_equipe" -> equipeRepository.findById(t.getIdContentOrEquipe()).orElse(null);
				default -> null;
			};
		}
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK,
				element == null ? "Élément introuvable (supprimé ?)" : "Élément trouvé", element));
	}

	@Operation(summary = "GetPage : tables modifiables depuis l'administration (valeurs de page_modif)")
	@GetMapping("/pages")
	public ResponseEntity<RestResponse<List<String>>> pages() {
		return ResponseEntity.ok(RestResponse.buildSuccessResponse(HttpStatus.OK, "Pages",
				List.of("t_content", "t_equipe", "t_navbar", "t_charte_graphique", "t_langue")));
	}

	@Operation(summary = "addTracesContent : ajoute une ligne dans t_trace_modif_admin (après un ajout, une modification ou une suppression)")
	@PostMapping("/traces")
	public ResponseEntity<RestResponse<TTraceModifAdmin>> ajouterTrace(@RequestBody TraceRequest body, HttpServletRequest request) {
		TAdmin admin = (TAdmin) request.getAttribute(AdminAuthFilter.ADMIN);
		String statut = body.status();
		TTraceModifAdmin t = traceService.enregistrer(admin, body.pageModif(), body.idContentOrEquipe(), statut, body.description());
		return ResponseEntity.status(HttpStatus.CREATED).body(RestResponse.buildSuccessResponse(HttpStatus.CREATED, "Trace ajoutée", t));
	}
}
