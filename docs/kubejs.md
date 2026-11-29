# Optional KubeJS support

Use Step Forward 0.4.4-dev with KubeJS and Rhino on NeoForge for Minecraft 1.21.1. The examples were tested with KubeJS `2101.7.2-build.381` and Rhino `2101.2.7-build.81`. [KubeJS releases](https://www.curseforge.com/minecraft/mc-mods/kubejs/files/all?page=1&version=1.21.1)

Copy the examples into the game or server's `kubejs` folder, keeping the `startup_scripts` and `server_scripts` subfolders. The scripts use the [public Developer API](developer-api.md).

## Custom traction

The startup example gives smooth stone a traction multiplier of `0.1`. Change the block ID and value to suit your pack, then restart the game or dedicated server. Step Forward captures the registrations when the world starts. [Startup script](../examples/kubejs/startup_scripts/stepforward_surfaces.js)

Set `momentum.enabled=true` in the world's `serverconfig/stepforward-momentum.properties` and run `/stepforward reload` as an operator to use the registered traction. The server controls whether Momentum applies and sends the traction settings to clients. World surface tags take precedence over scripted defaults.

## Read player state

The server example adds `/stepforward_kubejs_status`. Run it in game to read your KE balance, server-resolved movement mode, and effective step height in blocks. It reports when KE is disabled and respects the world's capacity and mode lock. You can reuse the snapshot in your server scripts. [Server script](../examples/kubejs/server_scripts/stepforward_status.js)

## Run the playtests

```sh
./gradlew -PtestKubeJs -I gradle/first-spawn-test.gradle :neoforge:runClient
```

This launches NeoForge with the pinned KubeJS and Rhino versions in an isolated test directory. It runs the example scripts, checks the readings before and after server settings change, and measures traction during ground movement. Use `-PtestDeveloperApi` in place of `-PtestKubeJs` for the same first-spawn and server-settings checks without KubeJS on NeoForge, Forge, or Fabric.
