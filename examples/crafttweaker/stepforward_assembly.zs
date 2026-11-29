import mods.stepforward.StepForwardRecipes;

// One quartz or one raw gold now makes an Ascendant Matrix at the station.
StepForwardRecipes.setAssemblyRecipe("stepforward:ascendant_matrix", {
    "category": "equipment",
    "ingredients": [[{"item": "minecraft:quartz"}, {"item": "minecraft:raw_gold"}]],
    "result": {"id": "stepforward:ascendant_matrix", "count": 1}
});
