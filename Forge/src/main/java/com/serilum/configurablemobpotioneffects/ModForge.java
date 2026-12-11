package com.serilum.configurablemobpotioneffects;

import com.serilum.collective.check.RegisterMod;
import com.serilum.collective.check.ShouldLoadCheck;
import com.serilum.configurablemobpotioneffects.data.Constants;
import com.serilum.configurablemobpotioneffects.forge.events.ForgeMobEffectsEvent;
import com.serilum.configurablemobpotioneffects.util.Reference;
import com.serilum.configurablemobpotioneffects.util.Util;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Reference.MOD_ID)
public class ModForge {
	
	public ModForge(FMLJavaModLoadingContext modLoadingContext) {
		if (!ShouldLoadCheck.shouldLoad(Reference.MOD_ID)) {
			return;
		}

		BusGroup busGroup = modLoadingContext.getModBusGroup();
		FMLLoadCompleteEvent.getBus(busGroup).addListener(this::loadComplete);

		setGlobalConstants();
		ModCommon.init();

		RegisterMod.register(Reference.NAME, Reference.MOD_ID, Reference.VERSION, Reference.ACCEPTED_VERSIONS);
	}

	private void loadComplete(final FMLLoadCompleteEvent event) {
		try {
			Util.loadMobConfigFile();
		} catch (Exception ex) {
			Constants.logger.warn("[" + Reference.NAME + "] Error loading the entity config file. The mod has been disabled.");
			return;
		}

		ForgeMobEffectsEvent.registerEventsInBus();
	}

	private static void setGlobalConstants() {

	}
}