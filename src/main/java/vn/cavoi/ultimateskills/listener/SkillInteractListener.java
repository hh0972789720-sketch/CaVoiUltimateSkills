package vn.cavoi.ultimateskills.listener;

import vn.cavoi.ultimateskills.gui.SkillGuiManager;
import vn.cavoi.ultimateskills.manager.SkillManager;
import vn.cavoi.ultimateskills.model.SkillType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Chi kich hoat ky nang khi:
 * 1. Vu khi da duoc gan skill bang lenh /skill <ten skill> (co du lieu PersistentDataContainer).
 * 2. Nguoi choi bam chuot phai voi vu khi do tren tay chinh.
 * Kiem thuong chua gan skill se KHONG kich hoat bat ky ky nang nao.
 */
public final class SkillInteractListener implements Listener {
    private final SkillManager skills;
    private final SkillGuiManager gui;

    public SkillInteractListener(SkillManager skills, SkillGuiManager gui) {
        this.skills = skills;
        this.gui = gui;
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack handItem = event.getItem();
        if (handItem == null || handItem.getType().isAir()) {
            return;
        }

        SkillType boundSkill = skills.getSkillFromItem(handItem);
        if (boundSkill == null) {
            return;
        }

        event.setCancelled(true);
        skills.tryCastBoundSkill(player, boundSkill);
    }

    @EventHandler
    public void onGuiClick(InventoryClickEvent event) {
        gui.handleClick(event);
    }
}
