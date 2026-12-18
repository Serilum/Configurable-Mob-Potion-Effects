package com.serilum.configurablemobpotioneffects.neoforge.events;

import com.serilum.configurablemobpotioneffects.cmd.CommandCmpe;
import com.serilum.configurablemobpotioneffects.events.MobEffectsEvent;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public class NeoForgeMobEffectsEvent {
	@SubscribeEvent
	public static void registerCommands(RegisterCommandsEvent e) {
		CommandCmpe.register(e.getDispatcher());
	}

	@SubscribeEvent
	public static void onEntityJoin(EntityJoinLevelEvent e) {
		MobEffectsEvent.onEntityJoin(e.getLevel(), e.getEntity());
	}
	
	@SubscribeEvent
	public static void onEntityDamage(LivingDamageEvent.Post e) {
		LivingEntity livingEntity = e.getEntity();
		float damageBeforeAbsorption = e.getNewDamage() + e.getReduction(DamageContainer.Reduction.ABSORPTION);
		MobEffectsEvent.onEntityDamage(livingEntity.level(), livingEntity, e.getSource(), damageBeforeAbsorption);
	}
}
