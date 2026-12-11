package com.serilum.configurablemobpotioneffects.util;

import com.serilum.collective.functions.DataFunctions;
import com.serilum.collective.functions.NumberFunctions;
import com.serilum.collective.functions.StringFunctions;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class Util {
	private static final String dirpath = DataFunctions.getConfigDirectory() + File.separator + "configurablemobpotioneffects";
	private static final File dir = new File(dirpath);
	private static final File permanentfile = new File(dirpath + File.separator + "permanenteffects.txt");
	private static final File damagefile = new File(dirpath + File.separator + "ondamageeffects.txt");
	
	public static HashMap<EntityType<?>, CopyOnWriteArrayList<MobEffectInstance>> mobpermanent = new HashMap<>();
	public static HashMap<EntityType<?>, CopyOnWriteArrayList<MobEffectInstance>> mobdamage = new HashMap<>();
	
	public static String readPermanentEffects() {
		return getEffectsMapText(permanentfile, false);
	}

	public static String readDamageEffects() {
		return getEffectsMapText(damagefile, true);
	}

	public static void writePermanentEffects(MinecraftServer server, String mapText) {
		writeEffectsFile(permanentfile, mapText, false);
	}

	public static void writeDamageEffects(MinecraftServer server, String mapText) {
		writeEffectsFile(damagefile, mapText, true);
	}

	private static String getEffectsMapText(File file, boolean withDuration) {
		String content;
		try {
			content = Files.readString(file.toPath());
		}
		catch (IOException ignored) {
			return "";
		}

		List<String> mapLines = new ArrayList<>();
		for (String line : content.split("\n")) {
			String[] lineSplit = line.strip().split("' : '");
			if (lineSplit.length < 2 || lineSplit[0].length() < 2) {
				continue;
			}

			String effectValues = getEffectValues(getEffectsString(lineSplit[1]), withDuration);
			if (!effectValues.isEmpty()) {
				mapLines.add(lineSplit[0].substring(1).strip() + ";" + effectValues);
			}
		}
		return String.join("\n", mapLines);
	}

	private static String getEffectsString(String lineEnd) {
		String effectsString = lineEnd.strip();
		if (effectsString.endsWith(",")) {
			effectsString = effectsString.substring(0, effectsString.length() - 1).strip();
		}
		if (effectsString.endsWith("'")) {
			effectsString = effectsString.substring(0, effectsString.length() - 1).strip();
		}
		return effectsString;
	}

	private static String getEffectValues(String effectsString, boolean withDuration) {
		List<String> effectValues = new ArrayList<>();
		for (String effectEntry : effectsString.split("\\|")) {
			String effectId = "";
			String level = "";
			String duration = "";
			for (String effectPart : effectEntry.split(",")) {
				if (effectPart.contains("lvl:")) {
					level = effectPart.split(":")[1].strip();
				}
				else if (effectPart.contains("duration:")) {
					duration = effectPart.split(":")[1].strip();
				}
				else {
					effectId = effectPart.strip();
				}
			}

			if (effectId.isEmpty() || !isActiveLevel(level)) {
				continue;
			}

			String effectValue = effectId + "=" + level;
			if (withDuration && !duration.isEmpty()) {
				effectValue += ":" + duration;
			}
			effectValues.add(effectValue);
		}
		return String.join(",", effectValues);
	}

	private static boolean isActiveLevel(String level) {
		if (!NumberFunctions.isNumeric(level)) {
			return false;
		}

		try {
			return Integer.parseInt(level) > 0;
		}
		catch (NumberFormatException ignored) {
			return false;
		}
	}

	private static void writeEffectsFile(File file, String mapText, boolean withDuration) {
		HashMap<String, String> effectValuesByEntity = new HashMap<>();
		for (String mapLine : mapText.split("\\R")) {
			String[] mapLineSplit = mapLine.split(";");
			if (mapLineSplit.length == 2) {
				effectValuesByEntity.put(mapLineSplit[0].strip(), mapLineSplit[1].strip());
			}
		}

		List<String> entityIds = getLivingEntityIds();
		for (String entityId : effectValuesByEntity.keySet()) {
			if (!entityIds.contains(entityId)) {
				entityIds.add(entityId);
			}
		}

		List<String> effectIds = getEffectIds();
		try {
			PrintWriter writer = new PrintWriter(file, StandardCharsets.UTF_8);
			for (String entityId : entityIds) {
				writer.println("'" + entityId + "'" + " : '" + getEffectEntries(effectIds, effectValuesByEntity.get(entityId), withDuration) + "'," + "\n");
			}
			writer.close();

			loadMobConfigFile();
		}
		catch (IOException ignored) { }
	}

	private static String getEffectEntries(List<String> effectIds, String effectValues, boolean withDuration) {
		HashMap<String, String> valuesByEffect = new HashMap<>();
		if (effectValues != null) {
			for (String effectValue : effectValues.split(",")) {
				String[] effectValueSplit = effectValue.strip().split("=");
				if (effectValueSplit.length == 2) {
					valuesByEffect.put(effectValueSplit[0].strip(), effectValueSplit[1].strip());
				}
			}
		}

		List<String> allEffectIds = new ArrayList<>(effectIds);
		for (String effectId : valuesByEffect.keySet()) {
			if (!allEffectIds.contains(effectId)) {
				allEffectIds.add(effectId);
			}
		}

		List<String> effectEntries = new ArrayList<>();
		for (String effectId : allEffectIds) {
			effectEntries.add(getEffectEntry(effectId, valuesByEffect.get(effectId), withDuration));
		}
		return String.join("|", effectEntries);
	}

	private static String getEffectEntry(String effectId, String value, boolean withDuration) {
		if (value == null) {
			if (withDuration) {
				return effectId + ",lvl:0,duration:5";
			}
			return effectId + ",lvl:0";
		}

		String[] valueSplit = value.split(":");
		String effectEntry = effectId + ",lvl:" + valueSplit[0].strip();
		if (withDuration && valueSplit.length == 2) {
			effectEntry += ",duration:" + valueSplit[1].strip();
		}
		return effectEntry;
	}

	private static List<String> getLivingEntityIds() {
		List<String> entityIds = new ArrayList<>();
		for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
			if (!entityType.getCategory().equals(MobCategory.MISC)) {
				entityIds.add(BuiltInRegistries.ENTITY_TYPE.getKey(entityType).toString());
			}
		}
		entityIds.sort(Comparator.comparing(Util::getIdPath));
		return entityIds;
	}

	private static List<String> getEffectIds() {
		List<String> effectIds = new ArrayList<>();
		for (MobEffect mobEffect : BuiltInRegistries.MOB_EFFECT) {
			effectIds.add(BuiltInRegistries.MOB_EFFECT.getKey(mobEffect).toString());
		}
		effectIds.sort(Comparator.comparing(Util::getIdPath));
		return effectIds;
	}

	private static String getIdPath(String id) {
		return id.substring(id.indexOf(':') + 1);
	}

	public static void loadMobConfigFile() throws IOException {
		mobpermanent = new HashMap<>();
		mobdamage = new HashMap<>();
		
		PrintWriter permanentwriter = null;
		PrintWriter damagewriter = null;
		if (!dir.isDirectory() || !permanentfile.isFile() || !damagefile.isFile()) {
			dir.mkdirs();
			
			if (!permanentfile.isFile()) {
				permanentwriter = new PrintWriter(dirpath + File.separator + "permanenteffects.txt", StandardCharsets.UTF_8);
			}
			if (!damagefile.isFile()) {
				damagewriter = new PrintWriter(dirpath + File.separator + "ondamageeffects.txt", StandardCharsets.UTF_8);
			}
		}
		else {
			String permanentcontent = new String(Files.readAllBytes(Paths.get(dirpath + File.separator + "permanenteffects.txt")));
			for (String line : permanentcontent.split("\n")) {
				if (line.trim().endsWith(",")) {
					line = line.trim();
					line = line.substring(0, line.length() - 1).trim();
				}
				
				if (line.length() < 5) {
					continue;
				}
				
				if (!line.contains("' : '")) {
					continue;
				}
				
				String[] linespl = line.split("' : '");
				if (linespl.length < 2) {
					continue;
				}
				
				String entityrl = linespl[0].substring(1).trim();
				String potioneffects = linespl[1].trim();
				potioneffects = potioneffects.substring(0, potioneffects.length() - 1).trim();
				
				Optional<Holder.Reference<EntityType<?>>> entitytypeOptionalReference = BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(entityrl));
				if (entitytypeOptionalReference.isEmpty()) {
					continue;
				}
				
				mobpermanent.put(entitytypeOptionalReference.get().value(), parseEffectString(potioneffects));
			}
			
			String damagecontent = new String(Files.readAllBytes(Paths.get(dirpath + File.separator + "ondamageeffects.txt")));
			for (String line : damagecontent.split("\n")) {
				if (line.trim().endsWith(",")) {
					line = line.trim();
					line = line.substring(0, line.length() - 1).trim();
				}
				
				if (line.length() < 5) {
					continue;
				}
				
				if (!line.contains("' : '")) {
					continue;
				}
				
				String[] linespl = line.split("' : '");
				if (linespl.length < 2) {
					continue;
				}
				
				String entityrl = linespl[0].substring(1).trim();
				String potioneffects = linespl[1].trim();
				potioneffects = potioneffects.substring(0, potioneffects.length() - 1).trim();

				Optional<Holder.Reference<EntityType<?>>> entitytypeOptionalReference = BuiltInRegistries.ENTITY_TYPE.get(Identifier.parse(entityrl));
				if (entitytypeOptionalReference.isEmpty()) {
					continue;
				}
				
				mobdamage.put(entitytypeOptionalReference.get().value(), parseEffectString(potioneffects));
			}
		}
		
		List<String> sortedpotions = new ArrayList<>();
		List<String> sortedentities = new ArrayList<>();
		HashMap<String, MobEffect> phm = new HashMap<>();
		HashMap<String, EntityType<?>> ehm = new HashMap<>();
		
		StringBuilder emptypermanenteffects = new StringBuilder();
		StringBuilder emptydamageeffects = new StringBuilder();
		
		if (permanentwriter != null || damagewriter != null) {
			for (Identifier loc : BuiltInRegistries.MOB_EFFECT.keySet()) {
				Optional<Holder.Reference<MobEffect>> mobEffectOptionalReference = BuiltInRegistries.MOB_EFFECT.get(loc);
				if (mobEffectOptionalReference.isEmpty()) {
					continue;
				}

				String n = loc.toString().toLowerCase();
				if (n.contains(":")) {
					n = n.split(":")[1];
				}
				
				sortedpotions.add(n);
				phm.put(n, mobEffectOptionalReference.get().value());
			}
			for (Identifier loc : BuiltInRegistries.ENTITY_TYPE.keySet()) {
				Optional<Holder.Reference<EntityType<?>>> entitytypeOptionalReference = BuiltInRegistries.ENTITY_TYPE.get(loc);
				if (entitytypeOptionalReference.isEmpty()) {
					continue;
				}

				String n = loc.toString().toLowerCase();
				if (n.contains(":")) {
					n = n.split(":")[1];
				}
				
				sortedentities.add(n);
				ehm.put(n, entitytypeOptionalReference.get().value());
			}
			
			Collections.sort(sortedpotions);
			Collections.sort(sortedentities);
			
			for (String effectstring : sortedpotions) {
				MobEffect effect = phm.get(effectstring);
				
				if (!emptypermanenteffects.toString().isEmpty()) {
					emptypermanenteffects.append("|");
				}
				if (!emptydamageeffects.toString().isEmpty()) {
					emptydamageeffects.append("|");
				}
				
				Identifier rl = BuiltInRegistries.MOB_EFFECT.getKey(effect);
				
				emptypermanenteffects.append(rl.toString()).append(",lvl:0");
				emptydamageeffects.append(rl).append(",lvl:0,duration:5");
			}
		}
		
		boolean rerun = false;
		if (permanentwriter != null) {
			for (String entitytypestring : sortedentities) {
				EntityType<?> entitytype = ehm.get(entitytypestring);
				
				MobCategory classification = entitytype.getCategory();
				if (!classification.equals(MobCategory.MISC)) {
					Identifier rl = BuiltInRegistries.ENTITY_TYPE.getKey(entitytype);
					permanentwriter.println("'" + rl + "'" + " : '" + emptypermanenteffects + "'," + "\n");
					
					mobpermanent.put(entitytype, new CopyOnWriteArrayList<>());
				}
			}
			
			permanentwriter.close();
			rerun = true;
		}
		
		if (damagewriter != null) {
			for (String entitytypestring : sortedentities) {
				EntityType<?> entitytype = ehm.get(entitytypestring);
				
				MobCategory classification = entitytype.getCategory();
				if (!classification.equals(MobCategory.MISC)) {
					Identifier rl = BuiltInRegistries.ENTITY_TYPE.getKey(entitytype);
					damagewriter.println("'" + rl + "'" + " : '" + emptydamageeffects + "'," + "\n");
					
					mobdamage.put(entitytype, new CopyOnWriteArrayList<>());
				}
			}
			
			damagewriter.close();
			rerun = true;
		}

		if (rerun) {
			loadMobConfigFile();
		}
	}
	
	private static CopyOnWriteArrayList<MobEffectInstance> parseEffectString(String effectstring) {
		CopyOnWriteArrayList<MobEffectInstance> effectinstances = new CopyOnWriteArrayList<>();
		
		for (String effectpair : effectstring.split(StringFunctions.escapeSpecialRegexChars("|"))) {
			String[] epspl = effectpair.split(",");
			if (epspl.length < 2) {
				continue;
			}
			
			String effectrlstring = "";
			String lvlstring = "";
			String durationstring = "";
			for (String ep : epspl) {
				if (ep.contains("lvl:")) {
					lvlstring = ep.split(":")[1].trim();
				}
				else if (ep.contains("duration:")) {
					durationstring = ep.split(":")[1].trim();
				}
				else {
					effectrlstring = ep.trim();
				}
			}
			
			if (effectrlstring.isEmpty() || lvlstring.isEmpty()) {
				continue;
			}
			
			if (durationstring.isEmpty()) {
				durationstring = "0";
			}
			
			Optional<Holder.Reference<MobEffect>> mobEffectOptionalReference = BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(effectrlstring));
			if (mobEffectOptionalReference.isEmpty()) {
				continue;
			}
			
			if (!NumberFunctions.isNumeric(lvlstring) || !NumberFunctions.isNumeric(durationstring)) {
				continue;
			}
			
			int level;
			int duration;
			try {
				level = Integer.parseInt(lvlstring);
				duration = Integer.parseInt(durationstring);
			}
			catch (NumberFormatException ex) {
				continue;
			}
			
			if (level == 0) {
				continue;
			}
			
			if (duration == 0) {
				duration = 100000000;
			}
			
			MobEffectInstance instance = new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(mobEffectOptionalReference.get().value()), duration*20, level-1, true, true);
			effectinstances.add(instance);
		}
		
		return effectinstances;
	}
}
