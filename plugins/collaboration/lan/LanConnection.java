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

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * One TCP connection of a shared map session. Frames are a length, a flag
 * (plain or encrypted) and the compressed message. Reading and writing run
 * on their own (virtual) threads: sending never blocks the caller, and the
 * listener is told about each message and about the end of the connection.
 */
public final class LanConnection {

	static final int MAX_FRAME = 64 * 1024 * 1024;
	private static final byte PLAIN = 0, SEALED = 1;
	private static final byte[] CLOSE = new byte[0];

	/** Told on the reader thread; must hand work to the EDT itself. */
	public interface Listener {
		void received(LanConnection connection, LanMessage message);

		void closed(LanConnection connection, Exception cause);
	}

	private final Socket mSocket;
	private final DataInputStream mIn;
	private final DataOutputStream mOut;
	private final BlockingQueue<byte[]> mQueue = new LinkedBlockingQueue<>();
	private volatile LanCrypto mCrypto;
	/*
	 * Every sealed message is bound to the session (the host's random
	 * challenge), to its direction and to its number in that direction, so
	 * a recorded message cannot be played again, sent back to its sender or
	 * moved to another connection: it would not open.
	 */
	private byte[] mSession = new byte[0];
	private byte mSendDirection, mReceiveDirection;
	private long mSent, mReceived;
	private final Object mSendLock = new Object();
	private volatile boolean mLastSealed;
	private volatile Listener mListener;
	private volatile boolean mClosed;
	/** Session data kept with the connection (participant id...). */
	public volatile Object attachment;

	public LanConnection(Socket socket) throws IOException {
		mSocket = socket;
		socket.setTcpNoDelay(true);
		mIn = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
		mOut = new DataOutputStream(new BufferedOutputStream(socket
				.getOutputStream()));
	}

	/**
	 * From now on messages are sealed and must arrive sealed, bound to the
	 * session pSession (the host's challenge) and numbered in each
	 * direction. pHost: this end is the host. A null crypto goes back to
	 * plain messages (the host's refusal of a wrong password).
	 */
	public void setCrypto(LanCrypto crypto, byte[] pSession, boolean pHost) {
		synchronized (mSendLock) {
			mCrypto = crypto;
			mSession = pSession == null ? new byte[0] : pSession.clone();
			mSendDirection = (byte) (pHost ? 'H' : 'G');
			mReceiveDirection = (byte) (pHost ? 'G' : 'H');
			mSent = 0;
			mReceived = 0;
		}
	}

	/** Whether the last message read was sealed (not plain). */
	public boolean lastWasSealed() {
		return mLastSealed;
	}

	/** The authenticated context of message number pNumber in pDirection. */
	private byte[] context(byte pDirection, long pNumber) {
		byte[] c = new byte[mSession.length + 9];
		System.arraycopy(mSession, 0, c, 0, mSession.length);
		c[mSession.length] = pDirection;
		for (int i = 0; i < 8; i++) {
			c[mSession.length + 1 + i] = (byte) (pNumber >>> (56 - 8 * i));
		}
		return c;
	}

	/** Starts the reader and writer threads. */
	public void start(Listener listener) {
		mListener = listener;
		Thread.ofVirtual().name("lan-read").start(this::readLoop);
		Thread.ofVirtual().name("lan-write").start(this::writeLoop);
	}

	/**
	 * Reads one message on the calling thread (for the handshake, before
	 * start). A plain message is accepted only when plain is true.
	 */
	public LanMessage readNow(boolean plainAllowed) throws Exception {
		return read(plainAllowed);
	}

	/** Writes one message on the calling thread (handshake). */
	public void sendNow(LanMessage message, boolean seal) throws Exception {
		byte[] frame;
		synchronized (mSendLock) {
			frame = frame(message, seal);
		}
		synchronized (this) {
			writeFrame(frame);
		}
	}

	/** Queues a message (sealed when a key is set). */
	public void send(LanMessage message) {
		if (mClosed) {
			return;
		}
		try {
			// numbered and queued together: the numbers stay in send order
			synchronized (mSendLock) {
				mQueue.add(frame(message, mCrypto != null));
			}
		} catch (Exception e) {
			close(e);
		}
	}

