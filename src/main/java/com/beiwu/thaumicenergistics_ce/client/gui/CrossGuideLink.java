package com.beiwu.thaumicenergistics_ce.client.gui;

import com.beiwu.thaumicenergistics_ce.ThEIds;
import guideme.GuidesCommon;
import guideme.PageAnchor;
import guideme.compiler.IndexingContext;
import guideme.compiler.IndexingSink;
import guideme.compiler.PageCompiler;
import guideme.compiler.tags.FlowTagCompiler;
import guideme.document.flow.LytFlowLink;
import guideme.document.flow.LytFlowParent;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** GuideME resolves ordinary Markdown links within the current guide only. */
public final class CrossGuideLink extends FlowTagCompiler {
    @Override
    public Set<String> getTagNames() {
        return Set.of("TECEGuideLink");
    }

    @Override
    protected void compile(PageCompiler compiler, LytFlowParent parent, MdxJsxElementFields tag) {
        var page = ResourceLocation.tryParse(tag.getAttributeString("page", ""));
        if (page == null || !(page.getNamespace().equals(ThEIds.AE2) || page.getNamespace().equals(ThEIds.MODID))) {
            parent.appendError(compiler, "Expected an AE2 or Thaumic Energistics page", tag);
            return;
        }
        var guide = ResourceLocation.fromNamespaceAndPath(page.getNamespace(), "guide");
        var link = new LytFlowLink();
        link.setClickCallback(host -> {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                GuidesCommon.openGuide(player, guide, PageAnchor.page(page));
            }
        });
        compiler.compileFlowContext(tag.children(), link);
        parent.append(link);
    }

    @Override
    public void index(IndexingContext context, MdxJsxElementFields tag, IndexingSink sink) {
        context.indexContent(tag.children(), sink);
    }
}
