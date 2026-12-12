/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.world;

import com.settlements2.core.world.ChunkWork;
import com.settlements2.core.world.SignPosts;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The sign posts by the main street crossings (core `SignPosts`), of vanilla blocks only: a spruce sign on the post facing the crossing, a line a quarter (the way by compass,
 * the name, the distance). Written through the block entity's saved data: a chunk being generated has no world to
 * tell of a change (TongDaWay's RoadDecor learnt that).
 */
final class Signs {
   private static final int FLAGS = 2;

   private Signs() {
   }

   static void place(WorldGenLevel level, ChunkWork.Sign sign) {
      BlockPos foot = new BlockPos(sign.x(), sign.y(), sign.z());
      if (!level.getBlockState(foot).canBeReplaced() || !level.getFluidState(foot).isEmpty()) {
         return;
      }

      level.setBlock(foot, Blocks.SPRUCE_FENCE.defaultBlockState(), FLAGS);
      List<SignPosts.Arm> arms = sign.arms();
      BlockPos pos = foot.above();
      double dx = sign.toX() - (sign.x() + 0.5);
      double dz = sign.toZ() - (sign.z() + 0.5);
      int rotation = Math.floorMod((int)Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 22.5), 16);
      BlockState state = Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rotation);
      level.setBlock(pos, state, FLAGS);
      if (level.getBlockEntity(pos) instanceof SignBlockEntity be) {
         SignText text = be.getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
         for (int i = 0; i < Math.min(4, arms.size()); i++) {
            text = text.asMutable().setLine(i, Component.literal(line(arms.get(i)))).asImmutable();
         }

         HolderLookup.Provider registries = level.registryAccess();
         CompoundTag tag = be.saveWithoutMetadata(registries);
         tag.put("front_text", SignText.CODEC.encodeStart(NbtOps.INSTANCE, text).getOrThrow());
         tag.putBoolean("is_waxed", true);
         be.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, tag));
      }
   }

   /**
    * A building's name board (core `Houses.name`): a spruce sign flat on the wall over the door, or a hanging one
    * standing out from the wall (its board across the wall, readable from along the street), its lines on both faces.
    */
   static void board(WorldGenLevel level, ChunkWork.Board board) {
      net.minecraft.core.Direction out = switch (board.facing()) {
         case 1 -> net.minecraft.core.Direction.EAST;
         case 2 -> net.minecraft.core.Direction.SOUTH;
         case 3 -> net.minecraft.core.Direction.WEST;
         default -> net.minecraft.core.Direction.NORTH;
      };
      BlockPos pos = new BlockPos(board.x(), board.y(), board.z());
      // A hanging board goes a block to the right of the door, as seen from outside (the user, 0y.33: "hanging sign
      // shouldnt be right on top of the doors, this leads to doors being not acesoble"), else to its left, else over it.
      if (board.hanging()) {
         for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[]{out.getCounterClockWise(), out.getClockWise()}) {
            BlockPos p = pos.relative(side);
            if (beside(level, pos, p, out)) {
               pos = p;
               break;
            }
         }
      }

      if (!level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty()) {
         return;
      }

      BlockState state = board.hanging()
         ? Blocks.SPRUCE_WALL_HANGING_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.WallHangingSignBlock.FACING, out.getClockWise())
         : Blocks.SPRUCE_WALL_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.WallSignBlock.FACING, out);
      level.setBlock(pos, state, FLAGS);
      if (level.getBlockEntity(pos) instanceof SignBlockEntity be) {
         SignText text = be.getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
         List<String> lines = board.lines();
         int first = lines.size() >= 3 ? 0 : 1;
         for (int i = 0; i < Math.min(4, lines.size()); i++) {
            text = text.asMutable().setLine(first + i, Component.literal(lines.get(i))).asImmutable();
         }

         HolderLookup.Provider registries = level.registryAccess();
         CompoundTag tag = be.saveWithoutMetadata(registries);
         tag.put("front_text", SignText.CODEC.encodeStart(NbtOps.INSTANCE, text).getOrThrow());
         tag.put("back_text", SignText.CODEC.encodeStart(NbtOps.INSTANCE, text).getOrThrow());
         tag.putBoolean("is_waxed", true);
         be.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, registries, tag));
      }
   }

   /**
    * Whether a hanging board can move from over the door (`at`) to `p` beside it: the same chunk (a neighbour's builder
    * could clear it), open air and no water there, a solid wall behind it to hang from, and no other door under it.
    */
   private static boolean beside(WorldGenLevel level, BlockPos at, BlockPos p, net.minecraft.core.Direction out) {
      if (p.getX() >> 4 != at.getX() >> 4 || p.getZ() >> 4 != at.getZ() >> 4) {
         return false;
      }

      if (!level.getBlockState(p).isAir() || !level.getFluidState(p).isEmpty()) {
         return false;
      }

      BlockPos wall = p.relative(out.getOpposite());
      if (!level.getBlockState(wall).isFaceSturdy(level, wall, out)) {
         return false;
      }

      for (int dy = 1; dy <= 2; dy++) {
         if (level.getBlockState(wall.below(dy)).getBlock() instanceof net.minecraft.world.level.block.DoorBlock
            || level.getBlockState(p.below(dy)).getBlock() instanceof net.minecraft.world.level.block.DoorBlock) {
            return false;
         }
      }

      return true;
   }

   /** A vanilla sign's line: the way by compass, the name (clipped to fit) and the distance. */
   private static String line(SignPosts.Arm a) {
      String[] ways = {"E", "SE", "S", "SW", "W", "NW", "N", "NE"};
      String way = ways[Math.floorMod((int)Math.round(Math.atan2(a.dz(), a.dx()) / (Math.PI / 4.0)), 8)];
      String name = a.name().length() > 10 ? a.name().substring(0, 10) : a.name();
      return way + " " + name + " " + a.distance();
   }
}
