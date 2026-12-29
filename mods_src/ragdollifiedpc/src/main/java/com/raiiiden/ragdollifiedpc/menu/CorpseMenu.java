package com.raiiiden.ragdollifiedpc.menu;

import com.raiiiden.ragdollified.compat.CuriosCompat;
import com.raiiiden.ragdollifiedpc.compat.RummageCompat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class CorpseMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176;
    private static final int SLOT = 18;
    private static final int LEFT = 8;
    private static final int BUTTON_ROW_Y = 17;
    private static final int BUTTON_HEIGHT = 12;
    public static final int BTN_TAKE_ALL = 0;
    public static final int BTN_SWAP = 1;
    private final Container corpse;
    private final int corpseSlots;
    private final List<String> curioIds;
    private final int imageHeight;
    private final int equipDividerY;
    private final int curioDividerY;
    private final int playerDividerY;
    private final int inventoryLabelY;

    public CorpseMenu(int id, Inventory playerInv, FriendlyByteBuf buf) {
        this(id, playerInv, readCurioIds(buf));
    }

    private CorpseMenu(int id, Inventory playerInv, List<String> curioIds) {
        this(id, playerInv, new SimpleContainer(41 + curioIds.size()), curioIds);
    }

    private static List<String> readCurioIds(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<String> ids = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            ids.add(buf.readUtf());
        }

        return ids;
    }

    public CorpseMenu(int id, Inventory playerInv, Container corpse, List<String> curioIds) {
        super((MenuType)ModMenus.CORPSE.get(), id);
        this.corpse = corpse;
        this.curioIds = curioIds;
        corpse.startOpen(playerInv.player);
        Player owner = playerInv.player;
        int n = curioIds.size();
        int curioRows = (n + 8) / 9;
        this.corpseSlots = 41 + n;
        int armorRowY = 33;
        int curiosStartY;
        int equipBottomY;
        if (n > 0) {
            this.curioDividerY = armorRowY + 18 + 2;
            curiosStartY = this.curioDividerY + 5;
            equipBottomY = curiosStartY + curioRows * 18;
        } else {
            this.curioDividerY = -1;
            curiosStartY = armorRowY;
            equipBottomY = armorRowY + 18;
        }

        this.equipDividerY = equipBottomY + 3;
        int lootGridY = this.equipDividerY + 6;
        int lootBottomY = lootGridY + 72;
        this.playerDividerY = lootBottomY + 3;
        int playerInvY = this.playerDividerY + 13;
        this.inventoryLabelY = playerInvY - 11;
        int playerInvBottomY = playerInvY + 54 + 4 + 18;
        this.imageHeight = playerInvBottomY + 7;
        this.addSlot(armorSlot(corpse, 39, colX(0), armorRowY, EquipmentSlot.HEAD, owner, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET));
        this.addSlot(armorSlot(corpse, 38, colX(1), armorRowY, EquipmentSlot.CHEST, owner, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE));
        this.addSlot(armorSlot(corpse, 37, colX(2), armorRowY, EquipmentSlot.LEGS, owner, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS));
        this.addSlot(armorSlot(corpse, 36, colX(3), armorRowY, EquipmentSlot.FEET, owner, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS));
        this.addSlot(new Slot(corpse, 40, colX(5), armorRowY).setBackground(InventoryMenu.BLOCK_ATLAS, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD));

        for (int k = 0; k < n; k++) {
            this.addSlot(curioSlot(corpse, 41 + k, colX(k % 9), curiosStartY + k / 9 * 18, curioIds.get(k), owner));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(corpse, 9 + row * 9 + col, colX(col), lootGridY + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(corpse, col, colX(col), lootGridY + 54));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInv, col + row * 9 + 9, colX(col), playerInvY + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, colX(col), playerInvY + 54 + 4));
        }
    }

    private static int colX(int col) {
        return 8 + col * 18;
    }

    public int getImageWidth() {
        return 176;
    }

    public int getImageHeight() {
        return this.imageHeight;
    }

    public int getEquipDividerY() {
        return this.equipDividerY;
    }

    public int getCurioDividerY() {
        return this.curioDividerY;
    }

    public int getPlayerDividerY() {
        return this.playerDividerY;
    }

    public int getCorpseInventoryLabelY() {
        return this.inventoryLabelY;
    }

    public int getButtonRowY() {
        return 17;
    }

    public int getCorpseSlotCount() {
        return this.corpseSlots;
    }

    public int getButtonHeight() {
        return 12;
    }

    private static Slot armorSlot(Container c, int idx, int x, int y, final EquipmentSlot eq, final Player owner, ResourceLocation icon) {
        Slot slot = new Slot(c, idx, x, y) {
            public boolean mayPlace(ItemStack stack) {
                return !stack.isEmpty() && stack.canEquip(eq, owner);
            }

            public int getMaxStackSize() {
                return 1;
            }
        };
        slot.setBackground(InventoryMenu.BLOCK_ATLAS, icon);
        return slot;
    }

    private static Slot curioSlot(Container c, int idx, int x, int y, final String id, final Player owner) {
        Slot slot = new Slot(c, idx, x, y) {
            public boolean mayPlace(ItemStack stack) {
                return CuriosCompat.isValid(id, owner, stack);
            }
        };
        if (CuriosCompat.isLoaded()) {
            ResourceLocation icon = CuriosCompat.getSlotIcon(id);
            if (icon != null) {
                slot.setBackground(InventoryMenu.BLOCK_ATLAS, icon);
            }
        }

        return slot;
    }

    public boolean stillValid(Player player) {
        return this.corpse.stillValid(player);
    }

    public boolean clickMenuButton(Player player, int id) {
        if (!RummageCompat.canBulkLoot(player, this.corpse)) {
            return false;
        } else {
            switch (id) {
                case 0:
                    this.takeAll(player);
                    break;
                case 1:
                    this.swap(player);
                    break;
                default:
                    return false;
            }

            this.corpse.setChanged();
            if (player instanceof ServerPlayer sp) {
                syncEquipmentSlots(sp);
            }

            return true;
        }
    }

    private static void syncEquipmentSlots(ServerPlayer sp) {
        for (int i = 36; i <= 40; i++) {
            sp.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, i, sp.getInventory().getItem(i)));
        }
    }

    private void takeAll(Player player) {
        int[] armorIdx = new int[]{39, 38, 37, 36};
        EquipmentSlot[] eqs = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

        for (int j = 0; j < armorIdx.length; j++) {
            ItemStack a = this.corpse.getItem(armorIdx[j]);
            if (!a.isEmpty() && player.getItemBySlot(eqs[j]).isEmpty() && a.canEquip(eqs[j], player)) {
                player.setItemSlot(eqs[j], a);
                this.corpse.setItem(armorIdx[j], ItemStack.EMPTY);
            }
        }

        ItemStack off = this.corpse.getItem(40);
        if (!off.isEmpty() && player.getItemBySlot(EquipmentSlot.OFFHAND).isEmpty()) {
            player.setItemSlot(EquipmentSlot.OFFHAND, off);
            this.corpse.setItem(40, ItemStack.EMPTY);
        }

        if (CuriosCompat.isLoaded()) {
            for (int k = 0; k < this.curioIds.size(); k++) {
                int slot = 41 + k;
                ItemStack s = this.corpse.getItem(slot);
                if (!s.isEmpty() && CuriosCompat.equipInEmpty(player, this.curioIds.get(k), s)) {
                    this.corpse.setItem(slot, ItemStack.EMPTY);
                }
            }
        }

        for (int i = 0; i < this.corpseSlots; i++) {
            ItemStack s = this.corpse.getItem(i);
            if (!s.isEmpty()) {
                player.getInventory().add(s);
                this.corpse.setItem(i, s.isEmpty() ? ItemStack.EMPTY : s);
            }
        }
    }

    private void swap(Player player) {
        Inventory inv = player.getInventory();

        for (int i = 0; i < 41; i++) {
            ItemStack pStack = inv.getItem(i);
            ItemStack cStack = this.corpse.getItem(i);
            inv.setItem(i, cStack);
            this.corpse.setItem(i, pStack);
        }

        if (CuriosCompat.isLoaded()) {
            CuriosCompat.swapWorn(player, this.corpse, 41, this.curioIds);
        }
    }

    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = (Slot)this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < this.corpseSlots) {
                if (!this.moveItemStackTo(stack, this.corpseSlots, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, this.corpseSlots, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return result;
    }

    public void removed(Player player) {
        super.removed(player);
        this.corpse.stopOpen(player);
    }
}
