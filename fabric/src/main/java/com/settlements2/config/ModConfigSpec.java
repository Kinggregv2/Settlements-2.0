/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.config;

import com.settlements2.Settlements2;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A small stand-in for NeoForge's config spec on Fabric: the same builder (comment, push, pop, define, defineInRange)
 * and the same TOML file in the config folder (sections, `key = value`, `#` comments). Values out of range or unreadable
 * fall back to their defaults; the file is written back with every key and its comment.
 */
public final class ModConfigSpec {
   private final List<Value<?>> values;
   private final Map<String, String[]> sectionComments;

   private ModConfigSpec(List<Value<?>> values, Map<String, String[]> sectionComments) {
      this.values = values;
      this.sectionComments = sectionComments;
   }

   /** Reads `file` (missing keys keep their defaults) and writes it back whole. */
   public void load(Path file) {
      Map<String, String> read = new HashMap<>();
      if (Files.exists(file)) {
         try {
            String section = "";
            for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
               String line = raw.strip();
               if (line.isEmpty() || line.startsWith("#")) {
                  continue;
               }

               if (line.startsWith("[") && line.endsWith("]")) {
                  section = line.substring(1, line.length() - 1).strip();
                  continue;
               }

               int eq = line.indexOf('=');
               if (eq > 0) {
                  String key = line.substring(0, eq).strip();
                  String value = line.substring(eq + 1).strip();
                  int hash = value.indexOf('#');
                  if (hash >= 0) {
                     value = value.substring(0, hash).strip();
                  }

                  read.put(section.isEmpty() ? key : section + "." + key, value);
               }
            }
         } catch (IOException e) {
            Settlements2.LOGGER.warn("Settlements 2: cannot read {}: {}", file, e.toString());
         }
      }

      for (Value<?> v : this.values) {
         String s = read.get(v.path);
         v.current = null;
         if (s != null) {
            try {
               v.parse(s);
            } catch (RuntimeException e) {
               Settlements2.LOGGER.warn("Settlements 2: {} in {}: '{}' is not valid, using {}", v.path, file.getFileName(), s, v.def);
               v.current = null;
            }
         }
      }

      this.save(file);
   }

   private void save(Path file) {
      StringBuilder out = new StringBuilder();
      String section = null;
      for (Value<?> v : this.values) {
         int dot = v.path.lastIndexOf('.');
         String sec = dot < 0 ? "" : v.path.substring(0, dot);
         String key = dot < 0 ? v.path : v.path.substring(dot + 1);
         if (!sec.equals(section)) {
            section = sec;
            if (!sec.isEmpty()) {
               out.append('\n');
               for (String c : this.sectionComments.getOrDefault(sec, new String[0])) {
                  out.append("# ").append(c).append('\n');
               }

               out.append('[').append(sec).append("]\n");
            }
         }

         for (String c : v.comment) {
            out.append(sec.isEmpty() ? "" : "\t").append("# ").append(c).append('\n');
         }

         if (v.range != null) {
            out.append(sec.isEmpty() ? "" : "\t").append("# Range: ").append(v.range).append('\n');
         }

         out.append(sec.isEmpty() ? "" : "\t").append(key).append(" = ").append(v.get()).append('\n');
      }

      try {
         Files.createDirectories(file.getParent());
         Files.writeString(file, out.toString().stripLeading(), StandardCharsets.UTF_8);
      } catch (IOException e) {
         Settlements2.LOGGER.warn("Settlements 2: cannot write {}: {}", file, e.toString());
      }
   }

   public abstract static class Value<T> implements Supplier<T> {
      final String path;
      final String[] comment;
      final String range;
      final T def;
      T current;

      Value(String path, String[] comment, String range, T def) {
         this.path = path;
         this.comment = comment;
         this.range = range;
         this.def = def;
      }

      @Override
      public T get() {
         return this.current == null ? this.def : this.current;
      }

      public T getDefault() {
         return this.def;
      }

      abstract void parse(String s);
   }

   public static final class BooleanValue extends Value<Boolean> {
      BooleanValue(String path, String[] comment, boolean def) {
         super(path, comment, null, def);
      }

      @Override
      void parse(String s) {
         if (!s.equals("true") && !s.equals("false")) {
            throw new IllegalArgumentException(s);
         }

         this.current = Boolean.parseBoolean(s);
      }
   }

   public static final class IntValue extends Value<Integer> {
      private final int min;
      private final int max;

      IntValue(String path, String[] comment, int def, int min, int max) {
         super(path, comment, min + " ~ " + max, def);
         this.min = min;
         this.max = max;
      }

      @Override
      void parse(String s) {
         int v = Integer.parseInt(s);
         if (v < this.min || v > this.max) {
            throw new IllegalArgumentException(s);
         }

         this.current = v;
      }
   }

   public static final class DoubleValue extends Value<Double> {
      private final double min;
      private final double max;

      DoubleValue(String path, String[] comment, double def, double min, double max) {
         super(path, comment, min + " ~ " + max, def);
         this.min = min;
         this.max = max;
      }

      @Override
      void parse(String s) {
         double v = Double.parseDouble(s);
         if (!(v >= this.min && v <= this.max)) {
            throw new IllegalArgumentException(s);
         }

         this.current = v;
      }
   }

   public static final class Builder {
      private final List<Value<?>> values = new ArrayList<>();
      private final Map<String, String[]> sectionComments = new HashMap<>();
      private final List<String> sections = new ArrayList<>();
      private String[] comment = new String[0];

      public Builder comment(String... lines) {
         this.comment = lines;
         return this;
      }

      public Builder push(String section) {
         this.sections.add(section);
         this.sectionComments.put(String.join(".", this.sections), this.comment);
         this.comment = new String[0];
         return this;
      }

      public Builder pop() {
         this.sections.remove(this.sections.size() - 1);
         return this;
      }

      private String path(String key) {
         return this.sections.isEmpty() ? key : String.join(".", this.sections) + "." + key;
      }

      private <V extends Value<?>> V add(V v) {
         this.values.add(v);
         this.comment = new String[0];
         return v;
      }

      public BooleanValue define(String key, boolean def) {
         return this.add(new BooleanValue(this.path(key), this.comment, def));
      }

      public IntValue defineInRange(String key, int def, int min, int max) {
         return this.add(new IntValue(this.path(key), this.comment, def, min, max));
      }

      public DoubleValue defineInRange(String key, double def, double min, double max) {
         return this.add(new DoubleValue(this.path(key), this.comment, def, min, max));
      }

      public ModConfigSpec build() {
         return new ModConfigSpec(List.copyOf(this.values), Map.copyOf(this.sectionComments));
      }
   }
}
