package com.example.smpphone.client;

import com.example.smpphone.net.PhoneState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class SmpPhoneClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(PhoneState.ID, (payload, context) ->
				context.client().execute(() ->
						PhoneScreen.receive(context.client(), payload.open(), PhoneData.fromJson(payload.json()))));
	}
}
