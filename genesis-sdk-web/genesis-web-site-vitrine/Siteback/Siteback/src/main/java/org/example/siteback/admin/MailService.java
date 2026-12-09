package org.example.siteback.admin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/**
 * Envoi du code de double vérification d'une connexion admin.
 * L'email part du compte Genesis vers l'adresse de l'admin (t_admin.email), qui tape le code sur le site.
 *
 * Contenu de l'email : deux modèles à modifier sans toucher au code Java
 *  - src/main/resources/templates/email-code.html  (version mise en page, celle que l'on voit)
 *  - src/main/resources/templates/email-code.txt   (version texte, pour les messageries sans HTML)
 *  - src/main/resources/templates/email-logo.png, email-genie.png (images jointes à l'email)
 *
 * Trois façons d'envoyer, dans cet ordre :
 *  1. Gmail API (OAuth 2.0) : GMAIL_CLIENT_ID, GMAIL_CLIENT_SECRET, GMAIL_REFRESH_TOKEN (+ GMAIL_FROM facultatif)
 *  2. SMTP : MAIL_HOST, MAIL_PORT, MAIL_USERNAME, MAIL_PASSWORD, MAIL_FROM
 *  3. Rien de configuré (développement) : le code est écrit dans les logs de Siteback.
 */
@Service
public class MailService {
	private static final Logger log = LoggerFactory.getLogger(MailService.class);
	private static final String SUJET = "Votre code de connexion Genesis";
	/** Images jointes : le modèle HTML les affiche avec src="cid:…" */
	private static final String[][] IMAGES = {
			{ "genesis-logo", "templates/email-logo.png" },    // logo en haut à gauche
			{ "genesis-genie", "templates/email-genie.png" } }; // Genie en conteneur cercle (charte)

	private final JavaMailSenderImpl sender;
	private final String from;
	private final GmailApiClient gmail;
	private final String gmailFrom;
	private final String modeleHtml;
	private final Map<String, byte[]> images = new LinkedHashMap<>();
	private final String modeleTexte;
	private final ParametrageDureeService parametres;

	public MailService(
			@Value("${mail.host:}") String host,
			@Value("${mail.port:587}") int port,
			@Value("${mail.username:}") String username,
			@Value("${mail.password:}") String password,
			@Value("${mail.from:}") String from,
			@Value("${gmail.client-id:}") String gmailClientId,
			@Value("${gmail.client-secret:}") String gmailClientSecret,
			@Value("${gmail.refresh-token:}") String gmailRefreshToken,
			@Value("${gmail.from:}") String gmailFrom,
			ParametrageDureeService parametres) {
		this.parametres = parametres;
		this.from = from.isBlank() ? username : from;
		this.gmailFrom = gmailFrom;
		this.modeleHtml = new String(lireOctets("templates/email-code.html"), StandardCharsets.UTF_8);
		this.modeleTexte = new String(lireOctets("templates/email-code.txt"), StandardCharsets.UTF_8);
		for (String[] img : IMAGES) {
			// Une image manquante ne doit pas empêcher Siteback de démarrer : l'email part sans elle
			if (new ClassPathResource(img[1]).exists()) images.put(img[0], lireOctets(img[1]));
			else log.warn("Image de l'email introuvable, envoyée sans elle : {}", img[1]);
		}
		boolean gmailConfigure = !gmailClientId.isBlank() && !gmailClientSecret.isBlank() && !gmailRefreshToken.isBlank();
		this.gmail = gmailConfigure ? new GmailApiClient(gmailClientId.trim(), gmailClientSecret.trim(), gmailRefreshToken.trim()) : null;
		if (gmailConfigure) log.info("Codes de vérification envoyés par la Gmail API");
		else if (!gmailClientId.isBlank() || !gmailRefreshToken.isBlank())
			log.warn("Gmail API incomplète : il faut GMAIL_CLIENT_ID, GMAIL_CLIENT_SECRET et GMAIL_REFRESH_TOKEN");
		if (host.isBlank()) {
			this.sender = null;
			return;
		}
		JavaMailSenderImpl s = new JavaMailSenderImpl();
		s.setHost(host);
		s.setPort(port);
		s.setUsername(username);
		s.setPassword(password);
		s.setDefaultEncoding("UTF-8");
		Properties p = s.getJavaMailProperties();
		p.put("mail.smtp.auth", String.valueOf(!username.isBlank()));
		p.put("mail.smtp.starttls.enable", "true");
		p.put("mail.smtp.connectiontimeout", "10000");
		p.put("mail.smtp.timeout", "10000");
		this.sender = s;
	}

	/** Ancienne signature (avec l'adresse IP, qui n'est plus affichée) : gardée pour compatibilité */
	public void envoyerCode(String destinataire, String code, String quand, String adresseIp) {
		envoyerCode(destinataire, code, quand);
	}

	/**
	 * @param destinataire email de l'admin qui se connecte
	 * @param code         code à 6 chiffres (durée : t_parametrage_duree.DUREE_CODE)
	 * @param quand        date et heure de la demande, déjà mise en forme
	 */
	public void envoyerCode(String destinataire, String code, String quand) {
		String texte = remplir(modeleTexte, code, quand, false);
		String html = remplir(modeleHtml, code, quand, true);

		// 1. Gmail API
		if (gmail != null) {
			try {
				gmail.envoyer(gmailFrom, destinataire, SUJET, texte, html, images);
				return;
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw indisponible(e.getMessage());
			} catch (Exception e) {
				throw indisponible(e.getMessage());
			}
		}
		// 3. Rien de configuré : code dans les logs (développement uniquement)
		if (sender == null) {
			log.warn("Aucun envoi d'email configuré (Gmail API ou MAIL_HOST). Code de connexion pour {} : {}", destinataire, code);
			return;
		}
		// 2. SMTP : version texte + version HTML dans le même email
		try {
			MimeMessage m = sender.createMimeMessage();
			MimeMessageHelper h = new MimeMessageHelper(m, true, "UTF-8");
			h.setTo(destinataire);
			if (!from.isBlank()) h.setFrom(from);
			h.setSubject(SUJET);
			h.setText(texte, html);                                   // setText avant addInline (ordre imposé par Spring)
			for (Map.Entry<String, byte[]> img : images.entrySet())
				h.addInline(img.getKey(), new ByteArrayResource(img.getValue()), "image/png");
			sender.send(m);
		} catch (MailException | MessagingException e) {
			throw indisponible(e.getMessage());
		}
	}

	/** Remplace les {{…}} du modèle ; en HTML, les valeurs sont échappées */
	private String remplir(String modele, String code, String quand, boolean html) {
		return modele.replace("{{code}}", val(code, html))
				.replace("{{minutes}}", String.valueOf(parametres.dureeCode().toMinutes()))
				.replace("{{essais}}", String.valueOf(parametres.essaisMax()))
				.replace("{{date}}", val(quand, html))
				.replace("{{annee}}", String.valueOf(Year.now().getValue()));
	}

	private static String val(String v, boolean html) {
		String s = v == null ? "" : v;
		if (!html) return s;
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
	}

	private static byte[] lireOctets(String chemin) {
		try (InputStream in = new ClassPathResource(chemin).getInputStream()) {
			return in.readAllBytes();
		} catch (IOException e) {
			throw new IllegalStateException("Fichier de l'email introuvable : " + chemin, e);
		}
	}

	private ResponseStatusException indisponible(String cause) {
		log.error("Envoi du code de connexion impossible : {}", cause);
		return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "L'email avec le code n'a pas pu être envoyé");
	}
}
