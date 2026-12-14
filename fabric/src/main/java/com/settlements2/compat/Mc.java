package com.settlements2.compat;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The calls that differ between the Minecraft versions Settlements 2 is built for (one jar each, see
 * stonecutter.properties.toml), in one place. Roads and Guards use them too.
 */
public final class Mc {
   private Mc() {
   }

   /** The saplings tag (26.2 has no constant for it). */
   public static final net.minecraft.tags.TagKey<Block> SAPLINGS = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
      net.minecraft.resources.Identifier.withDefaultNamespace("saplings"));

   /** The permission the /s2 commands need (game masters, level 2). */
   public static PermissionCheck gamemasters() {
      //? if >=26.4 {
      /*return net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS;
      *///?} else {
      return net.minecraft.commands.Commands.LEVEL_GAMEMASTERS;
      //?}
   }

   public static CompletableFuture<Suggestions> suggest(Iterable<String> words, SuggestionsBuilder builder) {
      //? if >=26.4 {
      /*return net.minecraft.commands.suggestions.SuggestionContext.suggest(words, builder);
      *///?} else {
      return net.minecraft.commands.SharedSuggestionProvider.suggest(words, builder);
      //?}
   }

   public static CompletableFuture<Suggestions> suggest(Stream<String> words, SuggestionsBuilder builder) {
      //? if >=26.4 {
      /*return net.minecraft.commands.suggestions.SuggestionContext.suggest(words, builder);
      *///?} else {
      return net.minecraft.commands.SharedSuggestionProvider.suggest(words, builder);
      //?}
   }

   /** The height of the generator's base terrain (the first free block) at a column. */
   public static int baseHeight(ChunkGenerator generator, int x, int z, Heightmap.Types type, LevelHeightAccessor level,
                                RandomState random) {
      //? if >=26.4 {
      /*return generator.getFirstFreeHeight(x, z, type, level, random);
      *///?} else {
      return generator.getBaseHeight(x, z, type, level, random);
      //?}
   }

   /** A structure template of the blocks (and entities) in a box of the world. */
   public static StructureTemplate templateFromWorld(ServerLevel level, BlockPos min, Vec3i size, boolean entities,
                                                     List<Block> ignore) {
      //? if >=26.4 {
      /*return StructureTemplate.createFromWorld(level, min, size, "?", entities, ignore);
      *///?} else {
      StructureTemplate template = new StructureTemplate();
      template.fillFromWorld(level, min, size, entities, ignore);
      return template;
      //?}
   }

   /** A structure template read from its NBT. */
   public static StructureTemplate loadTemplate(HolderGetter<Block> blocks, CompoundTag tag) {
      //? if >=26.4 {
      /*return StructureTemplate.load(blocks, tag);
      *///?} else {
      StructureTemplate template = new StructureTemplate();
      template.load(blocks, tag);
      return template;
      //?}
   }

   /** A sign's front text. */
   public static net.minecraft.world.level.block.entity.SignText frontText(net.minecraft.world.level.block.entity.SignBlockEntity sign) {
      //? if >=26.3 {
      return sign.getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
      //?} else {
      /*return sign.getFrontText();
      *///?}
   }

   /** Sign text with line i set. */
   public static net.minecraft.world.level.block.entity.SignText line(net.minecraft.world.level.block.entity.SignText text, int i, net.minecraft.network.chat.Component line) {
      //? if >=26.3 {
      return text.asMutable().setLine(i, line).asImmutable();
      //?} else {
      /*return text.setMessage(i, line);
      *///?}
   }

   /** Sign text as saved. */
   public static net.minecraft.nbt.Tag signTag(net.minecraft.world.level.block.entity.SignText text) {
      //? if >=26.3 {
      return net.minecraft.world.level.block.entity.SignText.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, text).getOrThrow();
      //?} else {
      /*return net.minecraft.world.level.block.entity.SignText.DIRECT_CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, text).getOrThrow();
      *///?}
   }

   /** The server's structure templates. */
   public static net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates(net.minecraft.server.MinecraftServer server) {
      //? if >=26.3 {
      return server.getStructureTemplateManager();
      //?} else {
      /*return server.getStructureManager();
      *///?}
   }

   /** A new entity of a vanilla type (minecraft:`id`), as placed with a structure; null where it cannot be made. */
   @SuppressWarnings("unchecked")
   public static <T extends net.minecraft.world.entity.Entity> T create(String id, net.minecraft.world.level.Level level) {
      return (T)net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id))
         .create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
   }

   /** Marks a block for the chunk's post-processing (its shape updated when the chunk is loaded). */
   public static void postProcess(net.minecraft.world.level.chunk.ChunkAccess chunk, BlockPos pos) {
      //? if >=26.2 {
      chunk.markPosForPostProcessing(pos);
      //?} else {
      /*chunk.markPosForPostprocessing(pos);
      *///?}
   }

   // ChunkPos became a record in 26.1 (x(), z(), pack()); before: fields x, z and toLong().

   public static int cx(net.minecraft.world.level.ChunkPos pos) {
      //? if >=26.1 {
      return pos.x();
      //?} else {
      /*return pos.x;
      *///?}
   }

   public static int cz(net.minecraft.world.level.ChunkPos pos) {
      //? if >=26.1 {
      return pos.z();
      //?} else {
      /*return pos.z;
      *///?}
   }

   public static long pack(net.minecraft.world.level.ChunkPos pos) {
      //? if >=26.1 {
      return pos.pack();
      //?} else {
      /*return pos.toLong();
      *///?}
   }

   public static long pack(int x, int z) {
      //? if >=26.1 {
      return net.minecraft.world.level.ChunkPos.pack(x, z);
      //?} else {
      /*return net.minecraft.world.level.ChunkPos.asLong(x, z);
      *///?}
   }

   public static net.minecraft.world.level.ChunkPos unpack(long packed) {
      //? if >=26.1 {
      return net.minecraft.world.level.ChunkPos.unpack(packed);
      //?} else {
      /*return new net.minecraft.world.level.ChunkPos(packed);
      *///?}
   }

   /** The raid captain's banner. */
   public static net.minecraft.world.item.ItemStack ominousBanner(net.minecraft.core.HolderGetter<net.minecraft.world.level.block.entity.BannerPattern> patterns) {
      //? if >=26.1 {
      return net.minecraft.world.entity.raid.Raid.getOminousBannerTemplate(patterns).create();
      //?} else {
      /*return net.minecraft.world.entity.raid.Raid.getOminousBannerInstance(patterns);
      *///?}
   }

   /** A command argument's suggestions, the words read each time (from 26.4 only the game's own suggestion types are taken). */
   public static com.mojang.brigadier.suggestion.SuggestionProvider<net.minecraft.commands.CommandSourceStack> suggestions(
      java.util.function.Supplier<? extends Iterable<String>> words) {
      //? if >=26.4 {
      /*return ((net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion)(server, ctx, builder) -> suggest(words.get(), builder)).toBrigadier();
      *///?} else {
      return (ctx, builder) -> suggest(words.get(), builder);
      //?}
   }
}
