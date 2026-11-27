/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2026  Joerg Mueller, Daniel Polansky, Christian Foltin and others.
 *
 *See COPYING for Details
 *
 *This program is free software; you can redistribute it and/or
 *modify it under the terms of the GNU General Public License
 *as published by the Free Software Foundation; either version 2
 *of the License, or (at your option) any later version.
 *
 *This program is distributed in the hope that it will be useful,
 *but WITHOUT ANY WARRANTY; without even the implied warranty of
 *MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *GNU General Public License for more details.
 *
 *You should have received a copy of the GNU General Public License
 *along with this program; if not, write to the Free Software
 *Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
 */

package freebranch.main;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Encryption of encrypted nodes and maps.
 * <p>
 * Current format: {@code AES1:<iterations>:<salt>:<iv>:<ciphertext>} (Base64
 * parts) using AES-256-GCM, which also detects tampering, with a key derived
 * from the password by PBKDF2-HMAC-SHA256.
 * <p>
 * Content written by FreeMind 1.0 and earlier (password-based DES, no prefix)
 * can still be decrypted; it is written in the current format on the next
 * save.
 * <p>
 * One instance belongs to one password. Deriving the key is deliberately
 * slow, so the instance keeps the derived key for its salt and uses a fresh
 * random IV for every encryption.
 */
public final class MapEncryption {

	public static final String PREFIX = "AES1:";
	/** PBKDF2-HMAC-SHA256 iterations for new content (OWASP 2023). */
	static final int ITERATIONS = 600000;
	private static final int MAX_ITERATIONS = 10000000;
	private static final int SALT_BYTES = 16;
	private static final int IV_BYTES = 12;
	private static final int TAG_BITS = 128;
	private static final SecureRandom RANDOM = new SecureRandom();

	private final char[] mPassword;
	private byte[] mSalt;
	private int mIterations;
	private SecretKey mKey;

	public MapEncryption(StringBuffer password) {
		mPassword = new char[password.length()];
		password.getChars(0, mPassword.length, mPassword, 0);
	}

	/** True if the text was written in the current format. */
	public static boolean isCurrentFormat(String encrypted) {
		return encrypted != null && encrypted.startsWith(PREFIX);
	}

	/** @return the encrypted text in the current format. */
	public String encrypt(String plain) {
		try {
			if (mKey == null || mIterations != ITERATIONS) {
				byte[] salt = new byte[SALT_BYTES];
				RANDOM.nextBytes(salt);
				useKey(salt, ITERATIONS);
			}
			byte[] iv = new byte[IV_BYTES];
			RANDOM.nextBytes(iv);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, mKey, new GCMParameterSpec(
					TAG_BITS, iv));
			byte[] encrypted = cipher.doFinal(plain
					.getBytes(StandardCharsets.UTF_8));
			Base64.Encoder b64 = Base64.getEncoder();
			return PREFIX + mIterations + ":" + b64.encodeToString(mSalt) + ":"
					+ b64.encodeToString(iv) + ":"
					+ b64.encodeToString(encrypted);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Encryption failed", e);
		}
	}

	/**
	 * @return the plain text, or null if the password is wrong or the
	 *         content was altered.
	 */
	public String decrypt(String encrypted) {
		if (encrypted == null) {
			return null;
		}
		if (!isCurrentFormat(encrypted)) {
			return decryptLegacy(encrypted);
		}
		String[] parts = encrypted.substring(PREFIX.length()).split(":");
		if (parts.length != 4) {
			return null;
		}
		try {
			int iterations = Integer.parseInt(parts[0]);
			if (iterations < 1 || iterations > MAX_ITERATIONS) {
				return null;
			}
			Base64.Decoder b64 = Base64.getMimeDecoder();
			byte[] salt = b64.decode(parts[1]);
			byte[] iv = b64.decode(parts[2]);
			byte[] data = b64.decode(parts[3]);
			if (mKey == null || mIterations != iterations
					|| !Arrays.equals(mSalt, salt)) {
				useKey(salt, iterations);
			}
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, mKey, new GCMParameterSpec(
					TAG_BITS, iv));
			return new String(cipher.doFinal(data), StandardCharsets.UTF_8);
		} catch (AEADBadTagException e) {
			return null; // wrong password or altered content
		} catch (IllegalArgumentException e) {
			return null; // not valid Base64 / number
		} catch (GeneralSecurityException e) {
			Resources resources = Resources.getInstance();
			if (resources != null) {
				resources.logException(e);
			}
			return null;
		}
	}

	/** Content from FreeMind 1.0: DES (and, from some Java versions, 3DES). */
	private String decryptLegacy(String encrypted) {
		StringBuffer pw = new StringBuffer().append(mPassword);
		String plain = new Tools.SingleDesEncrypter(pw).decrypt(encrypted);
		if (plain == null) {
			plain = new Tools.TripleDesEncrypter(pw).decrypt(encrypted);
		}
		return plain;
	}

	private void useKey(byte[] salt, int iterations)
			throws GeneralSecurityException {
		PBEKeySpec spec = new PBEKeySpec(mPassword, salt, iterations, 256);
		try {
			byte[] raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
					.generateSecret(spec).getEncoded();
			mKey = new SecretKeySpec(raw, "AES");
			Arrays.fill(raw, (byte) 0);
		} finally {
			spec.clearPassword();
		}
		mSalt = salt;
		mIterations = iterations;
	}

	/** True if this instance was made for exactly this password. */
	public boolean isFor(StringBuffer password) {
		if (password == null || password.length() != mPassword.length) {
			return false;
		}
		for (int i = 0; i < mPassword.length; i++) {
			if (password.charAt(i) != mPassword[i]) {
				return false;
			}
		}
		return true;
	}
}
