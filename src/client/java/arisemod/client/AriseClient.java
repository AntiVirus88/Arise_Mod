package arisemod.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import arisemod.client.gui.ExtractionHud;
import arisemod.client.keybind.AriseKeys;
import arisemod.client.render.AwakeningAnimator;
import arisemod.network.AriseNetwork;

public class AriseClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		AriseKeys.register();
		ExtractionHud.register();
		AwakeningAnimator.register();

		ClientPlayNetworking.registerGlobalReceiver(AriseNetwork.SyncPayload.TYPE, (payload, context) -> {
			ClientState.shadows = payload.shadows();
			ClientState.rituals = payload.rituals();
		});
		ClientPlayNetworking.registerGlobalReceiver(AriseNetwork.ResultPayload.TYPE,
				(payload, context) -> ClientState.setResult(payload));
		ClientPlayNetworking.registerGlobalReceiver(AriseNetwork.AwakeningPayload.TYPE,
				(payload, context) -> AwakeningAnimator.start(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
			client.execute(() -> {
				AwakeningAnimator.clear();
				ClientState.clear();
			});
		});
	}
}
