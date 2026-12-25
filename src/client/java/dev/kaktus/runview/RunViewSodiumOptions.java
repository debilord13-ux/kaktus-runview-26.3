package dev.kaktus.runview;

import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Adds RunView settings to Sodium's Video Settings screen. */
public final class RunViewSodiumOptions implements ConfigEntryPoint {
    private static final Identifier ENABLED_OPTION_ID = Identifier.parse("runview:enabled");

    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        RunViewConfig.load();

        builder.registerOwnModOptions()
                .addPage(builder.createOptionPage()
                        .setName(Component.translatable("runview.options.page"))
                        .addOptionGroup(builder.createOptionGroup()
                                .setName(Component.translatable("runview.options.group.general"))
                                // This is deliberately the first option on the page.
                                .addOption(builder.createBooleanOption(ENABLED_OPTION_ID)
                                        .setName(Component.translatable("runview.options.enabled"))
                                        .setTooltip(Component.translatable("runview.options.enabled.tooltip"))
                                        .setBinding(RunViewConfig::setEnabled, RunViewConfig::isEnabled)
                                        .setDefaultValue(true)
                                        .setStorageHandler(RunViewConfig::save)
                                        .setApplyHook(state -> RunViewState.onOptionsChanged()))
                                .addOption(builder.createBooleanOption(Identifier.parse("runview:third_person_enabled"))
                                        .setName(Component.translatable("runview.options.third_person_enabled"))
                                        .setTooltip(Component.translatable("runview.options.third_person_enabled.tooltip"))
                                        .setBinding(RunViewConfig::setThirdPersonEnabled, RunViewConfig::isThirdPersonEnabled)
                                        .setDefaultValue(true)
                                        .setEnabledProvider(state -> state.readBooleanOption(ENABLED_OPTION_ID), ENABLED_OPTION_ID)
                                        .setControlHiddenWhenDisabled(false)
                                        .setStorageHandler(RunViewConfig::save)
                                        .setApplyHook(state -> RunViewState.onOptionsChanged())))
                        .addOptionGroup(builder.createOptionGroup()
                                .setName(Component.translatable("runview.options.group.first_person"))
                                .addOption(builder.createBooleanOption(Identifier.parse("runview:first_person_rotate_while_walking"))
                                        .setName(Component.translatable("runview.options.first_person_rotate_while_walking"))
                                        .setTooltip(Component.translatable("runview.options.first_person_rotate_while_walking.tooltip"))
                                        .setBinding(RunViewConfig::setFirstPersonRotateWhileWalking, RunViewConfig::isFirstPersonRotateWhileWalking)
                                        .setDefaultValue(true)
                                        .setEnabledProvider(state -> state.readBooleanOption(ENABLED_OPTION_ID), ENABLED_OPTION_ID)
                                        .setControlHiddenWhenDisabled(false)
                                        .setStorageHandler(RunViewConfig::save)))
                        .addOptionGroup(builder.createOptionGroup()
                                .setName(Component.translatable("runview.options.group.third_person"))
                                .addOption(builder.createBooleanOption(Identifier.parse("runview:third_person_rotate_while_walking"))
                                        .setName(Component.translatable("runview.options.third_person_rotate_while_walking"))
                                        .setTooltip(Component.translatable("runview.options.third_person_rotate_while_walking.tooltip"))
                                        .setBinding(RunViewConfig::setThirdPersonRotateWhileWalking, RunViewConfig::isThirdPersonRotateWhileWalking)
                                        .setDefaultValue(true)
                                        .setEnabledProvider(state -> state.readBooleanOption(ENABLED_OPTION_ID), ENABLED_OPTION_ID)
                                        .setControlHiddenWhenDisabled(false)
                                        .setStorageHandler(RunViewConfig::save))));
    }
}
