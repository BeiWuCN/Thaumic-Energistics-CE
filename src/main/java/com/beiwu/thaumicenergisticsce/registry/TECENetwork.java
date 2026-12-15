package com.beiwu.thaumicenergisticsce.registry;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import com.beiwu.thaumicenergisticsce.network.ArcaneCraftCostPayload;
import com.beiwu.thaumicenergisticsce.network.InscriberCostPayload;
import com.beiwu.thaumicenergisticsce.network.ArcaneUnbindPayload;
import com.beiwu.thaumicenergisticsce.network.EncoderActionPayload;
import com.beiwu.thaumicenergisticsce.network.EncoderSourcePayload;
import com.beiwu.thaumicenergisticsce.network.EssentiaDepositPayload;
import com.beiwu.thaumicenergisticsce.network.EssentiaPhialTakePayload;
import com.beiwu.thaumicenergisticsce.network.EssentiaFillPayload;
import com.beiwu.thaumicenergisticsce.network.EssentiaInterfaceMarkPayload;
import com.beiwu.thaumicenergisticsce.network.EssentiaBusConfigPayload;
import com.beiwu.thaumicenergisticsce.network.GolemBackpackPayload;
import com.beiwu.thaumicenergisticsce.network.InscriberGridFillPayload;
import com.beiwu.thaumicenergisticsce.network.InscriberGridPayload;
import com.beiwu.thaumicenergisticsce.network.PartitionWellPayload;
import com.beiwu.thaumicenergisticsce.network.TerminalScanPayload;

public final class TECENetwork {

    private TECENetwork() {}

    private static final String VERSION = "1";

    public static void register(IEventBus modBus) {
        modBus.addListener(TECENetwork::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToServer(EssentiaPhialTakePayload.TYPE, EssentiaPhialTakePayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToServer(
                TerminalScanPayload.TYPE,
                TerminalScanPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToServer(
                InscriberGridPayload.TYPE,
                InscriberGridPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToServer(
                InscriberGridFillPayload.TYPE,
                InscriberGridFillPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToServer(
                EssentiaDepositPayload.TYPE,
                EssentiaDepositPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToServer(
                EssentiaFillPayload.TYPE,
                EssentiaFillPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToServer(
                EssentiaBusConfigPayload.TYPE,
                EssentiaBusConfigPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToServer(
                PartitionWellPayload.TYPE,
                PartitionWellPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToServer(
                EncoderActionPayload.TYPE,
                EncoderActionPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToServer(
                EncoderSourcePayload.TYPE,
                EncoderSourcePayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        registrar.playToClient(GolemBackpackPayload.TYPE, GolemBackpackPayload.CODEC, (payload, context) -> payload.handleOnClient(context.player()));
        registrar.playToClient(ArcaneCraftCostPayload.TYPE, ArcaneCraftCostPayload.CODEC, (payload, context) -> payload.handleOnClient(context.player()));
        registrar.playToClient(InscriberCostPayload.TYPE, InscriberCostPayload.CODEC, (payload, context) -> payload.handleOnClient(context.player()));
        registrar.playToServer(
                ArcaneUnbindPayload.TYPE,
                ArcaneUnbindPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
        // JEI 把要素拖到源质接口上时走这条；漏登记时客户端发出去的包没人接。
        registrar.playToServer(
                EssentiaInterfaceMarkPayload.TYPE,
                EssentiaInterfaceMarkPayload.CODEC,
                (payload, context) -> payload.handle(context.player()));
    }
}
