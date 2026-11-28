package com.Pink_Cats.createfastschematiccannon.mixin;

import com.Pink_Cats.createfastschematiccannon.Config;
import com.Pink_Cats.createfastschematiccannon.Createfastschematiccannon;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.schematics.SchematicPrinter;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import com.simibubi.create.content.schematics.cannon.SchematicannonInventory;
import com.simibubi.create.content.schematics.cannon.SchematicannonMenu;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import io.github.fabricators_of_create.porting_lib.transfer.StorageProvider;
import java.util.Map;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.Pink_Cats.createfastschematiccannon.Config.enable_gunpowder_blocks_compat;
import static com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity.MAX_ANCHOR_DISTANCE;
import static com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity.NEIGHBOUR_CHECKING;


@Mixin(value = SchematicannonBlockEntity.class,remap = false)
public abstract class SchematicCannonBlockEntityMixin extends SmartBlockEntity implements MenuProvider {

    public SchematicCannonBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Unique public boolean createfastschematiccannon$MissingTick =true;
    @Unique public int createfastschematiccannon$MissingCount = 0;
    @Unique private long createfastschematiccannon$previousTickStart;
    @Unique private long createfastschematiccannon$previousGameTime = Long.MIN_VALUE;
    @Unique private int createfastschematiccannon$slowTicks;
    @Unique private int createfastschematiccannon$healthyTicks;
    @Unique private boolean createfastschematiccannon$lagThrottled;

    @Shadow public SchematicannonBlockEntity.State state;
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
    @Shadow public int blocksPlaced;
    @Shadow private boolean blockSkipped;
    @Shadow public float schematicProgress;
    @Shadow protected abstract void refillFuelIfPossible();
    @Shadow protected abstract void tickPrinter();


