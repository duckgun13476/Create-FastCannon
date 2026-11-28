package com.Pink_Cats.createfastschematiccannon.mixin;

import com.Pink_Cats.createfastschematiccannon.Config;
import com.Pink_Cats.createfastschematiccannon.Createfastschematiccannon;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.schematics.SchematicPrinter;
import com.simibubi.create.content.schematics.block.SchematicannonInventory;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.content.schematics.block.SchematicannonTileEntity;
import com.simibubi.create.foundation.tileEntity.SmartTileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.EmptyHandler;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import static com.simibubi.create.content.schematics.block.SchematicannonTileEntity.MAX_ANCHOR_DISTANCE;
import static com.simibubi.create.content.schematics.block.SchematicannonTileEntity.NEIGHBOUR_CHECKING;

/**
 * Create 0.4 still owns its cannon loop in SchematicannonTileEntity.  Keep the
 * virtual batch here rather than changing tickPrinter itself: each additional
 * print observes Create's own state transition before another print is allowed.
 */
@Mixin(value = SchematicannonTileEntity.class, remap = false)
public abstract class SchematicannonTileEntityMixin extends SmartTileEntity implements INamedContainerProvider {
    public SchematicannonTileEntityMixin(TileEntityType<?> type) {
        super(type);
    }

    @Unique private boolean createfastschematiccannon$waitingForRecovery = true;
    @Unique private int createfastschematiccannon$backoffTicks;
    @Unique private long createfastschematiccannon$previousTickStart;
    @Unique private long createfastschematiccannon$previousGameTime = Long.MIN_VALUE;
    @Unique private int createfastschematiccannon$slowTicks;
    @Unique private int createfastschematiccannon$healthyTicks;
    @Unique private boolean createfastschematiccannon$lagThrottled;
    @Unique private boolean createfastschematiccannon$targetOutsideRange;

    @Shadow public SchematicannonTileEntity.State state;
    @Shadow public int neighbourCheckCooldown;
    @Shadow public abstract void findInventories();
    @Shadow public boolean firstRenderTick;
    @Shadow public BlockPos previousTarget;
    @Shadow public int blocksToPlace;
    @Shadow public SchematicPrinter printer;
    @Shadow public ItemStack missingItem;
    @Shadow public boolean positionNotLoaded;
    @Shadow protected abstract void tickFlyingBlocks();
    @Shadow protected abstract void tickPaperPrinter();
    @Shadow public boolean sendUpdate;
    @Shadow private int skipsLeft;
    @Shadow private boolean blockSkipped;
    @Shadow public int blocksPlaced;
    @Shadow public float schematicProgress;
    @Shadow protected abstract void refillFuelIfPossible();
    @Shadow protected abstract void tickPrinter();
    @Shadow public SchematicannonInventory inventory;
    @Shadow public String statusMsg;
    @Shadow public float fuelLevel;
    @Shadow public boolean hasCreativeCrate;
    @Shadow public LinkedHashSet<LazyOptional<IItemHandler>> attachedInventories;
    @Shadow public abstract double getFuelAddedByGunPowder();
    @Shadow public abstract void updateChecklist();

