package com.example.smpphone;

import com.example.smpphone.net.PhoneRequest;
import com.example.smpphone.net.PhoneState;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Server side: balances, notes and messages, saved to smpphone.json in the world folder. */
public final class PhoneServer {
	public static final long START_BALANCE = 100;
	private static final int MAX_NOTE = 600;
	private static final int MAX_MESSAGE = 120;
	private static final int MAX_STORED_MESSAGES = 2000;
	private static final int MESSAGES_SHOWN = 25;
	private static final long MAX_PAYMENT = 1_000_000;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static MinecraftServer server;
	private static Path file;
	private static Data data = new Data();

	private PhoneServer() {
	}

	private static class Msg {
		String from;
		String to;
		String text;
		long time;
	}

	private static class Data {
		Map<String, Long> balances = new HashMap<>();   // player uuid -> money
		Map<String, String> notes = new HashMap<>();    // player uuid -> notes
		Map<String, String> names = new HashMap<>();    // lowercase name -> player uuid
		List<Msg> messages = new ArrayList<>();
	}

	// ---------------------------------------------------------------- saving

	public static void load(MinecraftServer s) {
		server = s;
		file = s.getSavePath(WorldSavePath.ROOT).resolve("smpphone.json");
		data = new Data();
		if (Files.exists(file)) {
			try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				Data loaded = GSON.fromJson(reader, Data.class);
				if (loaded != null) {
					if (loaded.balances == null) loaded.balances = new HashMap<>();
					if (loaded.notes == null) loaded.notes = new HashMap<>();
					if (loaded.names == null) loaded.names = new HashMap<>();
					if (loaded.messages == null) loaded.messages = new ArrayList<>();
					data = loaded;
				}
			} catch (Exception e) {
				SmpPhone.LOGGER.error("Could not read {}", file, e);
			}
		}
	}

	public static void save() {
		if (file == null) return;
		try {
			Files.writeString(file, GSON.toJson(data), StandardCharsets.UTF_8);
		} catch (IOException e) {
			SmpPhone.LOGGER.error("Could not write {}", file, e);
		}
	}

	// ---------------------------------------------------------------- events

	public static void onJoin(ServerPlayerEntity player) {
		data.names.put(nameOf(player).toLowerCase(Locale.ROOT), player.getUuidAsString());
		balance(player.getUuidAsString());
		save();
	}

	public static void handle(ServerPlayerEntity player, PhoneRequest request) {
		String toast = "";
		switch (request.action()) {
			case "note" -> toast = saveNote(player, request.arg1());
			case "msg" -> toast = sendMessage(player, request.arg1(), request.arg2());
			case "pay" -> toast = pay(player, request.arg1(), request.arg2());
			default -> {
			}
		}
		sendState(player, false, toast);
	}

	// ---------------------------------------------------------------- actions

	private static String saveNote(ServerPlayerEntity player, String text) {
		if (text.length() > MAX_NOTE) text = text.substring(0, MAX_NOTE);
		data.notes.put(player.getUuidAsString(), text);
		save();
		return "Notes saved";
	}

	private static String sendMessage(ServerPlayerEntity player, String toName, String text) {
		toName = toName.trim();
		text = text.trim();
		if (toName.isEmpty()) return "Who is it for?";
		if (text.isEmpty()) return "Message is empty";
		if (text.length() > MAX_MESSAGE) text = text.substring(0, MAX_MESSAGE);

		String uuid = data.names.get(toName.toLowerCase(Locale.ROOT));
		if (uuid == null) return "Nobody called " + toName + " has joined";

		String from = nameOf(player);
		Msg msg = new Msg();
		msg.from = from;
		msg.to = toName;
		msg.text = text;
		msg.time = System.currentTimeMillis();
		data.messages.add(msg);
		while (data.messages.size() > MAX_STORED_MESSAGES) data.messages.remove(0);
		save();

		ServerPlayerEntity target = onlinePlayer(uuid);
		if (target != null && target != player) {
			target.sendMessage(Text.literal("New message from " + from), true);
			sendState(target, false, "New message from " + from);
		}
		return "Sent to " + toName;
	}

	private static String pay(ServerPlayerEntity player, String toName, String amountText) {
		toName = toName.trim();
		if (toName.isEmpty()) return "Who are you paying?";

		long amount;
		try {
			amount = Long.parseLong(amountText.trim());
		} catch (NumberFormatException e) {
			return "Enter an amount";
		}
		if (amount < 1) return "Amount must be at least 1";
		if (amount > MAX_PAYMENT) return "Max payment is " + MAX_PAYMENT;

		String toUuid = data.names.get(toName.toLowerCase(Locale.ROOT));
		if (toUuid == null) return "Nobody called " + toName + " has joined";
		String fromUuid = player.getUuidAsString();
		if (toUuid.equals(fromUuid)) return "You can't pay yourself";
		if (balance(fromUuid) < amount) return "Not enough money";

		data.balances.put(fromUuid, balance(fromUuid) - amount);
		data.balances.put(toUuid, balance(toUuid) + amount);
		save();

		ServerPlayerEntity target = onlinePlayer(toUuid);
		if (target != null) {
			String note = nameOf(player) + " sent you $" + amount;
			target.sendMessage(Text.literal(note), true);
			sendState(target, false, note);
		}
		return "Sent $" + amount + " to " + toName;
	}

	// ---------------------------------------------------------------- state

	public static void sendState(ServerPlayerEntity player, boolean open, String toast) {
		String name = nameOf(player);
		String uuid = player.getUuidAsString();
		data.names.put(name.toLowerCase(Locale.ROOT), uuid);

		JsonObject root = new JsonObject();
		root.addProperty("me", name);
		root.addProperty("balance", balance(uuid));
		root.addProperty("notes", data.notes.getOrDefault(uuid, ""));
		root.addProperty("toast", toast);

		List<Msg> mine = new ArrayList<>();
		for (Msg m : data.messages) {
			if (m.from.equalsIgnoreCase(name) || m.to.equalsIgnoreCase(name)) mine.add(m);
		}
		JsonArray messages = new JsonArray();
		for (Msg m : mine.subList(Math.max(0, mine.size() - MESSAGES_SHOWN), mine.size())) {
			JsonObject o = new JsonObject();
			o.addProperty("from", m.from);
			o.addProperty("to", m.to);
			o.addProperty("text", m.text);
			messages.add(o);
		}
		root.add("messages", messages);

		JsonArray online = new JsonArray();
		if (server != null) {
			for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
				online.add(nameOf(p));
			}
		}
		root.add("online", online);

		ServerPlayNetworking.send(player, new PhoneState(open, GSON.toJson(root)));
	}

	// ---------------------------------------------------------------- helpers

	private static long balance(String uuid) {
		return data.balances.computeIfAbsent(uuid, k -> START_BALANCE);
	}

	private static String nameOf(ServerPlayerEntity player) {
		return player.getName().getString();
	}

	private static ServerPlayerEntity onlinePlayer(String uuid) {
		if (server == null) return null;
		try {
			return server.getPlayerManager().getPlayer(UUID.fromString(uuid));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
