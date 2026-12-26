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
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/**
 * 2. Thien Dao Giang Lam:
 * - Gan vao bat ky vu khi/kiem nao bang /skill thiendao.
 * - Chuot phai de trieu hoi kiem vang khong lo tren troi.
 * - Giang xuong vi tri nguoi choi dang nhin (toi da 30 block, ban kinh sat thuong 5 block).
 * - Cooldown mac dinh: 40 giay.
 */
public final class ThienDaoGiangLamSkill {
    private static final SkillType TYPE = SkillType.THIEN_DAO_GIANG_LAM;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public ThienDaoGiangLamSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        double maxRange = config.getDouble(TYPE, "max-range", 30.0);
        double damageRadius = config.getDouble(TYPE, "damage-radius", 5.0);
        double damage = config.getDouble(TYPE, "damage", 18.0);
        float scale = (float) config.getDouble(TYPE, "sword-scale", 7.5);
        double spawnHeight = config.getDouble(TYPE, "spawn-height", 22.0);
        double fallSpeed = config.getDouble(TYPE, "fall-speed", 38.0);
        double density = config.getDouble(TYPE, "particle-density", 1.2);
        float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        Location targetLoc = resolveLookLocation(caster, maxRange);
        if (!protection.canUseSkillAt(caster, targetLoc)) {
            caster.sendMessage(config.formatMessage("protected-area", Map.of()));
            return false;
        }

        World world = targetLoc.getWorld();
        Location skyLoc = targetLoc.clone().add(0, spawnHeight, 0);

        ItemDisplay goldenSword = world.spawn(skyLoc, ItemDisplay.class, entity -> {
            entity.setItemStack(new ItemStack(Material.GOLDEN_SWORD));
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setPersistent(false);
            entity.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new AxisAngle4f((float) (Math.PI * 1.25), 0f, 0f, 1f),
                    new Vector3f(scale, scale, scale),
                    new AxisAngle4f(0f, 0f, 1f, 0f)
            ));
        });
        trackedDisplays.add(goldenSword);

        world.playSound(targetLoc, Sound.BLOCK_BELL_RESONATE, volume, 0.7f);
        world.playSound(skyLoc, Sound.ITEM_TRIDENT_THUNDER, volume, 0.85f);

        Particle.DustOptions goldDust = new Particle.DustOptions(Color.fromRGB(245, 158, 11), 1.6f);
        double fallPerTick = fallSpeed / 20.0;

        new BukkitRunnable() {
            int tick = 0;
            boolean impacted = false;
            int lingerTicks = 0;
            double currentY = skyLoc.getY();

            @Override
            public void run() {
                tick++;
                if (!goldenSword.isValid()) {
                    cleanup();
                    cancel();
                    return;
                }

                if (tick % 2 == 0 && !impacted) {
                    int points = Math.max(18, (int) (28 * density));
                    for (int i = 0; i < points; i++) {
                        double a = (Math.PI * 2.0 * i) / points + tick * 0.08;
                        Location p = targetLoc.clone().add(
                                Math.cos(a) * damageRadius,
                                0.15,
                                Math.sin(a) * damageRadius
                        );
                        world.spawnParticle(Particle.DUST, p, 1, 0, 0, 0, goldDust);
                    }
                }

                if (tick <= 14) {
                    world.spawnParticle(Particle.END_ROD, skyLoc, Math.max(2, (int) (6 * density)), 1.5, 2.0, 1.5, 0.05);
                    return;
                }

                if (!impacted) {
                    currentY -= fallPerTick;
                    if (currentY <= targetLoc.getY() + 2.2) {
                        currentY = targetLoc.getY() + 2.2;
                        impacted = true;
                        triggerImpact(world, caster, targetLoc, damageRadius, damage, density, volume, goldDust);
                    }
                    Location nextLoc = new Location(world, targetLoc.getX(), currentY, targetLoc.getZ());
                    goldenSword.teleport(nextLoc);
                    world.spawnParticle(Particle.FLAME, nextLoc, Math.max(2, (int) (6 * density)), 0.7, 1.2, 0.7, 0.04);
                } else {
                    lingerTicks++;
                    if (lingerTicks >= 28) {
                        world.spawnParticle(Particle.CLOUD, targetLoc.clone().add(0, 1.5, 0), 12, 1.2, 1.5, 1.2, 0.04);
                        cleanup();
                        cancel();
                    }
                }
            }

            private void cleanup() {
                if (goldenSword.isValid()) {
                    goldenSword.remove();
                }
                trackedDisplays.remove(goldenSword);
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private void triggerImpact(
            World world,
            Player caster,
            Location center,
            double radius,
            double damage,
            double density,
            float volume,
            Particle.DustOptions goldDust
    ) {
        world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, volume, 0.65f);
        world.playSound(center, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, volume * 0.85f, 0.9f);
        world.spawnParticle(Particle.EXPLOSION_EMITTER, center.clone().add(0, 1, 0), 2, 0.5, 0.5, 0.5, 0);

        int ringPoints = Math.max(28, (int) (42 * density));
        for (int i = 0; i < ringPoints; i++) {
            double a = (Math.PI * 2.0 * i) / ringPoints;
            Location p = center.clone().add(Math.cos(a) * radius, 0.35, Math.sin(a) * radius);
            world.spawnParticle(Particle.DUST, p, 2, 0.1, 0.2, 0.1, goldDust);
            world.spawnParticle(Particle.END_ROD, p, 1, 0.05, 0.4, 0.05, 0.1);
        }

        for (Entity entity : world.getNearbyEntities(center, radius, radius + 2.0, radius)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (!protection.canDamageEntity(caster, living)) continue;

            living.damage(damage, caster);
            Vector knock = living.getLocation().toVector().subtract(center.toVector());
            if (knock.lengthSquared() < 0.01) {
                knock = new Vector(0, 0.6, 0);
            } else {
                knock.normalize().multiply(0.9).setY(0.55);
            }
            living.setVelocity(knock);
        }
    }

    private Location resolveLookLocation(Player caster, double maxRange) {
        RayTraceResult ray = caster.rayTraceBlocks(maxRange);
        if (ray != null && ray.getHitPosition() != null) {
            return ray.getHitPosition().toLocation(caster.getWorld());
        }
        return caster.getEyeLocation().add(caster.getLocation().getDirection().normalize().multiply(maxRange));
    }
}
