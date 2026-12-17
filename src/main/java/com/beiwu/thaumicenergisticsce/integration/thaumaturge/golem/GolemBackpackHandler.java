package com.beiwu.thaumicenergisticsce.integration.thaumaturge.golem;

import appeng.api.ids.AEComponents;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.golem.ItemGolemBell;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.EquipmentSlot;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcGolem;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcWand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.ThEIds;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;
import com.beiwu.thaumicenergisticsce.item.ItemGolemWirelessBackpack;
import com.beiwu.thaumicenergisticsce.util.ThEItemTags;

@EventBusSubscriber(modid = ThEIds.MODID)
public final class GolemBackpackHandler {

    private static final String KEY_BACKPACK = "ThEWirelessBackpackItem";
    static final String KEY_LINK = "ThEWifiBackpackLink";
    static final String KEY_SKIN = "ThEBackpackSkin";
    static final String KEY_FACADE = "ThEBackpackFacade";

    private static final Map<UUID, GlobalPos> LINK_CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private GolemBackpackHandler() {}

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityThaumaturgeGolem golem)) {
            return;
        }

        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(event.getHand());
        if (TcGolem.isGoggles(held) || TcWand.isWand(held)) {
            var slot = TcWand.isWand(held) ? EquipmentSlot.MAINHAND : EquipmentSlot.HEAD;
            if (!event.getLevel().isClientSide() && owns(golem, player)
                    && golem.getItemBySlot(slot).isEmpty()) {
                golem.setItemSlot(slot, player.isCreative() ? held.copyWithCount(1) : held.split(1));
                playEquipSound(golem);
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
        if (held.isEmpty()) {
            if (player.isShiftKeyDown() && !event.getLevel().isClientSide() && owns(golem, player)) {
                salvage(golem);
            }
            return;
        }

        if (held.getItem() instanceof ItemGolemWirelessBackpack backpack) {
            if (event.getLevel().isClientSide()) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
                return;
            }
            if (equip(golem, player, held, backpack)) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
            return;
        }

        if (held.getItem() instanceof ItemGolemBell) {
            if (!player.isShiftKeyDown()) {
                return;
            }
            if (event.getLevel().isClientSide()) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
                return;
            }
            if (dismantle(golem, player)) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
            return;
        }

        if (!hasBackpack(golem)) {
            return;
        }
        BackpackSkins skin = FacadeToSkinMapping.skinFor(held);
        if (skin == null) {
            return;
        }
        if (event.getLevel().isClientSide()) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
        if (repaint(golem, player, held, skin)) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof EntityThaumaturgeGolem golem)) {
            return;
        }
        if (TcGolem.goggles(golem)) {
            addDrop(event, golem, golem.getItemBySlot(EquipmentSlot.HEAD));
            golem.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        }
        GlobalPos link = getLink(golem);
        if (link == null) {
            return;
        }
        addDrop(event, golem, backpackFor(golem, link));
        ItemStack facade = getFacade(golem);
        if (!facade.isEmpty()) {
            addDrop(event, golem, facade);
        }
    }

    private static void addDrop(LivingDropsEvent event, EntityThaumaturgeGolem golem, ItemStack stack) {
        ItemEntity drop = new ItemEntity(golem.level(), golem.getX(), golem.getY(), golem.getZ(), stack);
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }

    private static ItemStack backpackFor(EntityThaumaturgeGolem golem, GlobalPos link) {
        var data = golem.getPersistentData();
        ItemStack backpack = data.contains(KEY_BACKPACK)
                ? ThEItemTags.loadOptional(data.getCompoundOrEmpty(KEY_BACKPACK), golem.registryAccess()).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY;
        if (!backpack.is(TECEItems.GOLEM_WIFI_BACKPACK.get())) {
            backpack = new ItemStack(TECEItems.GOLEM_WIFI_BACKPACK.get());
        }
        backpack.setCount(1);
        backpack.set(AEComponents.WIRELESS_LINK_TARGET, link);
        return backpack;
    }

    private static boolean equip(EntityThaumaturgeGolem golem, Player player, ItemStack held,
            ItemGolemWirelessBackpack backpack) {
        if (!owns(golem, player) || hasBackpack(golem)) {
            return false;
        }
        GlobalPos link = backpack.getLinkedPosition(held);
        if (link == null) {
            return false;
        }

        golem.getPersistentData().put(KEY_BACKPACK,
                ThEItemTags.save(held.copyWithCount(1), golem.registryAccess()));
        setLink(golem, link);
        setSkin(golem, BackpackSkins.Thaumium);

        playEquipSound(golem);
        if (!player.isCreative()) {
            held.shrink(1);
        }
        return true;
    }

    private static boolean dismantle(EntityThaumaturgeGolem golem, Player player) {
        if (!owns(golem, player)) {
            return false;
        }
        GlobalPos link = getLink(golem);
        if (link == null) {
            return false;
        }

        releasePack(golem, link, !player.isCreative());

        playEquipSound(golem);
        return true;
    }

    private static void salvage(EntityThaumaturgeGolem golem) {
        GlobalPos link = getLink(golem);
        if (link == null) {
            return;
        }

        releasePack(golem, link, true);

        playEquipSound(golem);
    }

    private static void releasePack(EntityThaumaturgeGolem golem, GlobalPos link, boolean returnFacade) {
        drop(golem, backpackFor(golem, link));

        ItemStack facade = getFacade(golem);
        if (returnFacade && !facade.isEmpty()) {
            drop(golem, facade);
        }

        clear(golem);
    }

    private static boolean repaint(EntityThaumaturgeGolem golem, Player player, ItemStack held,
            BackpackSkins skin) {
        if (!owns(golem, player)) {
            return false;
        }

        ItemStack previous = getFacade(golem);
        if (!previous.isEmpty() && !player.isCreative()) {
            drop(golem, previous);
        }

        golem.getPersistentData().remove(KEY_FACADE);
        if (!player.isCreative()) {
            golem.getPersistentData().put(KEY_FACADE, ThEItemTags.save(held.copyWithCount(1), golem.registryAccess()));
            held.shrink(1);
        }
        setSkin(golem, skin);

        playEquipSound(golem);
        return true;
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void returnGoggles(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || !event.getEntity().isShiftKeyDown()
                || !(event.getTarget() instanceof EntityThaumaturgeGolem g)
                || !owns(g, event.getEntity()) || !TcGolem.goggles(g)) return;
        var stack = g.getItemBySlot(EquipmentSlot.HEAD);
        g.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        drop(g, stack);
    }

    private static boolean owns(EntityThaumaturgeGolem golem, Player player) {
        return golem.ownerIdentity().map(uuid -> uuid.equals(player.getUUID())).orElse(false);
    }

    private static void playEquipSound(EntityThaumaturgeGolem golem) {
        golem.level().playSound(null, golem.getX(), golem.getY(), golem.getZ(),
                SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.NEUTRAL, 0.5F, 1.0F);
    }

    public static boolean hasBackpack(EntityThaumaturgeGolem golem) {
        return golem.getPersistentData().contains(KEY_LINK);
    }

    @Nullable
    public static GlobalPos getLink(EntityThaumaturgeGolem golem) {
        CompoundTag data = golem.getPersistentData();
        if (!data.contains(KEY_LINK)) {
            LINK_CACHE.remove(golem.getUUID());
            return null;
        }
        GlobalPos cached = LINK_CACHE.get(golem.getUUID());
        if (cached != null) {
            return cached;
        }
        GlobalPos decoded = GlobalPos.CODEC.parse(NbtOps.INSTANCE, data.getCompoundOrEmpty(KEY_LINK)).result().orElse(null);
        if (decoded != null) {
            LINK_CACHE.put(golem.getUUID(), decoded);
        }
        return decoded;
    }

    public static void setLink(EntityThaumaturgeGolem golem, GlobalPos link) {
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, link)
                .result()
                .ifPresent(encoded -> golem.getPersistentData().put(KEY_LINK, encoded));
        LINK_CACHE.put(golem.getUUID(), link);
    }

    public static BackpackSkins getSkin(EntityThaumaturgeGolem golem) {
        return BackpackSkins.fromOrdinal(golem.getPersistentData().getIntOr(KEY_SKIN, 0));
    }

    public static void setSkin(EntityThaumaturgeGolem golem, BackpackSkins skin) {
        golem.getPersistentData().putInt(KEY_SKIN, skin.ordinal());
        GolemBackpackTickHandler.syncNow(golem);
    }

    private static void drop(EntityThaumaturgeGolem golem, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (golem.level() instanceof ServerLevel serverLevel) {
            golem.spawnAtLocation(serverLevel, stack);
        }
    }

    public static ItemStack getFacade(EntityThaumaturgeGolem golem) {
        CompoundTag data = golem.getPersistentData();
        if (!data.contains(KEY_FACADE)) {
            return ItemStack.EMPTY;
        }
        return ThEItemTags.loadOptional(data.getCompoundOrEmpty(KEY_FACADE), golem.registryAccess())
                .orElse(ItemStack.EMPTY);
    }

    public static void clear(EntityThaumaturgeGolem golem) {
        CompoundTag data = golem.getPersistentData();
        data.remove(KEY_BACKPACK);
        data.remove(KEY_LINK);
        data.remove(KEY_SKIN);
        data.remove(KEY_FACADE);
        LINK_CACHE.remove(golem.getUUID());
        GolemBackpackTickHandler.clearBackpackState(golem);
    }
}
