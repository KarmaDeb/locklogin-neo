package com.github.karmadeb.locklogin.neo.common.bootstrap.dependency;

import com.github.karmadeb.locklogin.neo.common.bootstrap.relocation.Relocation;
import com.github.karmadeb.locklogin.neo.common.bootstrap.relocation.Relocator;
import com.google.gson.JsonElement;

import java.util.List;

import static com.github.karmadeb.locklogin.neo.common.bootstrap.dependency.Dependency.*;

public class DependencyRegistry {

	public void applyRelocationSettings(Dependency dependency, List<Relocation> relocations) {
		if (!Relocator.DEPENDENCIES.contains(dependency) && isGsonRelocated()) {
			relocations.add(Relocation.of("guava", "com{}google{}common"));
			relocations.add(Relocation.of("gson", "com{}google{}gson"));
		}
	}

	public boolean shouldAutoLoad(final Dependency dependency) {
		return !dependency.equals(ASM) &&
				!dependency.equals(ASM_COMMONS) &&
				!dependency.equals(JAR_RELOCATOR);
	}

	@SuppressWarnings("ConstantConditions")
	public static boolean isGsonRelocated() {
		return JsonElement.class.getName().startsWith("com.github.karmadeb");
	}
}
