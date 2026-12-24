package dev.kaktus.runview;

import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Adds RunView's three toggles to Sodium's own options screen when Sodium is installed. */
public final class RunViewSodiumOptions implements ConfigEntryPoint {
    @Override
    public void registerConfigLate(ConfigBuilder builder) {
        RunViewConfig.load();

        builder.registerOwnModOptions()
                .addPage(builder.createOptionPage()
                        .setName(Component.translatable("runview.options.page"))
                        .addOptionGroup(builder.createOptionGroup()
                                .setName(Component.translatable("runview.options.group.general"))
                                .addOption(builder.createBooleanOption(Identifier.parse("runview:third_person_enabled"))
                                        .setName(Component.translatable("runview.options.third_person_enabled"))
                                        .setTooltip(Component.translatable("runview.options.third_person_enabled.tooltip"))
                                        .setBinding(RunViewConfig::setThirdPersonEnabled, RunViewConfig::isThirdPersonEnabled)
                                        .setDefaultValue(true)
                                        .setStorageHandler(RunViewConfig::save)))
                        .addOptionGroup(builder.createOptionGroup()
                                .setName(Component.translatable("runview.options.group.first_person"))
                                .addOption(builder.createBooleanOption(Identifier.parse("runview:first_person_rotate_while_walking"))
                                        .setName(Component.translatable("runview.options.first_person_rotate_while_walking"))
                                        .setTooltip(Component.translatable("runview.options.first_person_rotate_while_walking.tooltip"))
                                        .setBinding(RunViewConfig::setFirstPersonRotateWhileWalking, RunViewConfig::isFirstPersonRotateWhileWalking)
                                        .setDefaultValue(true)
                                        .setStorageHandler(RunViewConfig::save)))
                        .addOptionGroup(builder.createOptionGroup()
                                .setName(Component.translatable("runview.options.group.third_person"))
                                .addOption(builder.createBooleanOption(Identifier.parse("runview:third_person_rotate_while_walking"))
                                        .setName(Component.translatable("runview.options.third_person_rotate_while_walking"))
                                        .setTooltip(Component.translatable("runview.options.third_person_rotate_while_walking.tooltip"))
                                        .setBinding(RunViewConfig::setThirdPersonRotateWhileWalking, RunViewConfig::isThirdPersonRotateWhileWalking)
                                        .setDefaultValue(true)
                                        .setStorageHandler(RunViewConfig::save))));
    }
}
