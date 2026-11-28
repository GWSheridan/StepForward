package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.minecraft.client.AnalyserScreen;
import io.github.gwsheridan.stepforward.minecraft.equipment.AnalyserMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class AnalyserPlaytest {
    private static final BlockPos INTEGRATED = new BlockPos(2, -60, -13);
    private static final BlockPos DEDICATED = new BlockPos(2, -59, 4);
    private static final int CORE_TRANSFER = 7000;

    private final boolean integrated;
    private final BlockPos position;
    private Stage stage = Stage.OPEN_INITIAL;
    private int ticks;
    private int elapsed;

    public AnalyserPlaytest(Minecraft game, LocalPlayer player) {
        integrated = game.getSingleplayerServer() != null;
        position = integrated ? INTEGRATED : DEDICATED;
        if (integrated) {
            server(game, player, p -> {
                verifyRecipe(p);
                p.connection.teleport(0.5, -60.0, -12.5, 0.0F, 0.0F);
                p.serverLevel().setBlockAndUpdate(position, BuiltInRegistries.BLOCK.get(StepEquipment.ANALYSER).defaultBlockState());
                energy(p).restore(0);
            });
        }
    }

    public void tick(Minecraft game, LocalPlayer player) {
        require(++ticks < 680, "Analyser test timed out in " + stage + " at " + player.position());
        switch (stage) {
            case OPEN_INITIAL -> {
                if (ready(player) && open(game, player)) {
                    stage = Stage.INITIAL;
                }
            }
            case INITIAL -> {
                if (game.screen instanceof AnalyserScreen screen && screen.getMenu().reading().stepHeight() > 0.0) {
                    var menu = screen.getMenu();
                    require(menu.status() == AnalyserMenu.Status.IDLE && menu.reading().stepHeight() == 1.25,
                        "The blank report did not show the default 1.25-block step height");
                    click(game, menu);
                    stage = Stage.IDLE_RUN;
                    elapsed = 0;
                }
            }
            case IDLE_RUN -> {
                if (game.screen == null && ++elapsed >= 70 && open(game, player)) {
                    stage = Stage.IDLE_REPORT;
                }
            }
            case IDLE_REPORT -> {
                if (game.screen instanceof AnalyserScreen screen && screen.getMenu().status() == AnalyserMenu.Status.COMPLETE) {
                    var menu = screen.getMenu();
                    var report = menu.reading();
                    require(report.speed() == 0.0 && report.momentumX() == 0.0 && report.momentumZ() == 0.0
                        && report.generatedKe() == 0.0 && report.energyEnabled() == integrated,
                        "The stationary sample had movement or generated KE: " + report);
                    click(game, menu);
                    stage = integrated ? Stage.CANCEL : Stage.RUN;
                    elapsed = 0;
                }
            }
            case CANCEL -> {
                if (game.screen == null) {
                    server(game, player, p -> {
                        var analysis = ((StepPlayer) p).stepforward$analysis();
                        require(analysis.recording() && p.level().getBlockState(position).getValue(BlockStateProperties.LIT),
                            "The second sample did not start or pulse the analyser face");
                        p.connection.teleport(0.5, -60.0, -12.5, 0.0F, 0.0F);
                        require(!analysis.recording() && analysis.readingAt(GlobalPos.of(p.level().dimension(), position)) == null,
                            "A teleport contaminated an active report");
                        energy(p).restore(0);
                        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.BOOTS)));
                    });
                    stage = Stage.OPEN_MOVING;
                }
            }
            case OPEN_MOVING -> {
                if (ready(player) && open(game, player)) {
                    stage = Stage.MOVING_READY;
                }
            }
            case MOVING_READY -> {
                if (game.screen instanceof AnalyserScreen screen && screen.getMenu().reading().stepHeight() == 1.5) {
                    var menu = screen.getMenu();
                    require(menu.status() == AnalyserMenu.Status.IDLE, "An interrupted report was displayed");
                    click(game, menu);
                    stage = Stage.RUN;
                    elapsed = 0;
                }
            }
            case RUN -> {
                if (game.screen != null) {
                    return;
                }
                ++elapsed;
                player.setYRot(0.0F);
                player.setXRot(0.0F);
                game.options.keyUp.setDown(elapsed <= 40);
                if (elapsed == 18 && integrated) {
                    server(game, player, p -> require(
                        energy(p).transferIn(CORE_TRANSFER, KineticEnergy.policy(p)) == CORE_TRANSFER,
                        "Failed to seed the balance with a separate transfer"));
                }
                if (elapsed >= 78) {
                    if (integrated) {
                        server(game, player, p -> {
                            var report = ((StepPlayer) p).stepforward$analysis()
                                .readingAt(GlobalPos.of(p.level().dimension(), position));
                            require(report != null && report.generatedUnits() > 0
                                && Math.abs(report.generatedUnits() + CORE_TRANSFER - energy(p).units()) < 350,
                                "Movement KE incorrectly included a separate energy transfer: " + report + " balance " + energy(p).units());
                            p.connection.teleport(0.5, -60.0, -12.5, 0.0F, 0.0F);
                        });
                    }
                    stage = Stage.RETURN;
                }
            }
            case RETURN -> {
                if (!integrated && !ready(player)) {
                    double dx = 0.5 - player.getX();
                    double dz = position.getZ() + 0.5 - player.getZ();
                    player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
                    player.setXRot(0.0F);
                    game.options.keyUp.setDown(true);
                    return;
                }
                game.options.keyUp.setDown(false);
                if (ready(player) && open(game, player)) {
                    stage = Stage.REPORT;
                    elapsed = 0;
                }
            }
            case REPORT -> {
                if (game.screen instanceof AnalyserScreen screen && screen.getMenu().status() == AnalyserMenu.Status.COMPLETE) {
                    var report = screen.getMenu().reading();
                    require(report.speed() > 1.0 && Math.abs(report.speed() - report.momentumZ()) < 0.07
                        && Math.abs(report.momentumX()) < 0.04, "Directional movement reading was incorrect: " + report);
                    require(report.stepHeight() == (integrated ? 1.5 : 1.25)
                        && report.energyEnabled() == integrated && report.momentumEnabled() == integrated
                        && (integrated ? report.generatedKe() > 0.0 : report.generatedKe() == 0.0),
                        "Incorrect KE, engine or effective step height reading: " + report);
                    if (Boolean.getBoolean("stepforward.captureProof")) {
                        if (elapsed == 0) {
                            game.getToasts().clear();
                            GLFW.glfwSetCursorPos(game.getWindow().getWindow(), 4, 4);
                        }
                        if (++elapsed <= 6) {
                            return;
                        }
                        Screenshot.grab(game.gameDirectory, "06-momentum-analyser.png", game.getMainRenderTarget(),
                            message -> System.out.println("STEP_FORWARD_TEST screenshot " + message.getString()));
                    }
                    System.out.println("STEP_FORWARD_TEST PASS " + (integrated ? "analyser_integrated" : "analyser_dedicated") + " " + report);
                    game.stop();
                }
            }
        }
    }

    private boolean ready(LocalPlayer player) {
        return player.distanceToSqr(Vec3.atCenterOf(position)) < 12;
    }

    private boolean open(Minecraft game, LocalPlayer player) {
        if (!player.level().getBlockState(position).is(BuiltInRegistries.BLOCK.get(StepEquipment.ANALYSER))) {
            return false;
        }
        game.gameMode.useItemOn(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(position), Direction.WEST, position, false));
        return true;
    }

    private static void click(Minecraft game, AnalyserMenu menu) {
        game.gameMode.handleInventoryButtonClick(menu.containerId, AnalyserMenu.START);
    }

    private static KineticEnergy energy(ServerPlayer player) {
        return ((StepPlayer) player).stepforward$energy();
    }

    private static void verifyRecipe(ServerPlayer player) {
        var recipe = (CraftingRecipe) player.server.getRecipeManager().byKey(StepEquipment.ANALYSER).orElseThrow().value();
        var copper = new ItemStack(Items.COPPER_INGOT);
        var stone = new ItemStack(Items.POLISHED_DEEPSLATE);
        var input = CraftingInput.of(3, 3, List.of(copper, new ItemStack(Items.GLASS_PANE), copper,
            stone, new ItemStack(Items.REDSTONE), stone, stone, new ItemStack(Items.COMPASS), stone));
        require(recipe.matches(input, player.level())
            && recipe.assemble(input, player.registryAccess()).is(BuiltInRegistries.ITEM.get(StepEquipment.ANALYSER)),
            "The Analyser recipe did not match its ingredients");
    }

    private static void server(Minecraft game, LocalPlayer player, Consumer<ServerPlayer> check) {
        var server = game.getSingleplayerServer();
        var id = player.getUUID();
        server.submit(() -> check.accept(server.getPlayerList().getPlayer(id))).join();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private enum Stage {
        OPEN_INITIAL, INITIAL, IDLE_RUN, IDLE_REPORT, CANCEL, OPEN_MOVING, MOVING_READY, RUN, RETURN, REPORT
    }
}
