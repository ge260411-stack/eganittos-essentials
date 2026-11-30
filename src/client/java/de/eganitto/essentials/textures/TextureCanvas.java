package de.eganitto.essentials.textures;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Optional;

public class TextureCanvas {
	public enum Tool {
		PEN("Pinsel"),
		ERASER("Radierer"),
		FILL("Füllen"),
		EYEDROPPER("Pipette"),
		LINE("Linie");

		public final String label;

		Tool(String label) {
			this.label = label;
		}
	}

	private static final int MAX_HISTORY = 40;

	private int size = 16;
	private int[] pixels = new int[16 * 16];
	private final Deque<int[]> undoStack = new ArrayDeque<>();
	private final Deque<int[]> redoStack = new ArrayDeque<>();
	private boolean dirty = false;

	public int getSize() {
		return size;
	}

	public boolean isDirty() {
		return dirty;
	}

	public void markClean() {
		this.dirty = false;
	}

	public int getPixel(int x, int y) {
		if (x < 0 || y < 0 || x >= size || y >= size) return 0;
		return pixels[y * size + x];
	}

	public void setPixelRaw(int x, int y, int argb) {
		if (x < 0 || y < 0 || x >= size || y >= size) return;
		pixels[y * size + x] = argb;
		dirty = true;
	}

	public void setPixelWithMirror(int x, int y, int argb, boolean mirrorX) {
		setPixelRaw(x, y, argb);
		if (mirrorX) {
			int mx = (size - 1) - x;
			setPixelRaw(mx, y, argb);
		}
	}

	public void pushUndoSnapshot() {
		undoStack.push(Arrays.copyOf(pixels, pixels.length));
		while (undoStack.size() > MAX_HISTORY) {
			undoStack.removeLast();
		}
		redoStack.clear();
	}

	public boolean canUndo() {
		return !undoStack.isEmpty();
	}

	public boolean canRedo() {
		return !redoStack.isEmpty();
	}

	public boolean undo() {
		if (undoStack.isEmpty()) return false;
		redoStack.push(Arrays.copyOf(pixels, pixels.length));
		int[] prev = undoStack.pop();
		int prevSize = (int) Math.round(Math.sqrt(prev.length));
		this.size = prevSize;
		this.pixels = prev;
		this.dirty = true;
		return true;
	}

	public boolean redo() {
		if (redoStack.isEmpty()) return false;
		undoStack.push(Arrays.copyOf(pixels, pixels.length));
		int[] next = redoStack.pop();
		int nextSize = (int) Math.round(Math.sqrt(next.length));
		this.size = nextSize;
		this.pixels = next;
		this.dirty = true;
		return true;
	}

	public void clear() {
		pushUndoSnapshot();
		Arrays.fill(pixels, 0);
		dirty = true;
	}

	public void resize(int newSize) {
		if (newSize != 16 && newSize != 32) return;
		if (newSize == this.size) return;
		pushUndoSnapshot();
		int[] scaled = new int[newSize * newSize];
		for (int y = 0; y < newSize; y++) {
			int sy = Math.min(size - 1, (y * size) / newSize);
			for (int x = 0; x < newSize; x++) {
				int sx = Math.min(size - 1, (x * size) / newSize);
				scaled[y * newSize + x] = pixels[sy * size + sx];
			}
		}
		this.size = newSize;
		this.pixels = scaled;
		this.dirty = true;
	}

	public void loadPixels(int newSize, int[] argbData) {
		pushUndoSnapshot();
		this.size = newSize;
		this.pixels = Arrays.copyOf(argbData, newSize * newSize);
		this.dirty = true;
	}

	public void floodFill(int startX, int startY, int replacementArgb) {
		if (startX < 0 || startY < 0 || startX >= size || startY >= size) return;
		int target = getPixel(startX, startY);
		if (target == replacementArgb) return;

		pushUndoSnapshot();
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		boolean[] visited = new boolean[size * size];
		queue.add(new int[]{startX, startY});
		visited[startY * size + startX] = true;

		while (!queue.isEmpty()) {
			int[] cur = queue.poll();
			int cx = cur[0];
			int cy = cur[1];
			pixels[cy * size + cx] = replacementArgb;

			int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
			for (int[] d : dirs) {
				int nx = cx + d[0];
				int ny = cy + d[1];
				if (nx >= 0 && ny >= 0 && nx < size && ny < size) {
					int idx = ny * size + nx;
					if (!visited[idx] && pixels[idx] == target) {
						visited[idx] = true;
						queue.add(new int[]{nx, ny});
					}
				}
			}
		}
		dirty = true;
	}

	public void drawLine(int x0, int y0, int x1, int y1, int argb, boolean mirrorX) {
		pushUndoSnapshot();
		int dx = Math.abs(x1 - x0);
		int dy = Math.abs(y1 - y0);
		int sx = x0 < x1 ? 1 : -1;
		int sy = y0 < y1 ? 1 : -1;
		int err = dx - dy;

		int cx = x0;
		int cy = y0;
		while (true) {
			setPixelWithMirror(cx, cy, argb, mirrorX);
			if (cx == x1 && cy == y1) break;
			int e2 = 2 * err;
			if (e2 > -dy) {
				err -= dy;
				cx += sx;
			}
			if (e2 < dx) {
				err += dx;
				cy += sy;
			}
		}
		dirty = true;
	}

	public boolean loadFromMinecraftResource(Identifier id) {
		try {
			Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(id);
			if (res.isEmpty()) return false;
			try (InputStream is = res.get().open(); NativeImage img = NativeImage.read(is)) {
				loadFromNativeImage(img);
				this.dirty = false;
				return true;
			}
		} catch (Exception e) {
			return false;
		}
	}

	public boolean loadFromPngFile(Path file) {
		if (file == null || !Files.exists(file)) return false;
		try (InputStream is = Files.newInputStream(file); NativeImage img = NativeImage.read(is)) {
			loadFromNativeImage(img);
			this.dirty = true;
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	private void loadFromNativeImage(NativeImage img) {
		pushUndoSnapshot();
		int w = img.getWidth();
		int h = img.getHeight();
		// If animated strip (e.g. fire_0 is 16x512), read first square frame!
		int frameH = (h > w && w > 0) ? w : h;
		int targetSize = (w >= 32) ? 32 : 16;
		int[] out = new int[targetSize * targetSize];
		for (int y = 0; y < targetSize; y++) {
			int sy = Math.min(frameH - 1, (y * frameH) / targetSize);
			for (int x = 0; x < targetSize; x++) {
				int sx = Math.min(w - 1, (x * w) / targetSize);
				out[y * targetSize + x] = img.getPixel(sx, sy);
			}
		}
		this.size = targetSize;
		this.pixels = out;
	}

	public void saveToPngFile(Path path) throws IOException {
		Files.createDirectories(path.getParent());
		try (NativeImage img = new NativeImage(size, size, true)) {
			for (int y = 0; y < size; y++) {
				for (int x = 0; x < size; x++) {
					img.setPixel(x, y, pixels[y * size + x]);
				}
			}
			img.writeToFile(path);
		}
		this.dirty = false;
	}
}
