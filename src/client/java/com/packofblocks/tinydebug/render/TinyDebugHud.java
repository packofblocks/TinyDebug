package com.packofblocks.tinydebug.render;

import com.packofblocks.tinydebug.TinyDebugClient;
import com.packofblocks.tinydebug.config.TinyDebugConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TinyDebugHud {
    private static final int PADDING_X = 5;
    private static final int PADDING_Y = 4;
    private static final int LINE_HEIGHT = 10;
    private static final int LABEL_COLUMN_WIDTH = 82;

    private TinyDebugHud() {
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker tickCounter) {
        TinyDebugConfig config = TinyDebugClient.CONFIG;
        if (config == null || !config.enabled) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.options.hideGui) {
            return;
        }

        try {
            if (config.compactSingleLine && !TinyDebugClient.isExpandedHeld()) {
                renderCompact(graphics, client, config);
            } else {
                renderPanel(graphics, client, config);
            }
        } catch (Exception ignored) {
            // HUD rendering should never be allowed to crash the client.
        }
    }

    private static void renderCompact(GuiGraphicsExtractor graphics, Minecraft client, TinyDebugConfig config) {
        String text = buildCompactText(client, config);
        if (text.isBlank()) {
            return;
        }

        Font font = client.font;
        int x = config.x;
        int y = config.y;
        int width = font.width(text) + PADDING_X * 2;
        int height = LINE_HEIGHT + PADDING_Y * 2;

        drawBox(graphics, config, x, y, width, height);
        graphics.text(font, text, x + PADDING_X, y + PADDING_Y, config.textColor, config.shadow);
    }

    private static void renderPanel(GuiGraphicsExtractor graphics, Minecraft client, TinyDebugConfig config) {
        List<Line> lines = buildLines(client, config);
        if (lines.isEmpty()) {
            return;
        }

        Font font = client.font;
        int width = 0;

        for (Line line : lines) {
            int lineWidth;
            if (config.showLabels) {
                lineWidth = LABEL_COLUMN_WIDTH + font.width(line.value());
            } else {
                lineWidth = font.width(line.value());
            }
            width = Math.max(width, lineWidth);
        }

        width += PADDING_X * 2;
        int height = lines.size() * LINE_HEIGHT + PADDING_Y * 2;
        int x = config.x;
        int y = config.y;

        drawBox(graphics, config, x, y, width, height);

        int textY = y + PADDING_Y;
        for (Line line : lines) {
            if (config.showLabels) {
                graphics.text(font, line.label(), x + PADDING_X, textY, config.labelColor, config.shadow);
                graphics.text(font, line.value(), x + PADDING_X + LABEL_COLUMN_WIDTH, textY, config.textColor, config.shadow);
            } else {
                graphics.text(font, line.value(), x + PADDING_X, textY, config.textColor, config.shadow);
            }
            textY += LINE_HEIGHT;
        }
    }

    private static void drawBox(GuiGraphicsExtractor graphics, TinyDebugConfig config, int x, int y, int width, int height) {
        if (!config.showBackground) {
            return;
        }

        graphics.fill(x, y, x + width, y + height, config.backgroundColor);
        graphics.outline(x, y, width, height, config.borderColor);
    }

    private static String buildCompactText(Minecraft client, TinyDebugConfig config) {
        LocalPlayer player = client.player;
        if (player == null) {
            return "";
        }

        List<String> parts = new ArrayList<>();
        TinyDebugConfig.Modules modules = config.modules;

        if (modules.coordinates) {
            BlockPos pos = player.blockPosition();
            parts.add(pos.getX() + " " + pos.getY() + " " + pos.getZ());
        }

        if (modules.facing) {
            parts.add(formatDirection(player.getDirection().getName()));
        }

        if (modules.biome) {
            parts.add(getBiomeName(client));
        }

        if (modules.fps) {
            parts.add(client.getFps() + " FPS");
        }

        return String.join(" | ", parts);
    }

    private static List<Line> buildLines(Minecraft client, TinyDebugConfig config) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            return List.of();
        }

        boolean expanded = TinyDebugClient.isExpandedHeld();
        TinyDebugConfig.Modules modules = config.modules;
        List<Line> lines = new ArrayList<>();
        BlockPos pos = player.blockPosition();

        if (modules.coordinates || expanded) {
            lines.add(new Line("XYZ", pos.getX() + ", " + pos.getY() + ", " + pos.getZ()));
        }

        if (modules.facing || expanded) {
            lines.add(new Line("Facing", formatDirection(player.getDirection().getName())));
        }

        if (modules.biome || expanded) {
            lines.add(new Line("Biome", getBiomeName(client)));
        }

        if (modules.chunk || expanded) {
            ChunkPos chunk = new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4);
            lines.add(new Line("Chunk", chunk.x() + ", " + chunk.z() + " | Local " + Math.floorMod(pos.getX(), 16) + ", " + Math.floorMod(pos.getZ(), 16)));
        }

        if (modules.fps || expanded) {
            lines.add(new Line("FPS", String.valueOf(client.getFps())));
        }

        if (modules.memory || expanded) {
            lines.add(new Line("Memory", getMemoryText()));
        }

        if (modules.day || expanded) {
            long day = client.level.getGameTime() / 24000L + 1L;
            lines.add(new Line("Day", String.valueOf(day)));
        }

        TargetInfo target = getTargetInfo(client);

        if ((modules.targetBlock || expanded) && target != null) {
            lines.add(new Line("Target", target.blockName()));
        }

        if ((modules.targetPosition || expanded) && target != null) {
            BlockPos targetPos = target.pos();
            lines.add(new Line("Target Pos", targetPos.getX() + ", " + targetPos.getY() + ", " + targetPos.getZ()));
        }

        if (modules.light || modules.spawnWarning || expanded) {
            int sky = client.level.getBrightness(LightLayer.SKY, pos);
            int block = client.level.getBrightness(LightLayer.BLOCK, pos);

            if (modules.light || expanded) {
                lines.add(new Line("Light", "Sky " + sky + ", Block " + block));
            }

            if (modules.spawnWarning || expanded) {
                lines.add(new Line("Hostile Spawn", block == 0 ? "Possible" : "No"));
            }
        }

        if (modules.portalConversion || expanded) {
            String conversion = getPortalConversion(client, pos);
            if (!conversion.isBlank()) {
                lines.add(new Line("Portal Link", conversion));
            }
        }

        if ((modules.lastDeath || expanded) && config.hasLastDeath) {
            lines.add(new Line("Last Death", config.lastDeathX + ", " + config.lastDeathY + ", " + config.lastDeathZ));
        }

        return lines;
    }

    private static String getBiomeName(Minecraft client) {
        if (client.level == null || client.player == null) {
            return "Unknown";
        }

        return client.level.getBiome(client.player.blockPosition())
                .unwrapKey()
                .map(key -> prettifyIdentifierText(key.toString()))
                .orElse("Unknown");
    }

    private static TargetInfo getTargetInfo(Minecraft client) {
        if (client.level == null || client.hitResult == null || client.hitResult.getType() != HitResult.Type.BLOCK) {
            return null;
        }

        BlockHitResult blockHit = (BlockHitResult) client.hitResult;
        BlockPos targetPos = blockHit.getBlockPos();
        BlockState state = client.level.getBlockState(targetPos);
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String blockName = blockId == null ? "unknown" : prettifyId(blockId);

        return new TargetInfo(targetPos, blockName);
    }

    private static String getPortalConversion(Minecraft client, BlockPos pos) {
        if (client.level == null) {
            return "";
        }

        if (client.level.dimension() == Level.NETHER) {
            return (pos.getX() * 8) + ", " + pos.getY() + ", " + (pos.getZ() * 8) + " Overworld";
        }

        if (client.level.dimension() == Level.OVERWORLD) {
            return floorDivByEight(pos.getX()) + ", " + pos.getY() + ", " + floorDivByEight(pos.getZ()) + " Nether";
        }

        return "";
    }

    private static int floorDivByEight(int value) {
        return (int) Math.floor(value / 8.0D);
    }

    private static String getMemoryText() {
        Runtime runtime = Runtime.getRuntime();
        long used = runtime.totalMemory() - runtime.freeMemory();
        long max = runtime.maxMemory();
        return toMiB(used) + " / " + toMiB(max) + " MB";
    }

    private static long toMiB(long bytes) {
        return bytes / 1024L / 1024L;
    }

    private static String prettifyId(Identifier id) {
        return prettifyPath(id.getPath());
    }

    private static String prettifyIdentifierText(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Unknown";
        }

        String cleaned = raw.trim();

        int colon = cleaned.lastIndexOf(':');
        if (colon >= 0 && colon + 1 < cleaned.length()) {
            cleaned = cleaned.substring(colon + 1);
        }

        int slash = cleaned.lastIndexOf('/');
        if (slash >= 0 && slash + 1 < cleaned.length()) {
            cleaned = cleaned.substring(slash + 1);
        }

        cleaned = cleaned.replace("]", "").replace("}", "").trim();
        return prettifyPath(cleaned);
    }

    private static String prettifyPath(String path) {
        String[] pieces = path.split("_");
        StringBuilder builder = new StringBuilder();

        for (String piece : pieces) {
            if (piece.isBlank()) {
                continue;
            }

            if (!builder.isEmpty()) {
                builder.append(' ');
            }

            builder.append(piece.substring(0, 1).toUpperCase(Locale.ROOT));
            if (piece.length() > 1) {
                builder.append(piece.substring(1));
            }
        }

        return builder.isEmpty() ? path : builder.toString();
    }

    private static String formatDirection(String direction) {
        if (direction == null || direction.isBlank()) {
            return "Unknown";
        }

        return direction.substring(0, 1).toUpperCase(Locale.ROOT) + direction.substring(1).toLowerCase(Locale.ROOT);
    }

    private record Line(String label, String value) {
    }

    private record TargetInfo(BlockPos pos, String blockName) {
    }
}
