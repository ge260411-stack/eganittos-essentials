package de.eganitto.essentials.textures;

import com.mojang.blaze3d.platform.NativeImage;
import de.eganitto.essentials.config.EssentialsConfig;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class TexturePackManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("eganittos_essentials");
	private static final DateTimeFormatter BACKUP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");
	private static final int MAX_BACKUPS_PER_PACK = 25;

	public record BackupEntry(Path folder, String displayLabel) {
	}

	private TexturePackManager() {
	}

	public static Path getResourcePacksDir() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("resourcepacks");
	}

	public static Path getActivePackDir() {
		String safeName = sanitizePackName(EssentialsConfig.get().activeCustomPack);
		return getResourcePacksDir().resolve(safeName);
	}

	public static Path getBackupsRootForActivePack() {
		String safeName = sanitizePackName(EssentialsConfig.get().activeCustomPack);
		return EssentialsConfig.getConfigDir().resolve("backups").resolve(safeName);
	}

	public static String sanitizePackName(String raw) {
		if (raw == null || raw.isBlank()) return "Eganittos_Custom_Pack";
		String cleaned = raw.trim().replaceAll("[^a-zA-Z0-9_\\- ]", "").replace(' ', '_');
		return cleaned.isBlank() ? "Eganittos_Custom_Pack" : cleaned;
	}

	public static void ensurePackInitialized(Path packDir, String displayName) throws IOException {
		Files.createDirectories(packDir.resolve("assets/minecraft/textures/item"));
		Files.createDirectories(packDir.resolve("assets/minecraft/textures/block"));

		int fmt = SharedConstants.RESOURCE_PACK_FORMAT_MAJOR;
		String mcmeta = "{\n"
			+ "  \"pack\": {\n"
			+ "    \"description\": \"Eganitto's Essentials Studio - " + displayName + "\",\n"
			+ "    \"min_format\": " + fmt + ",\n"
			+ "    \"max_format\": " + fmt + "\n"
			+ "  }\n"
			+ "}\n";
		Files.writeString(packDir.resolve("pack.mcmeta"), mcmeta, StandardCharsets.UTF_8);

		Path packIcon = packDir.resolve("pack.png");
		if (!Files.exists(packIcon)) {
			writeDefaultPackIcon(packIcon);
		}
	}

	private static void writeDefaultPackIcon(Path path) throws IOException {
		int accent = EssentialsConfig.get().accent.primary;
		try (NativeImage img = new NativeImage(64, 64, true)) {
			for (int y = 0; y < 64; y++) {
				for (int x = 0; x < 64; x++) {
					boolean border = x < 3 || y < 3 || x >= 61 || y >= 61;
					boolean inner = (x >= 8 && x < 56 && y >= 8 && y < 56) && (x == 8 || y == 8 || x == 55 || y == 55);
					if (border) {
						img.setPixel(x, y, accent);
					} else if (inner) {
						img.setPixel(x, y, 0xFFA855F7);
					} else {
						img.setPixel(x, y, 0xFF0D1222);
					}
				}
			}
			for (int y = 18; y < 46; y++) {
				for (int x = 20; x < 26; x++) img.setPixel(x, y, accent);
			}
			for (int x = 20; x < 44; x++) {
				for (int y = 18; y < 23; y++) img.setPixel(x, y, accent);
				for (int y = 30; y < 35; y++) img.setPixel(x, y, 0xFFE0FFFF);
				for (int y = 41; y < 46; y++) img.setPixel(x, y, accent);
			}
			img.writeToFile(path);
		}
	}

	// ==================== AUTO-BACKUP & PACK-UNDO ====================

	public static Path createBackupSnapshot(String reason) {
		Path packDir = getActivePackDir();
		if (!Files.exists(packDir)) return null;
		try {
			Path backupsRoot = getBackupsRootForActivePack();
			Files.createDirectories(backupsRoot);
			String safeReason = reason.replaceAll("[^a-zA-Z0-9_\\-]", "_");
			String folderName = LocalDateTime.now().format(BACKUP_FMT) + "__" + safeReason;
			Path destDir = backupsRoot.resolve(folderName);
			copyDirectory(packDir, destDir);
			pruneOldBackups(backupsRoot);
			return destDir;
		} catch (Exception e) {
			LOGGER.warn("Konnte Backup-Snapshot nicht erstellen.", e);
			return null;
		}
	}

	private static void pruneOldBackups(Path backupsRoot) {
		try (Stream<Path> stream = Files.list(backupsRoot)) {
			List<Path> dirs = stream.filter(Files::isDirectory)
				.sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
				.toList();
			for (int i = MAX_BACKUPS_PER_PACK; i < dirs.size(); i++) {
				deleteDirectoryQuietly(dirs.get(i));
			}
		} catch (IOException ignored) {
		}
	}

	public static List<BackupEntry> listBackups() {
		List<BackupEntry> out = new ArrayList<>();
		Path backupsRoot = getBackupsRootForActivePack();
		if (!Files.exists(backupsRoot)) return out;
		try (Stream<Path> stream = Files.list(backupsRoot)) {
			List<Path> dirs = stream.filter(Files::isDirectory)
				.sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
				.toList();
			for (Path d : dirs) {
				out.add(new BackupEntry(d, formatBackupName(d.getFileName().toString())));
			}
		} catch (IOException e) {
			LOGGER.warn("Konnte Backups nicht auflisten.", e);
		}
		return out;
	}

	private static String formatBackupName(String raw) {
		String[] parts = raw.split("__", 2);
		String timePart = parts[0];
		String reason = parts.length > 1 ? parts[1].replace('_', ' ') : "Snapshot";
		if (timePart.length() >= 15) {
			String hh = timePart.substring(9, 11);
			String mm = timePart.substring(11, 13);
			String ss = timePart.substring(13, 15);
			return hh + ":" + mm + ":" + ss + " - " + reason;
		}
		return raw;
	}

	public static boolean restoreLatestBackup() {
		List<BackupEntry> backups = listBackups();
		if (backups.isEmpty()) return false;
		return restoreBackup(backups.get(0).folder());
	}

	public static boolean restoreBackup(Path backupDir) {
		if (backupDir == null || !Files.exists(backupDir)) return false;
		try {
			Path packDir = getActivePackDir();
			deleteDirectoryQuietly(packDir);
			copyDirectory(backupDir, packDir);
			// Remove the restored snapshot so repeated Undo steps walk backwards cleanly
			deleteDirectoryQuietly(backupDir);
			activateAndReloadPack();
			return true;
		} catch (Exception e) {
			LOGGER.error("Fehler beim Wiederherstellen des Backups.", e);
			return false;
		}
	}

	private static void copyDirectory(Path src, Path dst) throws IOException {
		try (Stream<Path> walk = Files.walk(src)) {
			List<Path> items = walk.toList();
			for (Path p : items) {
				Path target = dst.resolve(src.relativize(p));
				if (Files.isDirectory(p)) {
					Files.createDirectories(target);
				} else {
					Files.createDirectories(target.getParent());
					Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
				}
			}
		}
	}

	private static void deleteDirectoryQuietly(Path dir) {
		if (dir == null || !Files.exists(dir)) return;
		try (Stream<Path> walk = Files.walk(dir)) {
			List<Path> items = walk.sorted(Comparator.reverseOrder()).toList();
			for (Path p : items) {
				Files.deleteIfExists(p);
			}
		} catch (IOException ignored) {
		}
	}

	// ==================== PACK OPERATIONS ====================

	public static Path getTextureFileInPack(TextureTarget target) {
		return getActivePackDir().resolve("assets/minecraft").resolve(target.resourcePath);
	}

	public static boolean hasCustomTexture(TextureTarget target) {
		return Files.exists(getTextureFileInPack(target));
	}

	public static void saveCanvasToActivePack(TextureTarget target, TextureCanvas canvas) throws IOException {
		createBackupSnapshot("Vor_" + target.id);
		Path packDir = getActivePackDir();
		ensurePackInitialized(packDir, EssentialsConfig.get().activeCustomPack);
		Path dest = packDir.resolve("assets/minecraft").resolve(target.resourcePath);
		canvas.saveToPngFile(dest);
	}

	public static boolean deleteCustomTexture(TextureTarget target) {
		Path file = getTextureFileInPack(target);
		if (!Files.exists(file)) return false;
		createBackupSnapshot("Reset_" + target.id);
		try {
			Files.deleteIfExists(file);
			return true;
		} catch (IOException e) {
			LOGGER.warn("Konnte Textur nicht entfernen.", e);
			return false;
		}
	}

	/**
	 * Safe non-destructive preset export: creates a brand-new separate pack folder
	 * so the user's own pack is NEVER overwritten!
	 */
	public static String savePresetAsNewPack(TextureTemplates.StylePreset preset) throws IOException {
		String newPackName = sanitizePackName("Eganittos_" + preset.name);
		Path packDir = getResourcePacksDir().resolve(newPackName);
		ensurePackInitialized(packDir, preset.name);
		writePresetTexturesToDir(packDir, preset);
		return newPackName;
	}

	/**
	 * Overwrites active pack ONLY after explicit confirmation, AND always creates an automatic backup first!
	 */
	public static void applyCompletePresetWithBackup(TextureTemplates.StylePreset preset) throws IOException {
		createBackupSnapshot("Vor_Style_" + preset.id);
		Path packDir = getActivePackDir();
		ensurePackInitialized(packDir, EssentialsConfig.get().activeCustomPack + " (" + preset.name + ")");
		writePresetTexturesToDir(packDir, preset);
	}

	private static void writePresetTexturesToDir(Path packDir, TextureTemplates.StylePreset preset) throws IOException {
		Map<TextureTarget, int[]> textures = TextureTemplates.buildCompleteStylePack(preset);
		for (Map.Entry<TextureTarget, int[]> entry : textures.entrySet()) {
			Path dest = packDir.resolve("assets/minecraft").resolve(entry.getKey().resourcePath);
			Files.createDirectories(dest.getParent());
			int[] px = entry.getValue();
			try (NativeImage img = new NativeImage(16, 16, true)) {
				for (int y = 0; y < 16; y++) {
					for (int x = 0; x < 16; x++) {
						img.setPixel(x, y, px[y * 16 + x]);
					}
				}
				img.writeToFile(dest);
			}
		}
	}

	public static void copyExternalPngToImports(Path sourcePng) throws IOException {
		Path imports = EssentialsConfig.getImportsDir();
		Files.createDirectories(imports);
		Path target = imports.resolve(sourcePng.getFileName().toString());
		Files.copy(sourcePng, target, StandardCopyOption.REPLACE_EXISTING);
	}

	public static List<Path> listImportPngFiles() {
		List<Path> files = new ArrayList<>();
		Path imports = EssentialsConfig.getImportsDir();
		try {
			Files.createDirectories(imports);
			try (Stream<Path> stream = Files.list(imports)) {
				stream.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase().endsWith(".png"))
					.sorted()
					.forEach(files::add);
			}
		} catch (IOException e) {
			LOGGER.warn("Konnte Import-Ordner nicht lesen", e);
		}
		return files;
	}

	public static boolean activateAndReloadPack() {
		return activateAndReloadPackByName(sanitizePackName(EssentialsConfig.get().activeCustomPack));
	}

	public static boolean activateAndReloadPackByName(String packFolderName) {
		try {
			Path packDir = getResourcePacksDir().resolve(packFolderName);
			ensurePackInitialized(packDir, packFolderName);

			Minecraft mc = Minecraft.getInstance();
			PackRepository repo = mc.getResourcePackRepository();
			repo.reload();

			String packId = "file/" + packDir.getFileName().toString();
			List<String> selected = new ArrayList<>(repo.getSelectedIds());
			selected.remove(packId);
			selected.add(packId);

			if (repo.getAvailableIds().contains(packId)) {
				repo.setSelected(selected);
				mc.options.updateResourcePacks(repo);
				mc.reloadResourcePacks();
				return true;
			}
			return false;
		} catch (Exception e) {
			LOGGER.error("Fehler beim Aktivieren & Neuladen des Texturen-Pakets.", e);
			return false;
		}
	}

	public static boolean deactivateActivePack() {
		try {
			Path packDir = getActivePackDir();
			Minecraft mc = Minecraft.getInstance();
			PackRepository repo = mc.getResourcePackRepository();
			repo.reload();

			String packId = "file/" + packDir.getFileName().toString();
			List<String> selected = new ArrayList<>(repo.getSelectedIds());
			if (selected.remove(packId)) {
				repo.setSelected(selected);
				mc.options.updateResourcePacks(repo);
				mc.reloadResourcePacks();
				return true;
			}
			return false;
		} catch (Exception e) {
			LOGGER.error("Fehler beim Deaktivieren des Texturen-Pakets.", e);
			return false;
		}
	}

	public static Path exportActivePackAsZip() throws IOException {
		Path packDir = getActivePackDir();
		ensurePackInitialized(packDir, EssentialsConfig.get().activeCustomPack);
		Path zipPath = getResourcePacksDir().resolve(packDir.getFileName().toString() + "_Export.zip");

		try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath));
			 Stream<Path> walk = Files.walk(packDir)) {
			List<Path> allFiles = walk.filter(Files::isRegularFile).toList();
			for (Path file : allFiles) {
				String rel = packDir.relativize(file).toString().replace('\\', '/');
				zos.putNextEntry(new ZipEntry(rel));
				Files.copy(file, zos);
				zos.closeEntry();
			}
		}
		return zipPath;
	}
}
