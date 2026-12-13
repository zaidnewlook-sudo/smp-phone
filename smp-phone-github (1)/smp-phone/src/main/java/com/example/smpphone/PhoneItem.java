package com.example.smpphone;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class PhoneItem extends Item {
	public PhoneItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		if (!world.isClient() && user instanceof ServerPlayerEntity player) {
			// The server answers with the phone's data and the client opens the screen.
			PhoneServer.sendState(player, true, "");
		}
		return ActionResult.SUCCESS;
	}
}
