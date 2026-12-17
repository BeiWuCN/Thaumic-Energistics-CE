package com.beiwu.thaumicenergisticsce.client.integration.ae2wtlib;

import appeng.client.gui.WidgetContainer;
import com.beiwu.thaumicenergisticsce.mixin.WidgetContainerAccessor;
import de.mari_023.ae2wtlib.api.gui.ScrollingUpgradesPanel;

final class WirelessUpgradePanel {
    private WirelessUpgradePanel() {}

    static void finishLayout(WidgetContainer widgets, ScrollingUpgradesPanel panel, int visibleRows) {
        // Both panels reposition the same slots. Remove the default panel after screen initialization.
        ((WidgetContainerAccessor) widgets).tce$compositeWidgets().remove("upgrades");
        panel.setMaxRows(Math.max(2, visibleRows));
    }
}
