package com.cylee.cattributes;

import com.cylee.cattributes.command.CattributesCommands;
import com.cylee.cattributes.event.ClientInputHandler;
import com.cylee.cattributes.event.DirectHealingEventHandler;
import com.cylee.cattributes.event.GunEventHandler;
import com.cylee.cattributes.event.LifestealEventHandler;
import com.cylee.cattributes.event.MeleeEventHandler;
import com.cylee.cattributes.event.ServerLifecycleHandler;
import com.cylee.cattributes.network.ModNetwork;
import com.cylee.cattributes.registry.ModAttributes;
import com.cylee.cattributes.registry.ModGameRules;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Cattributes.MODID)
public final class Cattributes {
    public static final String MODID = "cattributes";

    public Cattributes() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModAttributes.register(modEventBus);
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ModGameRules::register));
        ModNetwork.register();

        MinecraftForge.EVENT_BUS.register(new GunEventHandler());
        MinecraftForge.EVENT_BUS.register(new MeleeEventHandler());
        MinecraftForge.EVENT_BUS.register(new LifestealEventHandler());
        MinecraftForge.EVENT_BUS.register(new DirectHealingEventHandler());
        MinecraftForge.EVENT_BUS.register(new ServerLifecycleHandler());
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                CattributesCommands.register(event.getDispatcher(), event.getBuildContext())
        );

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                MinecraftForge.EVENT_BUS.register(new ClientInputHandler())
        );
    }
}