	/** Under mSendLock: a sealed frame takes the next number. */
	private byte[] frame(LanMessage message, boolean seal) throws Exception {
		byte[] body = deflate(message.encode());
		byte[] payload = seal ? mCrypto.seal(body, context(mSendDirection,
				mSent++)) : body;
		byte[] frame = new byte[payload.length + 1];
		frame[0] = seal ? SEALED : PLAIN;
		System.arraycopy(payload, 0, frame, 1, payload.length);
		return frame;
	}

	private void writeFrame(byte[] frame) throws IOException {
		mOut.writeInt(frame.length);
		mOut.write(frame);
		mOut.flush();
	}

	private LanMessage read(boolean plainAllowed) throws Exception {
		int length = mIn.readInt();
		if (length < 1 || length > MAX_FRAME) {
			throw new IOException("bad frame");
		}
		byte[] frame = new byte[length];
		mIn.readFully(frame);
		byte[] payload = new byte[length - 1];
		System.arraycopy(frame, 1, payload, 0, payload.length);
		byte[] body;
		if (frame[0] == SEALED) {
			if (mCrypto == null) {
				throw new IOException("unexpected sealed frame");
			}
			// only the next message from the other side opens
			body = mCrypto.open(payload, context(mReceiveDirection,
					mReceived));
			mReceived++;
			mLastSealed = true;
		} else if (plainAllowed || mCrypto == null) {
			body = payload;
			mLastSealed = false;
		} else {
			throw new IOException("plain frame in a sealed session");
		}
		return LanMessage.decode(inflate(body));
	}

	private void readLoop() {
		Exception cause = null;
		try {
			while (!mClosed) {
				mListener.received(this, read(false));
			}
		} catch (EOFException e) {
			// the other side closed
		} catch (Exception e) {
			cause = e;
		}
		close(cause);
	}

	private void writeLoop() {
		try {
			while (true) {
				byte[] frame = mQueue.take();
				if (frame == CLOSE) {
					break;
				}
				synchronized (this) {
					writeFrame(frame);
				}
			}
		} catch (Exception e) {
			close(e);
		}
	}

	/** Sends what is queued, then closes. */
	public void closeAfterSending() {
		mQueue.add(CLOSE);
		Thread.ofVirtual().start(() -> {
			try {
				Thread.sleep(500);
			} catch (InterruptedException e) {
				// close now
			}
			close(null);
		});
	}

	public void close(Exception cause) {
		if (mClosed) {
			return;
		}
		mClosed = true;
		mQueue.add(CLOSE);
		try {
			mSocket.close();
		} catch (IOException e) {
			// already closed
		}
		Listener l = mListener;
		if (l != null) {
			l.closed(this, cause);
		}
	}

	public boolean isClosed() {
		return mClosed;
	}

	public String remoteAddress() {
		return String.valueOf(mSocket.getRemoteSocketAddress());
	}

	static byte[] deflate(byte[] data) {
		Deflater d = new Deflater(Deflater.BEST_SPEED);
		d.setInput(data);
		d.finish();
		java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(
				Math.max(64, data.length / 2));
		byte[] buffer = new byte[8192];
		while (!d.finished()) {
			out.write(buffer, 0, d.deflate(buffer));
		}
		d.end();
		return out.toByteArray();
	}

	static byte[] inflate(byte[] data) throws IOException {
		Inflater i = new Inflater();
		i.setInput(data);
		java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(
				data.length * 3);
		byte[] buffer = new byte[8192];
		try {
			while (!i.finished()) {
				int n = i.inflate(buffer);
				if (n == 0 && (i.needsInput() || i.needsDictionary())) {
					throw new IOException("truncated message");
				}
				out.write(buffer, 0, n);
				if (out.size() > MAX_FRAME) {
					throw new IOException("message too large");
				}
			}
		} catch (DataFormatException e) {
			throw new IOException(e);
		} finally {
			i.end();
		}
		return out.toByteArray();
	}
}
