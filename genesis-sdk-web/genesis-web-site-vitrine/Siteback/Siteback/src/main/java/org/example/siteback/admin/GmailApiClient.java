package org.example.siteback.admin;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Envoi d'un email par la Gmail API (OAuth 2.0), sans dépendance externe (Java 21 seulement).
 *
 * 1. Le refresh token (obtenu une seule fois, voir deploy/README.md) est échangé contre un jeton d'accès
 *    (valable environ 1 heure, gardé en mémoire jusqu'à 1 minute avant son expiration).
 * 2. L'email est construit au format MIME, encodé en base64url, puis envoyé à users/me/messages/send.
 *
 * Le compte qui envoie est celui qui a donné son autorisation (ex. genesisproject981@gmail.com).
 * Scope nécessaire : https://www.googleapis.com/auth/gmail.send
 */
public class GmailApiClient {
	public static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
	public static final String API_URL = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";

	private static final Pattern ACCESS_TOKEN = Pattern.compile("\"access_token\"\\s*:\\s*\"([^\"]+)\"");
	private static final Pattern EXPIRES_IN = Pattern.compile("\"expires_in\"\\s*:\\s*(\\d+)");
	private static final Pattern[] ERREURS = {   // du plus précis au plus général
			Pattern.compile("\"error_description\"\\s*:\\s*\"([^\"]+)\""),
			Pattern.compile("\"message\"\\s*:\\s*\"([^\"]+)\""),
			Pattern.compile("\"error\"\\s*:\\s*\"([^\"]+)\"")
	};

	private final String clientId;
	private final String clientSecret;
	private final String refreshToken;
	private final String tokenUrl;
	private final String apiUrl;
	private final HttpClient http;

	private String jeton;
	private Instant expiration = Instant.EPOCH;

	public GmailApiClient(String clientId, String clientSecret, String refreshToken) {
		this(clientId, clientSecret, refreshToken, TOKEN_URL, API_URL,
				HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
	}

	/** Adresses modifiables : utile pour les tests (faux serveur Google) */
	public GmailApiClient(String clientId, String clientSecret, String refreshToken, String tokenUrl, String apiUrl, HttpClient http) {
		this.clientId = clientId;
		this.clientSecret = clientSecret;
		this.refreshToken = refreshToken;
		this.tokenUrl = tokenUrl;
		this.apiUrl = apiUrl;
		this.http = http;
	}

	/**
	 * Envoie un email texte (UTF-8).
	 * @param from expéditeur affiché, ex. « Genesis <genesisproject981@gmail.com> » ; vide = Gmail met l'adresse du compte
	 */
	public void envoyer(String from, String to, String sujet, String texte) throws IOException, InterruptedException {
		String raw = Base64.getUrlEncoder().withoutPadding()
				.encodeToString(mime(from, to, sujet, texte).getBytes(StandardCharsets.UTF_8));
		HttpResponse<String> r = poster(raw, jetonAcces());
		if (r.statusCode() == 401) {              // jeton refusé (révoqué entre-temps) : on en redemande un et on réessaie une fois
			oublierJeton();
			r = poster(raw, jetonAcces());
		}
		if (r.statusCode() / 100 != 2) {
			throw new IOException("Gmail API : envoi refusé (" + r.statusCode() + ") " + erreur(r.body()));
		}
	}

	private HttpResponse<String> poster(String raw, String acces) throws IOException, InterruptedException {
		HttpRequest req = HttpRequest.newBuilder(URI.create(apiUrl))
				.timeout(Duration.ofSeconds(15))
				.header("Authorization", "Bearer " + acces)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString("{\"raw\":\"" + raw + "\"}"))
				.build();
		return http.send(req, HttpResponse.BodyHandlers.ofString());
	}

	/** Jeton d'accès en mémoire, ou un nouveau obtenu avec le refresh token */
	synchronized String jetonAcces() throws IOException, InterruptedException {
		if (jeton != null && Instant.now().isBefore(expiration)) return jeton;
		String form = "client_id=" + enc(clientId) + "&client_secret=" + enc(clientSecret)
				+ "&refresh_token=" + enc(refreshToken) + "&grant_type=refresh_token";
		HttpRequest req = HttpRequest.newBuilder(URI.create(tokenUrl))
				.timeout(Duration.ofSeconds(15))
				.header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(form))
				.build();
		HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString());
		Matcher m = ACCESS_TOKEN.matcher(r.body());
		if (r.statusCode() / 100 != 2 || !m.find()) {
			// invalid_grant = refresh token expiré ou révoqué (ex. écran de consentement resté en « Testing » : 7 jours)
			throw new IOException("Gmail API : jeton d'accès refusé (" + r.statusCode() + ") " + erreur(r.body()));
		}
		Matcher e = EXPIRES_IN.matcher(r.body());
		long secondes = e.find() ? Long.parseLong(e.group(1)) : 3600;
		jeton = m.group(1);
		expiration = Instant.now().plusSeconds(Math.max(0, secondes - 60));
		return jeton;
	}

	synchronized void oublierJeton() {
		jeton = null;
		expiration = Instant.EPOCH;
	}

	/** Email MIME : sujet encodé en UTF-8 (RFC 2047), texte en base64 (accents sans souci) */
	static String mime(String from, String to, String sujet, String texte) {
		StringBuilder sb = new StringBuilder();
		if (from != null && !from.isBlank()) sb.append("From: ").append(enTete(from)).append("\r\n");
		sb.append("To: ").append(enTete(to)).append("\r\n");
		sb.append("Subject: =?UTF-8?B?")
				.append(Base64.getEncoder().encodeToString(enTete(sujet).getBytes(StandardCharsets.UTF_8))).append("?=\r\n");
		sb.append("MIME-Version: 1.0\r\n");
		sb.append("Content-Type: text/plain; charset=UTF-8\r\n");
		sb.append("Content-Transfer-Encoding: base64\r\n\r\n");
		sb.append(Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII))
				.encodeToString(texte.getBytes(StandardCharsets.UTF_8)));
		sb.append("\r\n");
		return sb.toString();
	}

	/** Une valeur d'en-tête ne doit pas contenir de retour à la ligne (sinon on pourrait ajouter des en-têtes) */
	private static String enTete(String v) {
		return v == null ? "" : v.replaceAll("[\\r\\n]+", " ").trim();
	}

	private static String enc(String v) {
		return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8);
	}

	/** Message d'erreur court renvoyé par Google (jamais les secrets) */
	private static String erreur(String corps) {
		for (Pattern p : ERREURS) {
			Matcher m = p.matcher(corps == null ? "" : corps);
			if (m.find()) return m.group(1);
		}
		return "";
	}
}