    @Inject(method = "tick" ,at=@At("HEAD" ),cancellable = true,remap = false)
    public void tick(CallbackInfo ci){
        if (!Config.enable_CFC)
            return;

        boolean tickProtection = Config.enableCannonTickProtection;
        long batchStarted = tickProtection ? System.nanoTime() : 0L;
        if (!tickProtection) {
            // Forget the old timing sample so a reload starts a fresh lag observation.
            createfastschematiccannon$previousTickStart = 0L;
        } else if (!level.isClientSide) {
            createfastschematiccannon$observeServerTick(batchStarted, level.getGameTime());
        }

        //if (createfastschematiccannon$MissingCount !=0){

        //}


        if (createfastschematiccannon$MissingCount > (Config.lazyTick)){
            createfastschematiccannon$MissingTick = false;
            createfastschematiccannon$MissingCount = 0;
        }

        if (createfastschematiccannon$MissingTick){
            createfastschematiccannon$MissingCount +=1;
            ci.cancel();
            return;

        }
        super.tick();
        int maxVirtualTicks = tickProtection && createfastschematiccannon$lagThrottled ? 1 : Config.SchematicSpeedupPerTick;
        long workBudgetNanos = Config.maxCannonWorkMillisPerTick * 1_000_000L;
        for (int x = 0; x < maxVirtualTicks; x++) {
            if (x > 0 && (createfastschematiccannon$MissingTick
                    || (tickProtection && System.nanoTime() - batchStarted >= workBudgetNanos))) {
                break;
            }
            if (!createfastschematiccannon$MissingTick){

                if (state != SchematicannonBlockEntity.State.STOPPED && neighbourCheckCooldown-- <= 0) {
                    neighbourCheckCooldown = NEIGHBOUR_CHECKING;
                    findInventories();
                }

                firstRenderTick = true;
                previousTarget = printer.getCurrentTarget();
                tickFlyingBlocks();

                if (level.isClientSide)
                {ci.cancel();
                    return;}

                // Update Fuel and Paper
                tickPaperPrinter();
                createfastschematiccannon$stopBatchAfterPaper();
                if (!createfastschematiccannon$MissingTick) {
                    refillFuelIfPossible();

                    // Update Printer
                    skipsLeft = 1000;
                    blockSkipped = true;
                    while (blockSkipped && skipsLeft-- > 0) {
                        tickPrinter();
                    }
                    createfastschematiccannon$stopBatchIfNoProgress();
                }

                schematicProgress = 0;
                if (blocksToPlace > 0)
                    schematicProgress = (float) blocksPlaced / blocksToPlace;

                // Update Client block entity
                if (sendUpdate) {
                    sendUpdate = false;
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 6);
                }
            }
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

    @Shadow public SchematicannonInventory inventory;
    @Shadow public String statusMsg;
    @Shadow public int remainingFuel;
    @Shadow public boolean hasCreativeCrate;

    @Unique private boolean createfastschematiccannon$IsNotLoad = false;

    @Inject(method = "initializePrinter", at = @At("HEAD"), cancellable = true)
    protected void initializePrinterInject(ItemStack blueprint, CallbackInfo ci) {

        //System.out.println(createfastschematiccannon$IsNotLoad);


        if (blueprint.isEmpty())
            createfastschematiccannon$IsNotLoad = false;


        if (createfastschematiccannon$IsNotLoad) {
            statusMsg = "targetOutsideRange";
            ci.cancel();
            return;
        }

        if (!blueprint.hasTag()) {
            state = SchematicannonBlockEntity.State.STOPPED;
            statusMsg = "schematicInvalid";
            sendUpdate = true;
            ci.cancel();
            return;
        }

        if (!blueprint.getTag()
                .getBoolean("Deployed")) {
            state = SchematicannonBlockEntity.State.STOPPED;
            statusMsg = "schematicNotPlaced";
            sendUpdate = true;
            ci.cancel();
            return;
        }

        // Load blocks into reader
        printer.loadSchematic(blueprint, level, true);
        if (printer.isErrored()) {
            state = SchematicannonBlockEntity.State.STOPPED;
            statusMsg = "schematicErrored";
            inventory.setStackInSlot(0, ItemStack.EMPTY);
            inventory.setStackInSlot(1, new ItemStack(AllItems.EMPTY_SCHEMATIC.get()));
            printer.resetSchematic();
            sendUpdate = true;
            ci.cancel();
            return;
        }

        if (printer.isWorldEmpty()) {
            state = SchematicannonBlockEntity.State.STOPPED;
            statusMsg = "schematicExpired";
            inventory.setStackInSlot(0, ItemStack.EMPTY);
            inventory.setStackInSlot(1, new ItemStack(AllItems.EMPTY_SCHEMATIC.get()));
            printer.resetSchematic();
            sendUpdate = true;
            ci.cancel();
            return;
        }

        if (!printer.getAnchor()
                .closerThan(getBlockPos(), MAX_ANCHOR_DISTANCE)) {
            state = SchematicannonBlockEntity.State.STOPPED;
            statusMsg = "targetOutsideRange";
            createfastschematiccannon$IsNotLoad = true;
            printer.resetSchematic();
            sendUpdate = true;
            ci.cancel();
            return;
        }

        state = SchematicannonBlockEntity.State.PAUSED;
        statusMsg = "ready";
        updateChecklist();
        sendUpdate = true;
        blocksToPlace += blocksPlaced;
        ci.cancel();
    }


    @Shadow public abstract void updateChecklist();

    @Unique
    private void createfastschematiccannon$stopBatchAfterPaper() {
        // A completed/invalid paper stage is terminal. The other unavailable
        // states must reach tickPrinter once after the lazy backoff expires so
        // Create can observe newly loaded chunks, replenished inventories, or
        // fuel before this virtual batch is put back to sleep.
        if (state == SchematicannonBlockEntity.State.STOPPED) {
            createfastschematiccannon$MissingTick = true;
        }
    }

    @Unique
    private void createfastschematiccannon$stopBatchIfNoProgress() {
        if (state == SchematicannonBlockEntity.State.STOPPED
                || positionNotLoaded
                || missingItem != null
                || (!hasCreativeCrate && remainingFuel <= 0 && "noGunpowder".equals(statusMsg))) {
            createfastschematiccannon$MissingTick = true;
        }
    }


    @Redirect(
            method = "tickPrinter",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/simibubi/create/content/schematics/SchematicPrinter;handleCurrentTarget(Lcom/simibubi/create/content/schematics/SchematicPrinter$BlockTargetHandler;Lcom/simibubi/create/content/schematics/SchematicPrinter$EntityTargetHandler;)V"
            ),
            remap = false)
    protected void redirectHandleCurrentTarget(
            SchematicPrinter instance,
            SchematicPrinter.BlockTargetHandler originalBlockHandler,
            SchematicPrinter.EntityTargetHandler originalEntityHandler) {

        SchematicPrinter.BlockTargetHandler wrappedBlockHandler = (target, blockState, blockEntity) -> {

            if (level != null) {
                BlockState TargetState = level.getBlockState(target);
                String targetstring = TargetState.getBlock()
                        .toString().replaceAll("Block\\{(.*?)\\}", "$1");
                boolean IsUnBreakable = Config.blocks_unbreak.stream().anyMatch(targetstring::equals);
                if (IsUnBreakable) {
                    if (Config.enable_debug) {
                        Createfastschematiccannon.LOGGER.info(
                                "Block [{}] in [{},{},{}] is forbid by CFC",
                                targetstring, target.getX(), target.getY(), target.getZ()
                        );
                    }
                    this.blockSkipped = true;
                    this.statusMsg = "searching";
                    return;
                }
            }

            originalBlockHandler.handle(target, blockState, blockEntity);
        };

        // Vanilla handleCurrentTarget method
        instance.handleCurrentTarget(wrappedBlockHandler, originalEntityHandler);
    }



