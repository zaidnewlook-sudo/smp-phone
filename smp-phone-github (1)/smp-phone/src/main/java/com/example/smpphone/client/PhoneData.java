package com.example.smpphone.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

/** What the server last told this client about the phone. */
public record PhoneData(String me, long balance, String notes, String toast,
						List<Message> messages, List<String> online) {

	public record Message(String from, String to, String text) {
	}

	public static PhoneData fromJson(String json) {
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();

		List<Message> messages = new ArrayList<>();
		if (root.has("messages")) {
			for (JsonElement e : root.getAsJsonArray("messages")) {
				JsonObject o = e.getAsJsonObject();
				messages.add(new Message(
						o.get("from").getAsString(),
						o.get("to").getAsString(),
						o.get("text").getAsString()));
			}
		}

		List<String> online = new ArrayList<>();
		if (root.has("online")) {
			for (JsonElement e : root.getAsJsonArray("online")) {
				online.add(e.getAsString());
			}
		}

		return new PhoneData(
				root.get("me").getAsString(),
				root.get("balance").getAsLong(),
				root.get("notes").getAsString(),
				root.get("toast").getAsString(),
				messages,
				online);
	}
}
