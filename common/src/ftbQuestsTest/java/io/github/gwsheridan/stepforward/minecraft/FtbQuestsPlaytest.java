package io.github.gwsheridan.stepforward.minecraft;

import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class FtbQuestsPlaytest {
    private static final long CHAPTER_ID = 0x53E1ADA092934B6BL;
    private static final List<Milestone> MILESTONES = List.of(
        new Milestone(0x6946DAF262954530L, StepEquipment.CORE, "Kinetic Core"),
        new Milestone(0x30E2B13634674245L, StepEquipment.BOOTS, "Kinetic Boots"),
        new Milestone(0x063D17EB65FE4710L, StepEquipment.MATRIX, "Ascendant Matrix"),
        new Milestone(0x4A2DC89B29A74FB4L, StepEquipment.CHESTPLATE, "Ascendant Chestplate")
    );

    private final boolean reopen = Boolean.getBoolean("stepforward.ftbQuestReopen");
    private int ticks;
    private int active = -1;
    private int verifyLockAfter;
    private boolean serverComplete;
    private boolean finished;
    private long captureAt;

    public FtbQuestsPlaytest(Minecraft game) {
        game.options.pauseOnLostFocus = false;
        game.options.renderDistance().set(4);
        game.options.simulationDistance().set(5);
        var marker = game.gameDirectory.toPath().resolve("ftb-quests-test-world.txt");
        try {
            if (reopen) {
                String world = Files.readString(marker).strip();
                require(world.matches("stepforward-ftb-quests-[0-9]+"), "saved test world name");
                game.createWorldOpenFlows().openWorld(world, () -> {
                    throw new IllegalStateException("Could not reopen FTB Quests test world " + world);
                });
            } else {
                String world = "stepforward-ftb-quests-" + System.currentTimeMillis();
                Files.writeString(marker, world);
                game.createWorldOpenFlows().createFreshLevel(world,
                    new LevelSettings("Step Forward quest test", GameType.SURVIVAL, false, Difficulty.PEACEFUL,
                        false, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(44086L, false, false),
                    registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                    game.screen);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not prepare the FTB Quests test world", exception);
        }
    }

    public void tick(Minecraft game) {
        if (finished) {
            return;
        }
        require(++ticks < 1200, "timed out at quest stage " + active);
        var server = game.getSingleplayerServer();
        if (server == null || game.player == null) {
            return;
        }
        if (!serverComplete && ticks % 4 == 0) {
            var playerId = game.player.getUUID();
            serverComplete = server.submit(() -> advance(server.getPlayerList().getPlayer(playerId))).join();
        }
        if (!serverComplete || !ClientQuestFile.exists()) {
            return;
        }
        var client = ClientQuestFile.getInstance();
        var chapter = client.getChapter(CHAPTER_ID);
        if (chapter == null || !client.selfTeamData.isCompleted(chapter)) {
            return;
        }
        require(client.getAllChapters().size() == 1, "one chapter in the quest book");
        if (Boolean.getBoolean("stepforward.captureProof")) {
            if (captureAt == 0) {
                ClientQuestFile.openGui().selectChapter(chapter);
                captureAt = System.nanoTime();
                return;
            }
            if (System.nanoTime() - captureAt < 1_000_000_000L) {
                return;
            }
            Screenshot.grab(game.gameDirectory, "step-forward-quests.png", game.getMainRenderTarget(),
                message -> System.out.println(message.getString()));
        }
        System.out.println("STEP_FORWARD_TEST PASS ftb_quests_" + (reopen ? "saved_progress" : "chapter_completed")
            + " milestones=4 client_sync=true");
        finished = true;
        game.stop();
    }

    private boolean advance(ServerPlayer player) {
        var file = ServerQuestFile.getInstance().orElse(null);
        if (player == null || file == null) {
            return false;
        }
        var data = file.getTeamData(player).orElse(null);
        if (data == null) {
            return false;
        }
        var chapter = file.getChapterOrThrow(CHAPTER_ID);
        if (verifyLockAfter == 0) {
            require(file.getAllChapters().size() == 1, "one chapter loaded from the test config");
            require(chapter.getRawTitle().equals("Step Forward") && chapter.getQuests().size() == MILESTONES.size()
                && !chapter.consumeItems(), "chapter title, four quests, and item retention");
            for (int index = 0; index < MILESTONES.size(); index++) {
                var milestone = MILESTONES.get(index);
                var quest = file.getQuest(milestone.id());
                require(quest != null && quest.getChapter() == chapter, "loaded " + milestone.title());
                require(quest.getRawTitle().equals(milestone.title()) && !quest.getRawDescription().isEmpty(), "quest text loaded");
                require(quest.getTasksAsList().size() == 1 && quest.getTasksAsList().getFirst() instanceof ItemTask task
                    && task.getItemStack().is(BuiltInRegistries.ITEM.get(milestone.item())), "correct item task for " + milestone.title());
                require(index == 0 || quest.hasDependency(file.getQuest(MILESTONES.get(index - 1).id())), "ordered dependencies");
                require(data.isCompleted(quest) == reopen && data.getProgress(quest.getTasksAsList().getFirst()) == (reopen ? 1 : 0),
                    (reopen ? "loaded saved completion for " : "initially incomplete ") + milestone.title());
                require(!hasItem(player, milestone.item()), "no quest items available to retrigger detection");
            }
            if (reopen) {
                require(data.isCompleted(chapter), "chapter completion survived restart");
                return true;
            }
            require(!data.canStartTasks(file.getQuest(MILESTONES.get(1).id())), "Boots locked before Core");
            give(player, MILESTONES.get(1));
            verifyLockAfter = player.tickCount + Math.max(20, file.getDetectionDelay() + 8);
            return false;
        }
        if (active == -1) {
            if (player.tickCount < verifyLockAfter) {
                return false;
            }
            require(!data.isCompleted(file.getQuest(MILESTONES.get(1).id())), "acquiring Boots early did not bypass Core");
            player.getInventory().clearContent();
            give(player, MILESTONES.getFirst());
            active = 0;
            return false;
        }
        var current = MILESTONES.get(active);
        if (!data.isCompleted(file.getQuest(current.id()))) {
            return false;
        }
        require(hasItem(player, current.item()), current.title() + " stayed in the inventory");
        System.out.println("STEP_FORWARD_TEST PASS ftb_quest_item " + current.title());
        if (++active < MILESTONES.size()) {
            var next = MILESTONES.get(active);
            require(data.canStartTasks(file.getQuest(next.id())), "unlocked " + next.title());
            give(player, next);
            return false;
        }
        require(data.isCompleted(chapter), "chapter completed");
        player.getInventory().clearContent();
        return true;
    }

    private static boolean hasItem(ServerPlayer player, ResourceLocation item) {
        var registered = BuiltInRegistries.ITEM.get(item);
        return player.getInventory().contains(new ItemStack(registered));
    }

    private static void give(ServerPlayer player, Milestone milestone) {
        require(player.addItem(new ItemStack(BuiltInRegistries.ITEM.get(milestone.item()))), "received " + milestone.title());
    }

    private static void require(boolean condition, String label) {
        if (!condition) {
            throw new IllegalStateException("FTB Quests test: " + label);
        }
    }

    private record Milestone(long id, ResourceLocation item, String title) {}
}
