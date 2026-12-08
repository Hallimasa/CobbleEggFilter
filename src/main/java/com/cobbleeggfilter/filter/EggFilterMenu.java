package com.cobbleeggfilter.filter;

import com.cobbleeggfilter.ModRegistry;
import com.simibubi.create.content.logistics.filter.AbstractFilterMenu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Menu do Filtro de Ovos. Não tem slots fantasma: toda a configuração é feita pelos controles da tela, que mandam
 * a config para o servidor via {@link com.cobbleeggfilter.network.EggFilterConfigPayload}. Ao fechar, a config é
 * gravada no item (lado do servidor).
 */
public class EggFilterMenu extends AbstractFilterMenu {

	// Sem inicializador de propósito: o construtor do Create chama initAndReadInventory() antes dos
	// inicializadores de campo desta classe rodarem, e um "= DEFAULT" aqui apagaria a config lida do item.
	public EggFilterConfig config;

	public EggFilterMenu(MenuType<?> type, int id, Inventory inv, RegistryFriendlyByteBuf extraData) {
		super(type, id, inv, extraData);
	}

	public EggFilterMenu(MenuType<?> type, int id, Inventory inv, ItemStack stack) {
		super(type, id, inv, stack);
	}

	public static EggFilterMenu create(int id, Inventory inv, ItemStack stack) {
		return new EggFilterMenu(ModRegistry.EGG_FILTER_MENU.get(), id, inv, stack);
	}

	@Override
	protected int getPlayerInventoryXOffset() {
		return EggFilterLayout.PLAYER_SLOTS_X;
	}

	@Override
	protected int getPlayerInventoryYOffset() {
		return EggFilterLayout.PLAYER_SLOTS_Y;
	}

	@Override
	protected void addFilterSlots() {
	}

	@Override
	protected ItemStackHandler createGhostInventory() {
		return new ItemStackHandler();
	}

	@Override
	public void clearContents() {
		config = EggFilterConfig.DEFAULT;
	}

	@Override
	protected void initAndReadInventory(ItemStack filterItem) {
		super.initAndReadInventory(filterItem);
		config = EggFilterItem.getConfig(filterItem).sanitized();
	}

	@Override
	protected void saveData(ItemStack filterItem) {
		super.saveData(filterItem);
		filterItem.set(ModRegistry.EGG_FILTER_CONFIG.get(), config.sanitized());
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}
}
