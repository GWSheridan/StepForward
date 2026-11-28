# Step Forward Developer API

The API is available in Step Forward 0.4.3-dev for Minecraft 1.21.1 on NeoForge, Forge, and Fabric. Compile your add-on against the Step Forward artifact for its loader and declare Step Forward as a mod dependency. Use the same Step Forward version on the client and server to synchronize surface settings.

## Read the player's movement and energy

Call `StepForwardApi.playerState(ServerPlayer)` on the logical server thread for a live player. The returned record is an immutable snapshot.

```java
import io.github.gwsheridan.stepforward.minecraft.api.StepForwardApi;

var state = StepForwardApi.playerState(player);
double kineticEnergy = state.kineticEnergyMilliKe() / 1_000.0;
boolean energyEnabled = state.kineticEnergyEnabled();
String movementMode = state.movementMode();
float stepHeightInBlocks = state.effectiveStepHeight();
```

The balance is limited to the world's active capacity and reads as zero when KE is disabled. A read leaves the stored balance intact. The mode is the server-resolved preference or the world's configured mode if the server locks selection. It uses the IDs returned by `/stepforward status`, such as `adaptive` or `classic`. Step height matches the Analyser's effective height and reflects equipment, other attribute modifiers, and temporary movement restrictions.

## Register a surface

Register the default traction for a block ID during your mod's initialization. Step Forward captures the registrations when a server world starts. Matching Step Forward clients receive the values from the server.

```java
import io.github.gwsheridan.stepforward.minecraft.api.StepForwardApi;
import net.minecraft.resources.ResourceLocation;

StepForwardApi.registerSurface(ResourceLocation.fromNamespaceAndPath("examplemod", "slick_tile"), 0.45F);
```

Values from `0.1` to `2.0` scale Momentum's grounded acceleration, braking, and turning. `1.0` gives ordinary traction. A block may have one registration, and up to 1,024 blocks can be registered. Duplicate block IDs, non-finite values, and values outside the range raise `IllegalArgumentException`.

The server's `momentum.enabled` setting controls whether registered traction is active. World datapacks can override a registration using `stepforward:low_traction`, `stepforward:soft_surfaces`, or `stepforward:high_traction`, evaluated in that order. The hook applies to grounded travel, while swimming, climbing, and airborne movement follow their existing settings.

## Run the test add-on

```sh
./gradlew -PtestDeveloperApi -I gradle/first-spawn-test.gradle :neoforge:runClient
```

Use `:forge:runClient` or `:fabric:runClient` to test the other loaders. The fixture builds a separate add-on with its own mod metadata, checks player readings before and after server settings change, and measures movement over registered and ordinary blocks. It also runs the empty-inventory Survival stepping route. The add-on is kept out of the production JAR.
