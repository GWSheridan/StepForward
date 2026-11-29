ServerEvents.commandRegistry(event => {
  const StepForward = Java.loadClass('io.github.gwsheridan.stepforward.minecraft.api.StepForwardApi')

  // Run /stepforward_kubejs_status as a player to read your own current state.
  event.register(event.commands.literal('stepforward_kubejs_status').executes(context => {
    const source = context.source
    const state = StepForward.playerState(source.getPlayerOrException())
    const energy = state.kineticEnergyEnabled()
      ? `${(state.kineticEnergyMilliKe() / 1000).toFixed(3)} KE`
      : 'KE disabled'
    const height = Number(state.effectiveStepHeight()).toFixed(2)
    const report = Text.of(`${energy} | Mode ${state.movementMode()} | Step height ${height} blocks`)
    source.sendSuccess(report, false)
    return 1
  }))
})
