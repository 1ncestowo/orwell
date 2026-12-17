package dev.orwell;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import net.neoforged.fml.loading.FMLPaths;

final class Config {
    private static final String DEFAULT = """
        webhook=
        heartbeat_minutes=15
        commands=op,deop,tp,teleport,give,gamemode,defaultgamemode,item,loot,clear,summon,kill,effect,enchant,experience,xp,setblock,fill,clone,place,data,attribute,gamerule,difficulty,time,weather,execute,function,whitelist,ban,ban-ip,pardon,pardon-ip,kick,stop,reload,save-off,advancement,recipe,spreadplayers,ride,damage,datapack
        """;

    String webhook = "";
    int heartbeatMinutes = 15;
    Set<String> commands = Set.of("*");

    static Config load() {
        Config c = new Config();
        Path file = FMLPaths.CONFIGDIR.get().resolve("orwell.properties");
        try {
            if (!Files.exists(file)) Files.writeString(file, DEFAULT);
            var p = new Properties();
            try (var in = Files.newBufferedReader(file)) {
                p.load(in);
            }
            c.webhook = p.getProperty("webhook", "").trim();
            c.heartbeatMinutes = Math.max(1, Integer.parseInt(p.getProperty("heartbeat_minutes", "15").trim()));
            c.commands = Set.of(p.getProperty("commands", "*").trim().split("\\s*,\\s*"));
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("[Orwell] ошибка конфига: " + e);
        }
        return c;
    }
}
