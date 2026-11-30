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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class TexturePackManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("eganittos_essentials");

	private TexturePackManager() {
	}

	public static Path getResourcePacksDir() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("resourcepacks");
	}

	public static Path getActivePackDir() {
		String safeName = sanitizePackName(EssentialsConfig.get().activeCustomPack);
		return getResourcePacksDir().resolve(safeName);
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
			// Stylized "E" pixel emblem in center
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

	public static Path getTextureFileInPack(TextureTarget target) {
		return getActivePackDir().resolve("assets/minecraft").resolve(target.resourcePath);
	}

	public static boolean hasCustomTexture(TextureTarget target) {
		return Files.exists(getTextureFileInPack(target));
	}

	public static void saveCanvasToActivePack(TextureTarget target, TextureCanvas canvas) throws IOException {
		Path packDir = getActivePackDir();
		ensurePackInitialized(packDir, EssentialsConfig.get().activeCustomPack);
		Path dest = packDir.resolve("assets/minecraft").resolve(target.resourcePath);
		canvas.saveToPngFile(dest);
	}

	public static void applyCompletePreset(TextureTemplates.StylePreset preset) throws IOException {
		Path packDir = getActivePackDir();
		ensurePackInitialized(packDir, EssentialsConfig.get().activeCustomPack + " (" + preset.name + ")");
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

	public static List<String> listCustomPackNames() {
		List<String> names = new ArrayList<>();
		Path dir = getResourcePacksDir();
		try {
			Files.createDirectories(dir);
			try (Stream<Path> stream = Files.list(dir)) {
				stream.filter(Files::isDirectory)
					.filter(p -> Files.exists(p.resolve("pack.mcmeta")))
					.map(p -> p.getFileName().toString())
					.sorted()
					.forEach(names::add);
			}
		} catch (IOException e) {
			LOGGER.warn("Konnte Resource-Packs nicht auflisten", e);
		}
		String active = sanitizePackName(EssentialsConfig.get().activeCustomPack);
		if (!names.contains(active)) {
			names.add(0, active);
		}
		return names;
	}

	public static boolean activateAndReloadPack() {
		try {
			Path packDir = getActivePackDir();
			ensurePackInitialized(packDir, EssentialsConfig.get().activeCustomPack);

			Minecraft mc = Minecraft.getInstance();
			PackRepository repo = mc.getResourcePackRepository();
			repo.reload();

			String packId = "file/" + packDir.getFileName().toString();
			List<String> selected = new ArrayList<>(repo.getSelectedIds());
			selected.remove(packId);
			selected.add(packId); // Put on top for highest priority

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
