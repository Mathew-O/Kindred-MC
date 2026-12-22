package dev.kindred.fabric.mixin;

import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.boss.dragon.EnderDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * In plain terms: lets the mod read the dragon fight's health bar, the bar a player in the fight sees at the top of its
 * screen, so an AI player knows what a human there is shown (F-22c135h).
 *
 * Technical: read-only access to the fight's {@code bossBar}; its players and percent are read, nothing is changed.
 */
@Mixin(EnderDragonFight.class)
public interface DragonFightBarAccessor {
    @Accessor("bossBar") ServerBossBar kindred$bossBar();
}
