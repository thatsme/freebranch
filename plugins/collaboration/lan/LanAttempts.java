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

import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Limits password guesses per computer: after MAX_TRIES joins without the
 * right password a computer is refused for a while, twice as long each
 * time (1 minute, 2, 4... at most an hour). A join counts from its start,
 * so tries made at the same time are counted too. A right password clears
 * the count.
 */
public final class LanAttempts {

	public static final int MAX_TRIES = 5;
	public static final long FIRST_BLOCK = 60_000L;
	static final long LONGEST_BLOCK = 3_600_000L;

	private static final class Record {
		int tries;
		long blockedUntil;
		long nextBlock = FIRST_BLOCK;
	}

	private final Map<InetAddress, Record> mRecords = new HashMap<>();
	private final LongSupplier mClock;

	public LanAttempts() {
		this(System::currentTimeMillis);
	}

	/** With a clock of its own (tests). */
	public LanAttempts(LongSupplier pClock) {
		mClock = pClock;
	}

	/** A join starts: false when the computer is refused for now. */
	public synchronized boolean begin(InetAddress pFrom) {
		Record r = mRecords.computeIfAbsent(pFrom, a -> new Record());
		long now = mClock.getAsLong();
		if (r.blockedUntil > now) {
			return false;
		}
		if (r.tries >= MAX_TRIES) {
			// the block is over: a new round
			r.tries = 0;
		}
		r.tries++;
		if (r.tries >= MAX_TRIES) {
			r.blockedUntil = now + r.nextBlock;
			r.nextBlock = Math.min(LONGEST_BLOCK, r.nextBlock * 2);
		}
		return true;
	}

	/** The join gave the right password. */
	public synchronized void succeeded(InetAddress pFrom) {
		mRecords.remove(pFrom);
	}
}
