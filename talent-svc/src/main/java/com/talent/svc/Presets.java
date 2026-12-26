package com.talent.svc;

import de.maxhenkel.voicechat.VoicechatClient;
import de.maxhenkel.voicechat.voice.client.ClientManager;
import de.maxhenkel.voicechat.voice.client.ClientPlayerStateManager;

/** Saved sound setups: voice volume, mute, deafen, icons and the talking list. */
final class Presets {
    static final String[] NAMES = {"Streaming", "PvP", "Chill"};

    static boolean exists(int i) {
        return Settings.data.containsKey("preset." + i + ".volume");
    }

    static void save(int i) {
        ClientPlayerStateManager state = ClientManager.getPlayerStateManager();
        String key = "preset." + i + ".";
        Settings.data.setProperty(key + "volume", String.valueOf(VoicechatClient.CLIENT_CONFIG.voiceChatVolume.get()));
        Settings.data.setProperty(key + "muted", String.valueOf(state.isMuted()));
        Settings.data.setProperty(key + "deaf", String.valueOf(state.isDisabled()));
        Settings.data.setProperty(key + "hide", String.valueOf(VoicechatClient.CLIENT_CONFIG.hideIcons.get()));
        Settings.data.setProperty(key + "overlay", String.valueOf(Settings.flag("overlay.on", true)));
        Settings.save();
    }

    static void load(int i) {
        if (!exists(i)) return;
        ClientPlayerStateManager state = ClientManager.getPlayerStateManager();
        String key = "preset." + i + ".";
        VoicechatClient.CLIENT_CONFIG.voiceChatVolume.set(Settings.number(key + "volume", 1.0)).save();
        VoicechatClient.CLIENT_CONFIG.hideIcons.set(Settings.flag(key + "hide", false)).save();
        if (!state.isForceMuted()) state.setMuted(Settings.flag(key + "muted", false));
        if (state.canEnable() && !state.isForceDisabled()) state.setDisabled(Settings.flag(key + "deaf", false));
        Settings.set("overlay.on", Settings.flag(key + "overlay", true));
    }
}
