import mods.stepforward.StepForwardRecipes;

// Step Height strength is measured in hundredths of a block.
StepForwardRecipes.setWorkbenchUpgrade({
    "upgrade": "step_height",
    "installation_ke": 7,
    "strength": 50
});

// Energy Efficiency and Impact Absorption strength are percentages.
StepForwardRecipes.setWorkbenchUpgrade({
    "upgrade": "energy_efficiency",
    "installation_ke": 3,
    "strength": 40
});

// Existing installations can still be removed.
StepForwardRecipes.setWorkbenchUpgrade({
    "upgrade": "impact_absorption",
    "installation_ke": 2,
    "strength": 35,
    "enabled": false
});
