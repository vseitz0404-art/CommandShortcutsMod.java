package com.example.commandshortcuts;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

public class CommandShortcutsMod implements ModInitializer {

    // Kurzformen -> echter Gamemode
    private static final Map<String, String> MODES = Map.ofEntries(
            Map.entry("s", "survival"), Map.entry("0", "survival"), Map.entry("survival", "survival"),
            Map.entry("c", "creative"), Map.entry("1", "creative"), Map.entry("creative", "creative"),
            Map.entry("a", "adventure"), Map.entry("2", "adventure"), Map.entry("adventure", "adventure"),
            Map.entry("sp", "spectator"), Map.entry("3", "spectator"), Map.entry("spectator", "spectator")
    );

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {

            // ---------- 1) /gm und /g  (z. B. /gm c  oder /g 1 Steve) ----------
            for (String name : List.of("gm", "g")) {
                dispatcher.register(buildGamemodeAlias(name));
            }

            // ---------- 2) /summon <mob> <pos> <anzahl> ----------
            CommandNode<CommandSourceStack> summon = dispatcher.getRoot().getChild("summon");
            if (summon != null) {
                CommandNode<CommandSourceStack> entity = summon.getChild("entity");
                CommandNode<CommandSourceStack> pos = entity == null ? null : entity.getChild("pos");
                if (pos != null) {
                    pos.addChild(
                            Commands.argument("anzahl", IntegerArgumentType.integer(1, 200))
                                    .executes(ctx -> {
                                        int count = IntegerArgumentType.getInteger(ctx, "anzahl");
                                        String input = ctx.getInput();
                                        if (input.startsWith("/")) input = input.substring(1);

                                        // Anzahl am Ende abschneiden -> normaler /summon-Befehl
                                        String base = input.substring(0, input.lastIndexOf(' ')).trim();

                                        CommandSourceStack source = ctx.getSource();
                                        for (int i = 0; i < count; i++) {
                                            source.getServer().getCommands().performPrefixedCommand(source, base);
                                        }
                                        return count;
                                    })
                                    .build()
                    );
                }
            }
        });
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildGamemodeAlias(String name) {
        return Commands.literal(name)
                .then(Commands.argument("modus", StringArgumentType.word())
                        .suggests((ctx, builder) ->
                                SharedSuggestionProvider.suggest(List.of("s", "c", "a", "sp", "0", "1", "2", "3"), builder))
                        .executes(ctx -> runGamemode(ctx.getSource(),
                                StringArgumentType.getString(ctx, "modus"), null))
                        .then(Commands.argument("ziel", StringArgumentType.greedyString())
                                .executes(ctx -> runGamemode(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "modus"),
                                        StringArgumentType.getString(ctx, "ziel")))));
    }

    private static int runGamemode(CommandSourceStack source, String modus, String ziel) {
        String mode = MODES.get(modus.toLowerCase());
        if (mode == null) {
            source.sendFailure(Component.literal("Unbekannter Modus: " + modus + " (s, c, a, sp oder 0-3)"));
            return 0;
        }
        String cmd = "gamemode " + mode + (ziel == null ? "" : " " + ziel);
        source.getServer().getCommands().performPrefixedCommand(source, cmd);
        return 1;
    }
}
