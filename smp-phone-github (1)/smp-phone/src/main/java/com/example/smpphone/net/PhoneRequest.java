package com.example.smpphone.net;

import com.example.smpphone.SmpPhone;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client to server: "note", "msg", "pay" or "refresh" with up to two text arguments. */
public record PhoneRequest(String action, String arg1, String arg2) implements CustomPayload {
	public static final CustomPayload.Id<PhoneRequest> ID =
			new CustomPayload.Id<>(Identifier.of(SmpPhone.MOD_ID, "request"));

	public static final PacketCodec<RegistryByteBuf, PhoneRequest> CODEC = PacketCodec.tuple(
			PacketCodecs.STRING, PhoneRequest::action,
			PacketCodecs.STRING, PhoneRequest::arg1,
			PacketCodecs.STRING, PhoneRequest::arg2,
			PhoneRequest::new
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
