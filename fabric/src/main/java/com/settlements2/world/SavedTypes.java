/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.world;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The mods' data saved with a world (data/settlements2/*.dat), read and written as plain NBT. */
public final class SavedTypes {
   private SavedTypes() {
   }

   public static <T extends SavedData> SavedDataType<T> type(String name, Supplier<T> fresh, Function<CompoundTag, T> load, BiConsumer<T, CompoundTag> save) {
      return new SavedDataType<>(
         //? if >=26.1 {
         Identifier.fromNamespaceAndPath("settlements2", name),
         //?} else {
         /*"settlements2_" + name,
         *///?}
         fresh,
         CompoundTag.CODEC.xmap(load, data -> {
            CompoundTag tag = new CompoundTag();
            save.accept(data, tag);
            return tag;
         }),
         // (No data fixes of its own: the command storage's leave its keys alone.)
         DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
   }
}
