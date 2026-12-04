package com.hotel.management.entity;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHasher {

	private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
	private static final String PREFIX = "pbkdf2_sha256";
	private static final int MIN_PASSWORD_LENGTH = 8;
	private static final int MAX_PASSWORD_LENGTH = 100;
	private static final int ITERATIONS = 65536;
	private static final int KEY_LENGTH = 256;
	private static final int SALT_LENGTH = 16;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private PasswordHasher() {
	}

	public static String hash(String rawPassword) {
		if (rawPassword == null || rawPassword.isBlank()) {
			throw new IllegalArgumentException("Password must not be blank");
		}
		if (rawPassword.length() < MIN_PASSWORD_LENGTH || rawPassword.length() > MAX_PASSWORD_LENGTH) {
			throw new IllegalArgumentException(
					"Password must be between " + MIN_PASSWORD_LENGTH + " and " + MAX_PASSWORD_LENGTH + " characters");
		}
		byte[] salt = new byte[SALT_LENGTH];
		SECURE_RANDOM.nextBytes(salt);
		byte[] derived = pbkdf2(rawPassword.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
		return PREFIX + "$" + ITERATIONS + "$"
				+ Base64.getEncoder().encodeToString(salt) + "$"
				+ Base64.getEncoder().encodeToString(derived);
	}

	public static boolean verify(String rawPassword, String storedHash) {
		if (rawPassword == null || rawPassword.isBlank() || storedHash == null || storedHash.isBlank()) {
			return false;
		}
		String[] parts = storedHash.split("\\$");
		if (parts.length != 4 || !PREFIX.equals(parts[0])) {
			return false;
		}
		try {
			int iterations = Integer.parseInt(parts[1]);
			if (iterations <= 0) {
				return false;
			}
			byte[] salt = Base64.getDecoder().decode(parts[2]);
			byte[] expectedHash = Base64.getDecoder().decode(parts[3]);
			if (salt.length == 0 || expectedHash.length == 0) {
				return false;
			}
			byte[] actualHash = pbkdf2(rawPassword.toCharArray(), salt, iterations, expectedHash.length * 8);
			return MessageDigest.isEqual(expectedHash, actualHash);
		} catch (IllegalArgumentException ex) {
			return false;
		}
	}

	public static boolean isSupportedHashFormat(String value) {
		if (value == null || value.isBlank()) {
			return false;
		}
		return value.startsWith(PREFIX + "$")
				|| value.startsWith("$2a$")
				|| value.startsWith("$2b$")
				|| value.startsWith("$2y$")
				|| value.startsWith("{bcrypt}")
				|| value.startsWith("{pbkdf2}")
				|| value.startsWith("{argon2}");
	}

	private static byte[] pbkdf2(char[] password, byte[] salt, int iterations, int keyLength) {
		try {
			PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyLength);
			SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
			return factory.generateSecret(spec).getEncoded();
		} catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
			throw new IllegalStateException("Failed to hash password", ex);
		}
	}
}
