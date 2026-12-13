package com.example.smpphone.net;

import com.example.smpphone.SmpPhone;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Server to client: everything the phone screen shows, as JSON. */
public record PhoneState(boolean open, String json) implements CustomPayload {
	public static final CustomPayload.Id<PhoneState> ID =
			new CustomPayload.Id<>(Identifier.of(SmpPhone.MOD_ID, "state"));

	public static final PacketCodec<RegistryByteBuf, PhoneState> CODEC = PacketCodec.tuple(
			PacketCodecs.BOOLEAN, PhoneState::open,
			PacketCodecs.STRING, PhoneState::json,
			PhoneState::new
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
