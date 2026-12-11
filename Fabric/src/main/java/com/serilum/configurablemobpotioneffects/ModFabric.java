package com.serilum.configurablemobpotioneffects;

import com.serilum.collective.check.RegisterMod;
import com.serilum.collective.check.ShouldLoadCheck;
import com.serilum.collective.fabric.callbacks.CollectiveEntityEvents;
import com.serilum.configurablemobpotioneffects.cmd.CommandCmpe;
import com.serilum.configurablemobpotioneffects.data.Constants;
import com.serilum.configurablemobpotioneffects.events.MobEffectsEvent;
import com.serilum.configurablemobpotioneffects.util.Reference;
import com.serilum.configurablemobpotioneffects.util.Util;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public class ModFabric implements ModInitializer {
	
	@Override
	public void onInitialize() {
		if (!ShouldLoadCheck.shouldLoad(Reference.MOD_ID)) {
			return;
		}

		setGlobalConstants();
		ModCommon.init();

		loadEvents();

		RegisterMod.register(Reference.NAME, Reference.MOD_ID, Reference.VERSION, Reference.ACCEPTED_VERSIONS);
	}

	private void loadEvents() {
		try {
			Util.loadMobConfigFile();
		} catch (Exception ex) {
			Constants.logger.warn("[" + Reference.NAME + "] Error loading the entity config file. The mod has been disabled.");
			return;
		}

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			CommandCmpe.register(dispatcher);
		});

		ServerEntityEvents.ENTITY_LOAD.register((Entity entity, ServerLevel world) -> {
			MobEffectsEvent.onEntityJoin(world, entity);
		});

		CollectiveEntityEvents.ON_LIVING_ATTACK.register((Level world, Entity entity, DamageSource damageSource, float damageAmount) -> {
			MobEffectsEvent.onEntityDamage(world, entity, damageSource, damageAmount);
			return true;
		});
	}

	private static void setGlobalConstants() {

	}
}
