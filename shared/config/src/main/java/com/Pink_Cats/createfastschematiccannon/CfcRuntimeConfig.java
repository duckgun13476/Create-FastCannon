package com.Pink_Cats.createfastschematiccannon;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Live settings shared by the loader callbacks and the explicit reload command. */
public abstract class CfcRuntimeConfig {
    public static volatile boolean enable_CFC = true;
    public static volatile int lazyTick = 5;
    public static volatile int SchematicSpeedupPerTick = 20;
    public static volatile boolean enableCannonTickProtection = true;
    public static volatile int maxCannonWorkMillisPerTick = 20;
    public static volatile Set<String> blocks_unbreak = Collections.singleton("create:blaze_burner");
    public static volatile boolean enable_debug = true;
    public static volatile boolean enable_gunpowder_blocks_compat = false;

    static void applySettings(boolean enable, int speed, int budget, boolean protection, int lazy,
                              List<? extends String> protectedBlocks, boolean debug, boolean gunpowder) {
        Set<String> blocks = Collections.unmodifiableSet(new HashSet<>(protectedBlocks));
        enable_CFC = enable;
        SchematicSpeedupPerTick = speed;
        maxCannonWorkMillisPerTick = budget;
        enableCannonTickProtection = protection;
        lazyTick = lazy;
        blocks_unbreak = blocks;
        enable_debug = debug;
        enable_gunpowder_blocks_compat = gunpowder;
    }
}
