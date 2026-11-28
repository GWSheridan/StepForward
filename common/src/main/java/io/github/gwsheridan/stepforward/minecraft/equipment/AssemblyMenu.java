package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

public final class AssemblyMenu extends AbstractContainerMenu {
    public static final MenuType<AssemblyMenu> TYPE = new MenuType<>(AssemblyMenu::new, FeatureFlags.DEFAULT_FLAGS);
    public static final int ASSEMBLE = 0;
    public static final int INGREDIENTS = 3;
    public static final int PREVIEW = INGREDIENTS;
    public static final int OUTPUT = PREVIEW + 1;
    private static final int PLAYER_START = OUTPUT + 1;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int PLAYER_END = HOTBAR_START + 9;

    private final SimpleContainer ingredients = new SimpleContainer(INGREDIENTS);
    private final SimpleContainer preview = new SimpleContainer(1);
    private final SimpleContainer output = new SimpleContainer(1);
    private final ContainerLevelAccess access;
    private final Player owner;

    private AssemblyMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    AssemblyMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(TYPE, id);
        this.access = access;
        owner = inventory.player;
        for (int index = 0; index < INGREDIENTS; index++) {
            addSlot(new Slot(ingredients, index, 27 + index * 24, 44));
        }
        addSlot(new Slot(preview, 0, 145, 44) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        });
        addSlot(new Slot(output, 0, 193, 44) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 38 + col * 18, 119 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 38 + col * 18, 177));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return StepServer.technologyEnabled(player, Feature.ASSEMBLY)
            && stillValid(access, player, BuiltInRegistries.BLOCK.get(StepEquipment.ASSEMBLY));
    }

    @Override
    public void broadcastChanges() {
        if (owner instanceof ServerPlayer player) {
            CraftingInput input = input().input();
            ItemStack expected = player.server.getRecipeManager().getRecipeFor(AssemblyRecipe.TYPE, input, player.level())
                .map(match -> match.value().assemble(input, player.registryAccess())).orElse(ItemStack.EMPTY);
            preview.setItem(0, expected.isItemEnabled(player.level().enabledFeatures()) ? expected : ItemStack.EMPTY);
        }
        super.broadcastChanges();
    }

    private CraftingInput.Positioned input() {
        return CraftingInput.ofPositioned(INGREDIENTS, 1,
            List.of(ingredients.getItem(0), ingredients.getItem(1), ingredients.getItem(2)));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != ASSEMBLE || player != owner || !(player instanceof ServerPlayer serverPlayer)
            || player.containerMenu != this || !player.isAlive() || player.isSpectator() || !stillValid(player)
            || !output.isEmpty()) {
            return false;
        }
        CraftingInput.Positioned positioned = input();
        CraftingInput materials = positioned.input();
        var match = serverPlayer.server.getRecipeManager().getRecipeFor(AssemblyRecipe.TYPE, materials, player.level());
        if (match.isEmpty()) {
            return false;
        }
        AssemblyRecipe recipe = match.get().value();
        ItemStack crafted = recipe.assemble(materials, player.registryAccess());
        if (crafted.isEmpty() || !crafted.isItemEnabled(player.level().enabledFeatures())) {
            return false;
        }
        var remainder = recipe.getRemainingItems(materials);
        for (int index = 0; index < materials.size(); index++) {
            int slot = positioned.left() + index;
            if (!ingredients.getItem(slot).isEmpty()) {
                ingredients.removeItem(slot, 1);
            }
            ItemStack returned = remainder.get(index);
            if (!returned.isEmpty()) {
                if (ingredients.getItem(slot).isEmpty()) {
                    ingredients.setItem(slot, returned);
                } else {
                    player.getInventory().placeItemBackInInventory(returned);
                }
            }
        }
        output.setItem(0, crafted);
        crafted.onCraftedBy(player.level(), player, crafted.getCount());
        access.execute((level, position) -> {
            var state = level.getBlockState(position);
            if (state.getBlock() instanceof AssemblyStationBlock assembly) {
                assembly.pulse(level, position, state);
            }
        });
        return true;
    }

    @Override
    public void clicked(int slot, int button, ClickType click, Player player) {
        if (slot != PREVIEW) {
            super.clicked(slot, button, click, player);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (index == PREVIEW || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < PLAYER_START
            ? moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)
            : moveItemStackTo(stack, 0, INGREDIENTS, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, position) -> {
            clearContainer(player, ingredients);
            clearContainer(player, output);
        });
    }
}
