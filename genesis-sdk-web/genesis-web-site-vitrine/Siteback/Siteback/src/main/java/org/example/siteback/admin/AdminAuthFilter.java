package org.example.siteback.admin;

import java.io.IOException;
import java.util.Set;

import org.example.siteback.models.TAdmin;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Protège les écritures : tout ce qui n'est pas une lecture (POST, PUT, PATCH, DELETE),
 * ainsi que /admin/** (historique...), demande l'en-tête « Authorization: Bearer <clé> »
 * d'une connexion admin vérifiée par le code reçu par email.
 * Les visiteurs gardent la lecture libre (GET) des contenus du site.
 */
@Component
@Order(1)
public class AdminAuthFilter extends OncePerRequestFilter {
	public static final String ADMIN = "siteback.admin";

	/** Routes admin ouvertes : elles vérifient elles-mêmes ce qu'il faut */
	private static final Set<String> OUVERTES = Set.of(
			"/admin/acces", "/admin/login", "/admin/verifier", "/admin/renvoyer-code", "/admin/session", "/admin/logout");

	private final AdminService adminService;

	public AdminAuthFilter(AdminService adminService) {
		this.adminService = adminService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String path = request.getServletPath();
		String method = request.getMethod();
		boolean lecture = method.equals("GET") || method.equals("HEAD") || method.equals("OPTIONS");
		boolean protege = !OUVERTES.contains(path) && (path.startsWith("/admin/") || !lecture);
		if (!protege) {
			chain.doFilter(request, response);
			return;
		}
		TAdmin admin = adminService.adminConnecte(request.getHeader("Authorization"));
		if (admin == null) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.setContentType("application/json;charset=UTF-8");
			response.getWriter().write("{\"status\":401,\"message\":\"Connexion administrateur requise\",\"returnCode\":0}");
			return;
		}
		request.setAttribute(ADMIN, admin);
		chain.doFilter(request, response);
	}
}
