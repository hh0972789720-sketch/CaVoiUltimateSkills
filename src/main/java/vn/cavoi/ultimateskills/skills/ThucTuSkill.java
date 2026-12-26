package vn.cavoi.ultimateskills.skills;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.ProtectionManager;
import vn.cavoi.ultimateskills.model.SkillType;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 3. Thuc Tu:
 * - Redstone & Lapis xuat hien sau nguoi choi va tien lai gan nhau.
 * - 4 khoi thach anh tim tu nang luong phia truoc, kinh tim bao quanh.
 * - Sau 3 giay ban luong nang luong xa 30 block (vung tac dong 8x8 block).
 */
public final class ThucTuSkill {
    private static final SkillType TYPE = SkillType.THUC_TU;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public ThucTuSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        World world = caster.getWorld();
        double chargeSeconds = config.getDouble(TYPE, "charge-seconds", 3.0);
        double beamRange = config.getDouble(TYPE, "beam-range", 30.0);
        double impactSize = config.getDouble(TYPE, "impact-size", 8.0);
        int amethystCount = Math.max(4, config.getInt(TYPE, "amethyst-count", 4));
        double damage = config.getDouble(TYPE, "damage", 24.0);
        double knockback = config.getDouble(TYPE, "knockback-strength", 1.8);
        double density = config.getDouble(TYPE, "particle-density", 1.3);
        float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        List<BlockDisplay> displays = new ArrayList<>();

        BlockDisplay redstoneDisplay = spawnBlockDisplay(world, caster.getLocation(), Material.REDSTONE_BLOCK, 0.85f);
        BlockDisplay lapisDisplay = spawnBlockDisplay(world, caster.getLocation(), Material.LAPIS_BLOCK, 0.85f);
        BlockDisplay purpleGlassShell = spawnBlockDisplay(world, caster.getLocation(), Material.PURPLE_STAINED_GLASS, 1.85f);
        displays.add(redstoneDisplay);
        displays.add(lapisDisplay);
        displays.add(purpleGlassShell);

        List<BlockDisplay> amethystDisplays = new ArrayList<>(amethystCount);
        for (int i = 0; i < amethystCount; i++) {
            BlockDisplay amethyst = spawnBlockDisplay(world, caster.getLocation(), Material.AMETHYST_BLOCK, 0.55f);
            amethystDisplays.add(amethyst);
            displays.add(amethyst);
        }
        trackedDisplays.addAll(displays);

        int chargeTicks = Math.max(20, (int) (chargeSeconds * 20));
        Particle.DustOptions redDust = new Particle.DustOptions(Color.fromRGB(239, 68, 68), 1.3f);
        Particle.DustOptions blueDust = new Particle.DustOptions(Color.fromRGB(59, 130, 246), 1.3f);
        Particle.DustOptions purpleDust = new Particle.DustOptions(Color.fromRGB(168, 85, 247), 1.9f);

        world.playSound(caster.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, volume, 1.25f);