    @Shadow public abstract int getShotsPerGunpowder();
    @Shadow private Map<Direction, StorageProvider<ItemVariant>> storages;

    @Inject(method = "refillFuelIfPossible", at = @At("HEAD"), cancellable = true, remap = false)
    private void createfastschematiccannon$refillFuel(CallbackInfo ci) {
        if (!enable_gunpowder_blocks_compat)
            return;
        if (hasCreativeCrate) {
            ci.cancel();
            return;
        }
        if (remainingFuel > getShotsPerGunpowder()) {
            remainingFuel = getShotsPerGunpowder();
            sendUpdate = true;
            ci.cancel();
            return;
        }
        if (remainingFuel > 0) {
            ci.cancel();
            return;
        }

        if (!inventory.getStackInSlot(4).isEmpty()) {
            inventory.getStackInSlot(4).shrink(1);
        } else {
            boolean externalGunpowderFound = false;
            for (Map.Entry<Direction, StorageProvider<ItemVariant>> entry : storages.entrySet()) {
                Storage<ItemVariant> storage = entry.getValue().get(entry.getKey().getOpposite());
                if (storage == null)
                    continue;
                // One bag becomes nine powder in the cannon's own fuel slot.
                // Commit extraction before mutating the slot; only consume a bag
                // when all nine resulting powder items fit.
                ItemStack fuelSlot = inventory.getStackInSlot(4);
                if (fuelSlot.isEmpty() || (fuelSlot.is(Items.GUNPOWDER) && fuelSlot.getCount() <= fuelSlot.getMaxStackSize() - 9)) {
                    try (Transaction transaction = Transaction.openOuter()) {
                        for (StorageView<ItemVariant> view : storage.iterable(transaction)) {
                            ItemVariant variant = view.getResource();
                            if (variant == null || view.getAmount() <= 0
                                    || !"block.cratedelight.gunpowder_bag".equals(variant.getItem().getDescriptionId()))
                                continue;
                            if (storage.extract(variant, 1, transaction) != 1)
                                continue;
                            transaction.commit();
                            if (fuelSlot.isEmpty()) {
                                inventory.setStackInSlot(4, new ItemStack(Items.GUNPOWDER, 9));
                            } else {
                                fuelSlot.grow(9);
                                inventory.setStackInSlot(4, fuelSlot);
                            }
                            break;
                        }
                    }
                }
                try (Transaction transaction = Transaction.openOuter()) {
                    if (storage.extract(ItemVariant.of(Items.GUNPOWDER), 1, transaction) == 1) {
                        transaction.commit();
                        externalGunpowderFound = true;
                        break;
                    }
                }
            }
            if (!externalGunpowderFound) {
                state = SchematicannonBlockEntity.State.PAUSED;
                statusMsg = "noGunpowder";
                sendUpdate = true;
                ci.cancel();
                return;
            }
        }

        remainingFuel += getShotsPerGunpowder();
        if ("noGunpowder".equals(statusMsg)) {
            if (blocksPlaced > 0)
                state = SchematicannonBlockEntity.State.RUNNING;
            statusMsg = "ready";
        }
        sendUpdate = true;
        ci.cancel();
    }

}
