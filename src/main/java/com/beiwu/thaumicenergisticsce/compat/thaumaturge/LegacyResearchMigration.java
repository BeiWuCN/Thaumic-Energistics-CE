package com.beiwu.thaumicenergisticsce.compat.thaumaturge;

import com.beiwu.thaumicenergisticsce.ThEIds;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
import com.leclowndu93150.thaumaturge.api.capability.ResearchFlag;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.content.research.PlayerKnowledge;
import com.leclowndu93150.thaumaturge.registry.TTAttachments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class LegacyResearchMigration {
    private static final String MIGRATED_TAG = ThEIds.MODID + ":legacy_research_migrated";
    private static final java.util.Map<String, String> RENAMED_RESEARCH = java.util.Map.of(
            "mystic_crystal_growth", "thaumic_crystal_growth",
            "mystic_crystal_circuit", "thaumic_crystal_circuit",
            "mystic_processor", "thaumic_processor");

    private LegacyResearchMigration() {}

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var persistent = player.getPersistentData();
        PlayerKnowledge knowledge = player.getData(TTAttachments.KNOWLEDGE);
        boolean migrated = migrateResearch(knowledge);
        if (!persistent.getBooleanOr(MIGRATED_TAG, false)) {
            migrated |= migrateKnowledgePoints(knowledge);
            persistent.putBoolean(MIGRATED_TAG, true);
        }
        if (migrated) knowledge.sync(player);
    }

    private static boolean migrateResearch(PlayerKnowledge knowledge) {
        List<Identifier> legacyIds = new ArrayList<>();
        for (Identifier id : knowledge.researchList()) {
            if (id.getNamespace().equals(ThEIds.LEGACY_MODID)
                    || (id.getNamespace().equals(ThEIds.MODID)
                            && RENAMED_RESEARCH.containsKey(id.getPath()))) {
                legacyIds.add(id);
            }
        }
        for (Identifier oldId : legacyIds) {
            Identifier newId = ThEIds.id(RENAMED_RESEARCH.getOrDefault(oldId.getPath(), oldId.getPath()));
            if (newId.equals(oldId)) continue;
            boolean completed = knowledge.isResearchComplete(oldId);
            int stage = knowledge.researchStage(oldId);
            knowledge.addResearch(newId);
            if (completed) knowledge.markComplete(newId);
            if (stage > 0) knowledge.setResearchStage(newId, Math.max(stage, knowledge.researchStage(newId)));
            for (ResearchFlag flag : ResearchFlag.values()) {
                if (knowledge.hasResearchFlag(oldId, flag)) knowledge.setResearchFlag(newId, flag);
            }
            knowledge.removeResearch(oldId);
        }
        return !legacyIds.isEmpty();
    }

    private static boolean migrateKnowledgePoints(PlayerKnowledge knowledge) {
        ResourceKey<IResearchCategory> oldCategory = ResourceKey.create(IResearchCategory.REGISTRY_KEY,
                Identifier.fromNamespaceAndPath(ThEIds.LEGACY_MODID, ThEIds.LEGACY_MODID));
        ResourceKey<IResearchCategory> newCategory = ResourceKey.create(IResearchCategory.REGISTRY_KEY,
                ThEIds.id(ThEIds.MODID));
        boolean migrated = false;
        for (KnowledgeType type : KnowledgeType.values()) {
            int points = knowledge.knowledge(type, oldCategory);
            if (points > 0) {
                knowledge.addKnowledge(type, newCategory, points);
                migrated = true;
            }
        }
        return migrated;
    }
}
