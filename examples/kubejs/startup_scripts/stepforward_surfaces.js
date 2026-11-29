StartupEvents.postInit(() => {
  const StepForward = Java.loadClass('io.github.gwsheridan.stepforward.minecraft.api.StepForwardApi')
  const ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')

  // Smooth stone gives less grip when the world's Momentum setting is enabled.
  StepForward.registerSurface(ResourceLocation.parse('minecraft:smooth_stone'), 0.1)
})
