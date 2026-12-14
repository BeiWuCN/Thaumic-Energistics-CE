package com.beiwu.thaumicenergistics_ce.client;

import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import com.beiwu.thaumicenergistics_ce.integration.thaumaturge.golem.BackpackSkins;
import com.beiwu.thaumicenergistics_ce.network.GolemBackpackPayload;

/**
 * 客户端持有的副本：哪些傀儡背着背包，长什么样。以实体为弱键，
 * 傀儡离开世界就带走它的条目；未知傀儡读作「没有背包」，渲染器从第一帧就安全。
 */
public final class GolemBackpackClientData {

    private static final Map<EntityThaumaturgeGolem, Integer> STATUS = new WeakHashMap<>();
    private static final Map<EntityThaumaturgeGolem, BackpackSkins> SKINS = new WeakHashMap<>();

    private static final Map<EntityThaumaturgeGolem, Integer> PONDER = new WeakHashMap<>();

    public static float ponderTime(EntityThaumaturgeGolem golem, float partial) {
        var start = PONDER.get(golem);
        if (start == null) return -1;
        float elapsed = golem.tickCount - start + partial;
        if (elapsed < 70) return elapsed;
        PONDER.remove(golem);
        return -1;
    }

    private record Transfer(ItemStack stack, int until) {}
    private static final Map<EntityThaumaturgeGolem, Transfer> TRANSFERS = new WeakHashMap<>();

    public static ItemStack cargo(EntityThaumaturgeGolem golem) {
        var transfer = TRANSFERS.get(golem);
        if (transfer == null) return ItemStack.EMPTY;
        if (golem.tickCount < transfer.until()) return transfer.stack();
        TRANSFERS.remove(golem);
        return ItemStack.EMPTY;
    }

    private GolemBackpackClientData() {}

    public static void accept(GolemBackpackPayload payload) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        Entity entity = Minecraft.getInstance().level.getEntity(payload.entityId());
        if (!(entity instanceof EntityThaumaturgeGolem golem)) {
            return;
        }
        if (payload.status() == GolemBackpackPayload.STATUS_PONDER) {
            PONDER.put(golem, golem.tickCount);
            return;
        }
        if (payload.status() == GolemBackpackPayload.STATUS_TRANSFER) {
            TRANSFERS.put(golem, new Transfer(payload.cargo(), golem.tickCount + 12));
            return;
        }
        if (payload.status() == GolemBackpackPayload.STATUS_NO_BACKPACK) {
            TRANSFERS.remove(golem);
            STATUS.remove(golem);
            SKINS.remove(golem);
        } else {
            STATUS.put(golem, payload.status());
            SKINS.put(golem, BackpackSkins.fromOrdinal(payload.skinOrdinal()));
        }
    }

    public static boolean hasBackpack(EntityThaumaturgeGolem golem) {
        return STATUS.containsKey(golem);
    }

    public static boolean isWorking(EntityThaumaturgeGolem golem) {
        return STATUS.getOrDefault(golem, GolemBackpackPayload.STATUS_NO_BACKPACK)
                == GolemBackpackPayload.STATUS_WORKING;
    }

    public static BackpackSkins skinOf(EntityThaumaturgeGolem golem) {
        return SKINS.getOrDefault(golem, BackpackSkins.Thaumium);
    }
}
