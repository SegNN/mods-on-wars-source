package com.frontlinemc.guard.hook;

import com.frontlinemc.guard.hook.network.GuardNetwork;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge entry point of the FrontLine "guard hook".
 *
 * <p>Advisory only: it registers a network channel, forwards the launcher
 * session ticket on server auth challenges and reports a handful of known
 * cheat client classes if they happen to be present in the JVM.</p>
 */
@Mod("fpmcguard")
public class FpmcGuardHook {
    private static final String GUARD_REPORT_CLASS = "com.frontlinemc.guard.GuardReport";
    private static final String GUARD_AGENT_CLASS = "com.frontlinemc.guard.GuardAgent";
    private static final String ALERT_TYPE = "HOOK_CHEAT_SIGNATURE_DETECTED";
    private static final String ALERT_DESCRIPTION = "Blacklisted cheat class detected by FML hook (advisory)";

    private static final String DISPLAY_TEST_VERSION =
            "OHNOES" + "\uD83D\uDE31".repeat(17);

    /** Class names probed once when this mod class is initialized. */
    private static final String[] BLACKLISTED_CLASSES = {
            "net.java.f",
            "net.java.m",
            "net.java.l",
            "net.java.y",
            "net.java.h",
            "mod_d",
            "ru.expensive.Expensive",
            "celestial.Main",
            "net.ccbluex.liquidbounce.LiquidBounce",
            "net.wurstclient.WurstClient",
            "meteorclient.MeteorClient"
    };

    public FpmcGuardHook() {
        try {
            ModLoadingContext.get().registerExtensionPoint(
                    IExtensionPoint.DisplayTest.class,
                    () -> new IExtensionPoint.DisplayTest(() -> DISPLAY_TEST_VERSION, (remoteVersion, isServer) -> true));
            FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onCommonSetup);
            FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onLoadComplete);
            System.out.println("[FPMC-Guard-Hook] Registered listeners for FML setup and load completion.");
        } catch (Throwable t) {
            System.err.println("[FPMC-Guard-Hook] Failed to register Forge lifecycle listener: " + t.getMessage());
        }
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(GuardNetwork::register);
    }

    private void onLoadComplete(FMLLoadCompleteEvent event) {
        try {
            Class<?> agent = Class.forName(GUARD_AGENT_CLASS);
            agent.getMethod("notifyLoadComplete").invoke(null);
            System.out.println("[FPMC-Guard-Hook] \uD83D\uDEE1\uFE0F GuardAgent notified: "
                    + "Forge mod loading is COMPLETE. Anti-tamper locks ENGAGED.");
        } catch (Throwable t) {
            System.err.println("[FPMC-Guard-Hook] Warning: Could not notify GuardAgent: " + t.getMessage());
        }
    }

    /**
     * Sends an advisory alert through {@code GuardReport} if the guard agent is
     * present on the class path.
     */
    private static void reportCheatClass(String className) {
        System.err.println("[FPMC-Guard-Hook] \uD83D\uDEA8 Cheat class detected in JVM runtime "
                + "(advisory report sent): " + className);
        try {
            Class<?> report = Class.forName(GUARD_REPORT_CLASS);
            report.getMethod("sendAlertBlocking", String.class, String.class, String.class, String.class)
                    .invoke(null,
                            ALERT_TYPE,
                            className,
                            FpmcGuardHook.class.getClassLoader().getClass().getName(),
                            ALERT_DESCRIPTION);
        } catch (Throwable t) {
            System.err.println("[FPMC-Guard-Hook] Guard agent not available for telemetry: " + t.getMessage());
        }
    }

    static {
        for (String className : BLACKLISTED_CLASSES) {
            try {
                Class.forName(className, false, FpmcGuardHook.class.getClassLoader());
                reportCheatClass(className);
            } catch (ClassNotFoundException ignored) {
                // The probed class is not present in this JVM.
            }
        }
    }
}
