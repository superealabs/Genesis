package org.example.siteback.admin;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Jetons aléatoires (envoyés au navigateur ou par email) et leur empreinte SHA-256 (seule gardée en base). */
public final class Tokens {
	private static final SecureRandom RANDOM = new SecureRandom();

	private Tokens() {}

	public static String random() {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	public static String sha256(String value) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	/** "Bearer abc" → "abc" (null si absent) */
	public static String bearer(String authorization) {
		if (authorization == null || !authorization.startsWith("Bearer ")) return null;
		String token = authorization.substring(7).trim();
		return token.isEmpty() ? null : token;
	}
}
