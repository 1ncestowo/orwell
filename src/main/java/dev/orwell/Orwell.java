package dev.orwell;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("orwell")
public class Orwell {
    private Config config;
    private Set<String> ops = new HashSet<>();
    private int ticks;
    private long beat, lastBeat;

    public Orwell() {
        NeoForge.EVENT_BUS.addListener(this::started);
        NeoForge.EVENT_BUS.addListener(this::stopped);
        NeoForge.EVENT_BUS.addListener(this::command);
        NeoForge.EVENT_BUS.addListener(this::gameMode);
        NeoForge.EVENT_BUS.addListener(this::tick);
    }

    public static void item(Player player, String source, ItemStack stack) {
        Webhook.add("🎁 " + Webhook.clean(player.getGameProfile().getName()) + " получил через " + source
            + ": " + Webhook.clean(stack.getCount() + " x " + stack.getItem()));
    }

    private void started(ServerStartedEvent event) {
        config = Config.load();
        Webhook.start(config.webhook);
        ops = new HashSet<>(Arrays.asList(event.getServer().getPlayerList().getOpNames()));
        lastBeat = System.currentTimeMillis();
        Webhook.add("🟢 Сервер запущен. Операторы: " + Webhook.clean(String.join(", ", ops)));
        reportMods();
    }

    private void stopped(ServerStoppedEvent event) {
        Webhook.add("🔴 Сервер остановлен штатно");
        Webhook.stop();
    }

    /** Показывает, какие моды добавили или убрали с прошлого запуска. */
    private void reportMods() {
        Set<String> now = new TreeSet<>();
        ModList.get().getMods().forEach(m -> now.add(m.getModId() + " " + m.getVersion()));
        Path file = FMLPaths.CONFIGDIR.get().resolve("orwell-mods.txt");
        try {
            if (Files.exists(file)) {
                Set<String> before = new HashSet<>(Files.readAllLines(file));
                now.stream().filter(m -> !before.contains(m))
                    .forEach(m -> Webhook.add("➕ Новый мод: " + Webhook.clean(m)));
                before.stream().filter(m -> !now.contains(m))
                    .forEach(m -> Webhook.add("➖ Убран мод: " + Webhook.clean(m)));
            }
            Files.write(file, now);
        } catch (IOException e) {
            Webhook.add("⚠️ Не удалось проверить список модов");
        }
    }

    private void command(CommandEvent event) {
        var parse = event.getParseResults();
        String text = parse.getReader().getString();
        if (text.startsWith("/")) text = text.substring(1);
        String root = text.split(" ", 2)[0];
        root = root.substring(root.indexOf(':') + 1);
        if (config == null || !(config.commands.contains("*") || config.commands.contains(root))) return;
        var source = parse.getContext().getSource();
        String result = parse.getReader().canRead() ? " (отклонена: нет прав или ошибка)" : "";
        Webhook.add("⌨️ " + Webhook.clean(source.getTextName()) + ": " + Webhook.clean("/" + text) + result);
    }

    private void gameMode(PlayerEvent.PlayerChangeGameModeEvent event) {
        Webhook.add("🕹️ " + Webhook.clean(event.getEntity().getGameProfile().getName()) + " режим: "
            + event.getCurrentGameMode().getName() + " → " + event.getNewGameMode().getName());
    }

    private void tick(ServerTickEvent.Post event) {
        if (config == null || ++ticks % 100 != 0) return;
        // ловит опку, выданную в обход команды /op
        Set<String> current = new HashSet<>(Arrays.asList(event.getServer().getPlayerList().getOpNames()));
        current.stream().filter(n -> !ops.contains(n))
            .forEach(n -> Webhook.add("👑 Выдана опка: " + Webhook.clean(n)));
        ops.stream().filter(n -> !current.contains(n))
            .forEach(n -> Webhook.add("👑 Снята опка: " + Webhook.clean(n)));
        ops = current;
        if (System.currentTimeMillis() - lastBeat >= config.heartbeatMinutes * 60_000L) {
            lastBeat = System.currentTimeMillis();
            Webhook.add("💓 Orwell жив, сигнал №" + (++beat)
                + ", онлайн: " + event.getServer().getPlayerCount());
        }
    }
}
