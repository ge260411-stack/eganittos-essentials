package de.eganitto.essentials.module;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ClientModule {
	public enum Category {
		ALL("Alle"),
		HUD("HUD"),
		VISUAL("Visual"),
		COMFORT("Komfort"),
		UTILITY("Utility");

		public final String label;

		Category(String label) {
			this.label = label;
		}
	}

	public final String id;
	public final String name;
	public final Category category;
	public final String description;
	public final String searchTags;
	private final BooleanSupplier getter;
	private final Consumer<Boolean> setter;
	private final Supplier<String> extraLabelSupplier;
	private final Runnable extraAction;

	public ClientModule(
		String id,
		String name,
		Category category,
		String description,
		String searchTags,
		BooleanSupplier getter,
		Consumer<Boolean> setter,
		Supplier<String> extraLabelSupplier,
		Runnable extraAction
	) {
		this.id = id;
		this.name = name;
		this.category = category;
		this.description = description;
		this.searchTags = searchTags.toLowerCase();
		this.getter = getter;
		this.setter = setter;
		this.extraLabelSupplier = extraLabelSupplier;
		this.extraAction = extraAction;
	}

	public boolean isEnabled() {
		return getter.getAsBoolean();
	}

	public void toggle() {
		setter.accept(!isEnabled());
	}

	public boolean hasExtraOption() {
		return extraLabelSupplier != null && extraAction != null;
	}

	public String getExtraLabel() {
		return extraLabelSupplier != null ? extraLabelSupplier.get() : "";
	}

	public void triggerExtra() {
		if (extraAction != null) {
			extraAction.run();
		}
	}

	public boolean matchesSearch(String query) {
		if (query == null || query.isBlank()) {
			return true;
		}
		String q = query.trim().toLowerCase();
		return name.toLowerCase().contains(q)
			|| description.toLowerCase().contains(q)
			|| category.label.toLowerCase().contains(q)
			|| searchTags.contains(q);
	}
}
