package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ライトマンの財布の表示（画面左下）を、コインの絵ではなく「12,345円」の文字にする。
 * 初めてサーバーに入ったときに1回だけ切り替える（あとで本人がライトマンの設定で絵に戻してもそのまま）。
 * ライトマンが入っていなくてもコンパイル・起動できるよう、名前で呼び出す。
 */
@EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
public final class LcWalletText {

    private static final String MARK = "jsn_craft_wallet_text.done";

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn e) {
        Path mark = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve(MARK);
        if (Files.exists(mark)) return;
        try {
            Class<?> cfg = Class.forName("io.github.lightman314.lightmanscurrency.LCConfig");
            Object client = cfg.getField("CLIENT").get(null);
            Field f = client.getClass().getField("walletOverlayType");
            Object option = f.get(client);
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object text = Enum.valueOf((Class) Class.forName(
                    "io.github.lightman314.lightmanscurrency.client.gui.overlay.WalletDisplayOverlay$DisplayType"), "TEXT");
            option.getClass().getMethod("set", Object.class).invoke(option, text);
            Files.createDirectories(mark.getParent());
            Files.writeString(mark, "ライトマンの財布表示を文字（円）にしました。消すと次に入ったときにもう一度切り替えます。\n");
        } catch (ClassNotFoundException ignored) {
            // ライトマンが入っていない
        } catch (Throwable t) {
            JsnCraft.LOGGER.warn("[jsn-Craft] 財布の表示を文字に切り替えられませんでした: {}", t.toString());
        }
    }

    private LcWalletText() {}
}
