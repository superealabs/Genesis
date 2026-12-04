package org.example.siteback.admin;

import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Envoi du code de double vérification d'une connexion admin.
 * L'email part du compte Genesis vers l'adresse de l'admin (t_admin.email), qui tape le code sur le site.
 *
 * Trois façons d'envoyer, dans cet ordre :
 *  1. Gmail API (OAuth 2.0) : GMAIL_CLIENT_ID, GMAIL_CLIENT_SECRET, GMAIL_REFRESH_TOKEN (+ GMAIL_FROM facultatif)
 *  2. SMTP : MAIL_HOST, MAIL_PORT, MAIL_USERNAME, MAIL_PASSWORD, MAIL_FROM
 *  3. Rien de configuré (développement) : le code est écrit dans les logs de Siteback.
 */
@Service
public class MailService {
	private static final Logger log = LoggerFactory.getLogger(MailService.class);

	private final JavaMailSenderImpl sender;
	private final String from;
	private final GmailApiClient gmail;
	private final String gmailFrom;

	public MailService(
			@Value("${mail.host:}") String host,
			@Value("${mail.port:587}") int port,
			@Value("${mail.username:}") String username,
			@Value("${mail.password:}") String password,
			@Value("${mail.from:}") String from,
			@Value("${gmail.client-id:}") String gmailClientId,
			@Value("${gmail.client-secret:}") String gmailClientSecret,
			@Value("${gmail.refresh-token:}") String gmailRefreshToken,
			@Value("${gmail.from:}") String gmailFrom) {
		this.from = from.isBlank() ? username : from;
		this.gmailFrom = gmailFrom;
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

	/**
	 * @param destinataire email de l'admin qui se connecte
	 * @param code         code à 6 chiffres (valable 10 minutes)
	 */
	public void envoyerCode(String destinataire, String code, String quand, String adresseIp) {
		String sujet = "Genesis · Votre code de connexion : " + code;
		String texte = "Bonjour,\n\n"
				+ "Voici votre code pour vous connecter à l'administration du site Genesis :\n\n"
				+ "        " + code + "\n\n"
				+ "Il est valable 10 minutes et ne sert qu'une fois.\n\n"
				+ "  Demande du : " + quand + "\n"
				+ (adresseIp == null || adresseIp.isBlank() ? "" : "  Adresse IP : " + adresseIp + "\n")
				+ "\nSi ce n'est pas vous, ne communiquez ce code à personne et changez votre mot de passe :\n"
				+ "quelqu'un connaît votre mot de passe, mais il ne peut pas entrer sans ce code.\n\n"
				+ "— Genesis\n";

		// 1. Gmail API
		if (gmail != null) {
			try {
				gmail.envoyer(gmailFrom, destinataire, sujet, texte);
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
		// 2. SMTP
		SimpleMailMessage m = new SimpleMailMessage();
		m.setTo(destinataire);
		if (!from.isBlank()) m.setFrom(from);
		m.setSubject(sujet);
		m.setText(texte);
		try {
			sender.send(m);
		} catch (MailException e) {
			throw indisponible(e.getMessage());
		}
	}

	private ResponseStatusException indisponible(String cause) {
		log.error("Envoi du code de connexion impossible : {}", cause);
		return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "L'email avec le code n'a pas pu être envoyé");
	}
}
