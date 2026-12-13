package com.example.smpphone;

import com.example.smpphone.net.PhoneRequest;
import com.example.smpphone.net.PhoneState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SmpPhone implements ModInitializer {
	public static final String MOD_ID = "smpphone";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Item PHONE;

	@Override
	public void onInitialize() {
		// Item
		Identifier id = Identifier.of(MOD_ID, "phone");
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id);
		PHONE = Registry.register(
				Registries.ITEM,
				key,
				new PhoneItem(new Item.Settings().registryKey(key).maxCount(1))
		);
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(PHONE));

		// Networking
		PayloadTypeRegistry.playC2S().register(PhoneRequest.ID, PhoneRequest.CODEC);
		PayloadTypeRegistry.playS2C().register(PhoneState.ID, PhoneState.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PhoneRequest.ID,
				(payload, context) -> PhoneServer.handle(context.player(), payload));

		// Saved data
		ServerLifecycleEvents.SERVER_STARTED.register(PhoneServer::load);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> PhoneServer.save());
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> PhoneServer.onJoin(handler.player));

		LOGGER.info("SMP Phone loaded");
	}
}
