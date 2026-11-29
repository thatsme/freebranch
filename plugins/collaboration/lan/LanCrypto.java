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

package plugins.collaboration.lan;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Encryption of a shared map session: a 256-bit AES key derived from the
 * room password and the session's random salt (PBKDF2), and every message
 * sealed with AES-GCM (a fresh random nonce each time), so it is both
 * secret and tamper-proof. The password itself is never sent.
 */
public final class LanCrypto {

	static final int SALT_LENGTH = 16;
	private static final int NONCE_LENGTH = 12;
	private static final int TAG_BITS = 128;
	private static final int ITERATIONS = 210_000;
	private static final SecureRandom RANDOM = new SecureRandom();

	private final SecretKeySpec mKey;

	public LanCrypto(char[] password, byte[] salt)
			throws GeneralSecurityException {
		PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, 256);
		try {
			byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
					.generateSecret(spec).getEncoded();
			mKey = new SecretKeySpec(key, "AES");
		} finally {
			spec.clearPassword();
		}
	}

	/**
	 * The secret a session key is derived from: the room password, and for an
	 * encrypted map also the map password, so that knowing the room password
	 * alone does not open the edits of an encrypted map.
	 */
	public static char[] secret(char[] roomPassword, char[] mapPassword) {
		if (mapPassword == null) {
			return roomPassword.clone();
		}
		char[] s = new char[roomPassword.length + 1 + mapPassword.length];
		System.arraycopy(roomPassword, 0, s, 0, roomPassword.length);
		s[roomPassword.length] = '\u0000';
		System.arraycopy(mapPassword, 0, s, roomPassword.length + 1,
				mapPassword.length);
		return s;
	}

	public static byte[] random(int length) {
		byte[] b = new byte[length];
		RANDOM.nextBytes(b);
		return b;
	}

	/** nonce + ciphertext (with authentication tag). */
	public byte[] seal(byte[] plain) throws GeneralSecurityException {
		return seal(plain, null);
	}

	/**
	 * As seal(plain), and the message is bound to pContext (authenticated,
	 * not sent): it opens only with the same context.
	 */
	public byte[] seal(byte[] plain, byte[] pContext)
			throws GeneralSecurityException {
		byte[] nonce = random(NONCE_LENGTH);
		Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
		c.init(Cipher.ENCRYPT_MODE, mKey, new GCMParameterSpec(TAG_BITS, nonce));
		if (pContext != null) {
			c.updateAAD(pContext);
		}
		byte[] sealed = c.doFinal(plain);
		byte[] out = new byte[NONCE_LENGTH + sealed.length];
		System.arraycopy(nonce, 0, out, 0, NONCE_LENGTH);
		System.arraycopy(sealed, 0, out, NONCE_LENGTH, sealed.length);
		return out;
	}

	/** Throws when the data was not sealed with the same key or changed. */
	public byte[] open(byte[] data) throws GeneralSecurityException {
		return open(data, null);
	}

	/** As open(data), for a message sealed with the context pContext. */
	public byte[] open(byte[] data, byte[] pContext)
			throws GeneralSecurityException {
		if (data.length < NONCE_LENGTH + TAG_BITS / 8) {
			throw new GeneralSecurityException("message too short");
		}
		Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
		c.init(Cipher.DECRYPT_MODE, mKey, new GCMParameterSpec(TAG_BITS, data,
				0, NONCE_LENGTH));
		if (pContext != null) {
			c.updateAAD(pContext);
		}
		return c.doFinal(data, NONCE_LENGTH, data.length - NONCE_LENGTH);
	}
}
