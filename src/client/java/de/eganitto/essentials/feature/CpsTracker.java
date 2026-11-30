package de.eganitto.essentials.feature;

import java.util.ArrayDeque;
import java.util.Deque;

public final class CpsTracker {
	private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
	private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();

	private CpsTracker() {
	}

	public static synchronized void recordLeftClick() {
		LEFT_CLICKS.addLast(System.currentTimeMillis());
	}

	public static synchronized void recordRightClick() {
		RIGHT_CLICKS.addLast(System.currentTimeMillis());
	}

	public static synchronized int getLeftCps() {
		prune(LEFT_CLICKS);
		return LEFT_CLICKS.size();
	}

	public static synchronized int getRightCps() {
		prune(RIGHT_CLICKS);
		return RIGHT_CLICKS.size();
	}

	private static void prune(Deque<Long> deque) {
		long cutoff = System.currentTimeMillis() - 1000L;
		while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
			deque.pollFirst();
		}
	}
}
