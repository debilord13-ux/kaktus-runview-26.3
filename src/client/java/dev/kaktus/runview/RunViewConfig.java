package dev.kaktus.runview;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Persistent user options for Kaktus RunView. */
public final class RunViewConfig {
    private static final String FILE_NAME = "runview.properties";

    private static boolean loaded;
    private static boolean enabled = true;
    private static boolean thirdPersonEnabled = true;
    private static boolean firstPersonRotateWhileWalking = true;
    private static boolean thirdPersonRotateWhileWalking = true;

    private RunViewConfig() {
    }

    public static synchronized void load() {
        if (loaded) {
            return;
        }

        Path file = getConfigPath();
        if (Files.isRegularFile(file)) {
            Properties properties = new Properties();
            try (InputStream input = Files.newInputStream(file)) {
                properties.load(input);
                enabled = properties.getProperty("enabled", "true").equalsIgnoreCase("true");
                thirdPersonEnabled = properties.getProperty("third_person_enabled", "true").equalsIgnoreCase("true");
                firstPersonRotateWhileWalking = properties.getProperty("first_person_rotate_while_walking", "true").equalsIgnoreCase("true");
                thirdPersonRotateWhileWalking = properties.getProperty("third_person_rotate_while_walking", "true").equalsIgnoreCase("true");
            } catch (IOException exception) {
                System.err.println("[Kaktus RunView] Could not load config: " + exception.getMessage());
            }
        }

        loaded = true;
    }

    public static synchronized void save() {
        ensureLoaded();

        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("third_person_enabled", Boolean.toString(thirdPersonEnabled));
        properties.setProperty("first_person_rotate_while_walking", Boolean.toString(firstPersonRotateWhileWalking));
        properties.setProperty("third_person_rotate_while_walking", Boolean.toString(thirdPersonRotateWhileWalking));

        Path file = getConfigPath();
        Path temporaryFile = file.resolveSibling(FILE_NAME + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(temporaryFile)) {
                properties.store(output, "Kaktus RunView settings");
            }
            try {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            System.err.println("[Kaktus RunView] Could not save config: " + exception.getMessage());
            try {
                Files.deleteIfExists(temporaryFile);
            } catch (IOException ignored) {
                // Best-effort cleanup only.
            }
        }
    }

    public static synchronized boolean isEnabled() {
        ensureLoaded();
        return enabled;
    }

    public static synchronized void setEnabled(boolean value) {
        ensureLoaded();
        enabled = value;
    }

    public static synchronized boolean isThirdPersonEnabled() {
        ensureLoaded();
        return thirdPersonEnabled;
    }

    public static synchronized void setThirdPersonEnabled(boolean value) {
        ensureLoaded();
        thirdPersonEnabled = value;
    }

    public static synchronized boolean isFirstPersonRotateWhileWalking() {
        ensureLoaded();
        return firstPersonRotateWhileWalking;
    }

    public static synchronized void setFirstPersonRotateWhileWalking(boolean value) {
        ensureLoaded();
        firstPersonRotateWhileWalking = value;
    }

    public static synchronized boolean isThirdPersonRotateWhileWalking() {
        ensureLoaded();
        return thirdPersonRotateWhileWalking;
    }

    public static synchronized void setThirdPersonRotateWhileWalking(boolean value) {
        ensureLoaded();
        thirdPersonRotateWhileWalking = value;
    }

    private static void ensureLoaded() {
        if (!loaded) {
            load();
        }
    }

    private static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }
}
