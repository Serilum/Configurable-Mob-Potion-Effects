package com.serilum.configurablemobpotioneffects;

import com.natamus.collective.config.DuskConfigCustomFile;
import com.serilum.configurablemobpotioneffects.util.Reference;
import com.serilum.configurablemobpotioneffects.util.Util;

public class ModCommon {

	public static void init() {
		load();
	}

	private static void load() {
		DuskConfigCustomFile.addIdMap(Reference.MOD_ID, "permanenteffects.txt", "Permanent Effects", "The effects each mob always has, with their level.", "entity_type", "", "mob_effect", "", "levelduration", Util::readPermanentEffects, Util::writePermanentEffects);
		DuskConfigCustomFile.addIdMap(Reference.MOD_ID, "ondamageeffects.txt", "On Damage Effects", "The effects a mob gives to whatever it damages, with their level and duration in seconds.", "entity_type", "", "mob_effect", "", "levelduration", Util::readDamageEffects, Util::writeDamageEffects);
	}
}