        new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!caster.isOnline() || caster.isDead()) {
                    cleanup();
                    cancel();
                    return;
                }

                tick++;
                double progress = Math.min(1.0, (double) tick / chargeTicks);

                Location eye = caster.getEyeLocation();
                Vector forward = eye.getDirection().normalize();
                Vector right = forward.clone().crossProduct(new Vector(0, 1, 0)).normalize();
                if (right.lengthSquared() < 0.01) {
                    right = new Vector(1, 0, 0);
                }
                Vector up = right.clone().crossProduct(forward).normalize();

                Location backCenter = eye.clone().add(forward.clone().multiply(-1.7)).add(0, -0.15, 0);
                double lateralOffset = (1.0 - progress) * 2.1;
                Location redLoc = backCenter.clone().add(right.clone().multiply(-lateralOffset));
                Location lapisLoc = backCenter.clone().add(right.clone().multiply(lateralOffset));

                redstoneDisplay.teleport(redLoc);
                lapisDisplay.teleport(lapisLoc);
                world.spawnParticle(Particle.DUST, redLoc, 2, 0.15, 0.15, 0.15, redDust);
                world.spawnParticle(Particle.DUST, lapisLoc, 2, 0.15, 0.15, 0.15, blueDust);

                Location frontCore = eye.clone().add(forward.clone().multiply(2.8));
                float shellScale = (float) (1.2 + progress * 1.15);
                purpleGlassShell.setTransformation(new Transformation(
                        new Vector3f(-shellScale / 2f, -shellScale / 2f, -shellScale / 2f),
                        new AxisAngle4f((float) (tick * 0.11), 1f, 1f, 0f),
                        new Vector3f(shellScale, shellScale, shellScale),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
                purpleGlassShell.teleport(frontCore);

                double orbitR = 1.65 - progress * 0.9;
                for (int i = 0; i < amethystDisplays.size(); i++) {
                    double angle = (Math.PI * 2.0 * i) / amethystDisplays.size() + tick * 0.22;
                    Location aLoc = frontCore.clone()
                            .add(right.clone().multiply(Math.cos(angle) * orbitR))
                            .add(up.clone().multiply(Math.sin(angle) * orbitR));
                    amethystDisplays.get(i).teleport(aLoc);
                    if (tick % 2 == 0) {
                        world.spawnParticle(Particle.DUST, aLoc, 1, 0.1, 0.1, 0.1, purpleDust);
                    }
                }

                if (tick % 10 == 0) {
                    world.playSound(frontCore, Sound.BLOCK_AMETHYST_BLOCK_CHIME, volume, 0.7f + (float) progress * 0.9f);
                }

                if (tick >= chargeTicks) {
                    fireBeam(world, caster, frontCore, forward, beamRange, impactSize, damage, knockback, density, volume, purpleDust);
                    cleanup();
                    cancel();
                }
            }

            private void cleanup() {
                for (BlockDisplay bd : displays) {
                    if (bd.isValid()) {
                        bd.remove();
                    }
                    trackedDisplays.remove(bd);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private void fireBeam(
            World world,
            Player caster,
            Location origin,
            Vector dir,
            double range,
            double impactSize,
            double damage,
            double knockback,
            double density,
            float volume,
            Particle.DustOptions purpleDust
    ) {
        double halfImpact = impactSize / 2.0;
        Set<UUID> hitEntities = new HashSet<>();

        world.playSound(origin, Sound.ENTITY_WARDEN_SONIC_BOOM, volume, 0.85f);
        world.playSound(origin, Sound.ENTITY_GENERIC_EXPLODE, volume * 0.9f, 1.15f);

        double step = 0.9;
        for (double d = 0; d <= range; d += step) {
            Location point = origin.clone().add(dir.clone().multiply(d));
            if (!protection.canUseSkillAt(caster, point)) {
                break;
            }

            world.spawnParticle(Particle.DUST, point, Math.max(2, (int) (5 * density)), halfImpact * 0.45, halfImpact * 0.45, halfImpact * 0.45, purpleDust);
            if (((int) (d / step)) % 2 == 0) {
                world.spawnParticle(Particle.DRAGON_BREATH, point, Math.max(2, (int) (4 * density)), halfImpact * 0.35, halfImpact * 0.35, halfImpact * 0.35, 0.03);
            }
            if (((int) (d / step)) % 5 == 0) {
                world.spawnParticle(Particle.SONIC_BOOM, point, 1, 0, 0, 0, 0);
            }

            for (Entity entity : world.getNearbyEntities(point, halfImpact, halfImpact, halfImpact)) {
                if (!(entity instanceof LivingEntity living)) continue;
                if (hitEntities.contains(living.getUniqueId())) continue;
                if (!protection.canDamageEntity(caster, living)) continue;

                hitEntities.add(living.getUniqueId());
                living.damage(damage, caster);
                living.setVelocity(dir.clone().multiply(knockback).setY(0.45));
            }
        }
    }

    private BlockDisplay spawnBlockDisplay(World world, Location loc, Material material, float scale) {
        return world.spawn(loc, BlockDisplay.class, entity -> {
            entity.setBlock(material.createBlockData());
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setPersistent(false);
            entity.setTransformation(new Transformation(
                    new Vector3f(-scale / 2f, -scale / 2f, -scale / 2f),
                    new AxisAngle4f(0f, 0f, 1f, 0f),
                    new Vector3f(scale, scale, scale),
                    new AxisAngle4f(0f, 0f, 1f, 0f)
            ));
        });
    }
}
