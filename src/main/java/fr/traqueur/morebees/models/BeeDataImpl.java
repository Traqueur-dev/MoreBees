package fr.traqueur.morebees.models;

import org.jetbrains.annotations.Nullable;
import net.kyori.adventure.text.Component;
import fr.traqueur.morebees.api.models.BeeData;
import fr.traqueur.morebees.api.models.BeeType;

public record BeeDataImpl(BeeType type, boolean hasNectar, boolean isAdult, @Nullable Component name) implements BeeData {
}