    @Inject(method = {"tick", "func_73660_a"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void createfastschematiccannon$accelerateTick(CallbackInfo ci) {
        if (!Config.enable_CFC) {
            return;
        }

        boolean tickProtection = Config.enableCannonTickProtection;
        long batchStarted = tickProtection ? System.nanoTime() : 0L;
        if (!tickProtection) {
            // Forget the old timing sample so a reload starts a fresh lag observation.
            createfastschematiccannon$previousTickStart = 0L;
        } else if (!world.isRemote) {
            createfastschematiccannon$observeServerTick(batchStarted, world.getGameTime());
        }

        if (createfastschematiccannon$waitingForRecovery) {
            if (++createfastschematiccannon$backoffTicks <= Config.lazyTick) {
                ci.cancel();
                return;
            }
            createfastschematiccannon$waitingForRecovery = false;
            createfastschematiccannon$backoffTicks = 0;
        }

        super.tick();
        int maxVirtualTicks = tickProtection && createfastschematiccannon$lagThrottled ? 1 : Config.SchematicSpeedupPerTick;
        long workBudgetNanos = Config.maxCannonWorkMillisPerTick * 1_000_000L;
        for (int print = 0; print < maxVirtualTicks; print++) {
            if (print > 0 && tickProtection && System.nanoTime() - batchStarted >= workBudgetNanos) {
                break;
            }
            if (state != SchematicannonTileEntity.State.STOPPED && neighbourCheckCooldown-- <= 0) {
                neighbourCheckCooldown = NEIGHBOUR_CHECKING;
                findInventories();
            }

            firstRenderTick = true;
            previousTarget = printer.getCurrentTarget();
            tickFlyingBlocks();
            if (world.isRemote) {
                ci.cancel();
                return;
            }

            tickPaperPrinter();
            if (state == SchematicannonTileEntity.State.STOPPED) {
                createfastschematiccannon$enterBackoff();
                break;
            }

            refillFuelIfPossible();
            skipsLeft = 1000;
            blockSkipped = true;
            while (blockSkipped && skipsLeft-- > 0) {
                tickPrinter();
            }

            if (createfastschematiccannon$cannotMakeProgress()) {
                createfastschematiccannon$enterBackoff();
                break;
            }
        }

        schematicProgress = blocksToPlace > 0 ? (float) blocksPlaced / blocksToPlace : 0;
        if (sendUpdate) {
            sendUpdate = false;
            world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 6);
        }
        ci.cancel();
    }

    @Unique
    private void createfastschematiccannon$observeServerTick(long now, long gameTime) {
        if (createfastschematiccannon$previousGameTime == gameTime - 1
                && createfastschematiccannon$previousTickStart != 0) {
            long interval = now - createfastschematiccannon$previousTickStart;
            if (interval >= 60_000_000L) {
                createfastschematiccannon$slowTicks = Math.min(2, createfastschematiccannon$slowTicks + 1);
                createfastschematiccannon$healthyTicks = 0;
                if (createfastschematiccannon$slowTicks == 2) {
                    createfastschematiccannon$lagThrottled = true;
                }
            } else if (interval <= 55_000_000L) {
                createfastschematiccannon$slowTicks = 0;
                if (createfastschematiccannon$lagThrottled
                        && ++createfastschematiccannon$healthyTicks >= 20) {
                    createfastschematiccannon$lagThrottled = false;
                    createfastschematiccannon$healthyTicks = 0;
                }
            } else {
                createfastschematiccannon$slowTicks = 0;
                createfastschematiccannon$healthyTicks = 0;
            }
        } else {
            createfastschematiccannon$slowTicks = 0;
            createfastschematiccannon$healthyTicks = 0;
            createfastschematiccannon$lagThrottled = false;
        }
        createfastschematiccannon$previousTickStart = now;
        createfastschematiccannon$previousGameTime = gameTime;
    }

    @Unique
    private void createfastschematiccannon$enterBackoff() {
        createfastschematiccannon$waitingForRecovery = true;
        createfastschematiccannon$backoffTicks = 0;
    }

    @Unique
    private boolean createfastschematiccannon$cannotMakeProgress() {
        return state == SchematicannonTileEntity.State.STOPPED
                || positionNotLoaded
                || missingItem != null
                || (!hasCreativeCrate && fuelLevel <= 0 && "noGunpowder".equals(statusMsg));
    }

    @Inject(method = "initializePrinter", at = @At("HEAD"), cancellable = true, remap = false)
    private void createfastschematiccannon$initializePrinter(ItemStack blueprint, CallbackInfo ci) {
        if (blueprint.isEmpty()) {
            createfastschematiccannon$targetOutsideRange = false;
        }
        if (createfastschematiccannon$targetOutsideRange) {
            statusMsg = "targetOutsideRange";
            ci.cancel();
            return;
        }
        if (!blueprint.hasTag()) {
            state = SchematicannonTileEntity.State.STOPPED;
            statusMsg = "schematicInvalid";
            sendUpdate = true;
            ci.cancel();
            return;
        }
        if (!blueprint.getTag().getBoolean("Deployed")) {
            state = SchematicannonTileEntity.State.STOPPED;
            statusMsg = "schematicNotPlaced";
            sendUpdate = true;
            ci.cancel();
            return;
        }

        printer.loadSchematic(blueprint, world, true);
        if (printer.isWorldEmpty()) {
            state = SchematicannonTileEntity.State.STOPPED;
            statusMsg = "schematicExpired";
            inventory.setStackInSlot(0, ItemStack.EMPTY);
            inventory.setStackInSlot(1, new ItemStack(AllItems.EMPTY_SCHEMATIC.get()));
            printer.resetSchematic();
            sendUpdate = true;
            ci.cancel();
            return;
        }
        long dx = printer.getAnchor().getX() - getPos().getX();
        long dy = printer.getAnchor().getY() - getPos().getY();
        long dz = printer.getAnchor().getZ() - getPos().getZ();
        if (dx * dx + dy * dy + dz * dz >= (long) MAX_ANCHOR_DISTANCE * MAX_ANCHOR_DISTANCE) {
            state = SchematicannonTileEntity.State.STOPPED;
            statusMsg = "targetOutsideRange";
            createfastschematiccannon$targetOutsideRange = true;
            printer.resetSchematic();
            sendUpdate = true;
            ci.cancel();
            return;
        }

        state = SchematicannonTileEntity.State.PAUSED;
        statusMsg = "ready";
        updateChecklist();
        sendUpdate = true;
        blocksToPlace += blocksPlaced;
        ci.cancel();
    }

    @Unique private static final List<String> createfastschematiccannon$charge = new ArrayList<>();

    static {
        createfastschematiccannon$charge.add("block.cratedelight.gunpowder_bag");
    }

    @Inject(method = "refillFuelIfPossible", at = @At("HEAD"), cancellable = true, remap = false)
    private void createfastschematiccannon$refillGunpowderBag(CallbackInfo ci) {
        if (!Config.enable_gunpowder_blocks_compat) {
            return;
        }
        if (hasCreativeCrate) {
            ci.cancel();
            return;
        }

        double fuelPerGunpowder = getFuelAddedByGunPowder();
        if (fuelLevel > fuelPerGunpowder) {
            fuelLevel = (float) fuelPerGunpowder;
            sendUpdate = true;
            ci.cancel();
            return;
        }
        if (fuelLevel > 0) {
            ci.cancel();
            return;
        }

        if (!inventory.getStackInSlot(4).isEmpty()) {
            inventory.getStackInSlot(4).shrink(1);
        } else {
            boolean foundExternalGunpowder = false;
            for (LazyOptional<IItemHandler> cap : attachedInventories) {
                IItemHandler handler = cap.orElse(EmptyHandler.INSTANCE);
                ItemStack cache = new ItemStack(Items.GUNPOWDER, 0);
                for (int slot = 0; slot < handler.getSlots(); slot++) {
                    ItemStack stack = handler.getStackInSlot(slot);
                    if (stack.getCount() <= 0 || !createfastschematiccannon$charge.contains(stack.getItem().getTranslationKey())) {
                        continue;
                    }
                    ItemStack extracted = handler.extractItem(slot, 1, false);
                    if (!extracted.isEmpty()) {
                        cache.setCount(9);
                        break;
                    }
                }
                if (!cache.isEmpty()) {
                    ItemStack fuelSlot = inventory.getStackInSlot(4);
                    if (fuelSlot.isEmpty()) {
                        inventory.setStackInSlot(4, cache.copy());
                    } else {
                        fuelSlot.grow(cache.getCount());
                        inventory.setStackInSlot(4, fuelSlot);
                    }
                }
                if (ItemHelper.extract(handler, stack -> inventory.isItemValid(4, stack), 1, false).isEmpty()) {
                    continue;
                }
                foundExternalGunpowder = true;
                break;
            }
            if (!foundExternalGunpowder) {
                state = SchematicannonTileEntity.State.PAUSED;
                statusMsg = "noGunpowder";
                sendUpdate = true;
                ci.cancel();
                return;
            }
        }

        fuelLevel += fuelPerGunpowder;
        if ("noGunpowder".equals(statusMsg)) {
            if (blocksPlaced > 0) {
                state = SchematicannonTileEntity.State.RUNNING;
            }
            statusMsg = "ready";
        }
        sendUpdate = true;
        ci.cancel();
    }

    @Redirect(
            method = "tickPrinter",
            at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/schematics/SchematicPrinter;handleCurrentTarget(Lcom/simibubi/create/content/schematics/SchematicPrinter$BlockTargetHandler;Lcom/simibubi/create/content/schematics/SchematicPrinter$EntityTargetHandler;)V"),
            remap = false)
    private void createfastschematiccannon$guardForbiddenBlock(SchematicPrinter printer,
                                                               SchematicPrinter.BlockTargetHandler blockHandler,
                                                               SchematicPrinter.EntityTargetHandler entityHandler) {
        SchematicPrinter.BlockTargetHandler guarded = (target, desired, blockEntity) -> {
            if (world != null) {
                String id = world.getBlockState(target).getBlock().toString().replaceAll("Block\\{(.*?)\\}", "$1");
                if (Config.blocks_unbreak.contains(id)) {
                    if (Config.enable_debug) {
                        Createfastschematiccannon.LOGGER.info("CFC refused forbidden cannon target {}", id);
                    }
                    blockSkipped = true;
                    statusMsg = "searching";
                    return;
                }
            }
            blockHandler.handle(target, desired, blockEntity);
        };
        printer.handleCurrentTarget(guarded, entityHandler);
    }
}
