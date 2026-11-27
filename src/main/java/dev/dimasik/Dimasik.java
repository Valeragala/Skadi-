package dev.dimasik;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.render.CameraTransformUtils;
import net.fabricmc.api.ClientModInitializer;

public class Dimasik implements ClientModInitializer {
	public void onInitializeClient() {
		CameraTransformUtils.m_5501();
		new DimasikClient();
		

	}
}