package com.skript.autohotbar.client;

import com.skript.autohotbar.client.rule.ItemRule;
import java.util.ArrayList;
import java.util.List;

public class Config {
   public boolean enabled = true;
   public boolean translucentUI = false;
   public Config.Mode mode = Config.Mode.AUTO;
   public Config.Complexity complexity = Config.Complexity.COMPLEX;
   public List<Config.SlotConfig> slots = defaultSlots();
   public List<Layout> layouts = defaultLayouts();
   public int activeLayout = 0;
   public Config.LabelPosition manualLabelPosition = Config.LabelPosition.ABOVE;
   public int manualHighlightAlpha = 102;
   public int manualHighlightColor = -13577896;

   private static List<Config.SlotConfig> defaultSlots() {
      List<Config.SlotConfig> list = new ArrayList<>(LoadoutSlots.TARGET_COUNT);

      for (int i = 0; i < LoadoutSlots.TARGET_COUNT; i++) {
         list.add(new Config.SlotConfig());
      }

      return list;
   }

   private static List<Layout> defaultLayouts() {
      List<Layout> list = new ArrayList<>();
      list.add(new Layout("Layout 1", "minecraft:stone"));
      return list;
   }

   public List<Config.SlotConfig> activeSlots() {
      if (this.complexity == Config.Complexity.SIMPLE) {
         if (this.layouts != null && !this.layouts.isEmpty()) {
            int idx = Math.max(0, Math.min(this.layouts.size() - 1, this.activeLayout));
            Layout layout = this.layouts.get(idx);
            if (layout != null && layout.slots != null) {
               return layout.slots;
            }
         }
         return defaultSlots();
      }

      return this.slots;
   }

   public Config copy() {
      Config c = new Config();
      c.enabled = this.enabled;
      c.translucentUI = this.translucentUI;
      c.mode = this.mode == null ? Config.Mode.AUTO : this.mode;
      c.complexity = this.complexity == null ? Config.Complexity.COMPLEX : this.complexity;
      c.activeLayout = this.activeLayout;
      c.slots = new ArrayList<>(LoadoutSlots.TARGET_COUNT);

      for (Config.SlotConfig s : this.slots) {
         c.slots.add(s == null ? new Config.SlotConfig() : s.copy());
      }

      while (c.slots.size() < LoadoutSlots.TARGET_COUNT) {
         c.slots.add(new Config.SlotConfig());
      }

      c.layouts = new ArrayList<>();

      for (Layout p : this.layouts == null ? List.<Layout>of() : this.layouts) {
         c.layouts.add(p == null ? null : p.copy());
      }

      if (c.layouts.isEmpty()) {
         c.layouts.add(new Layout("Layout 1", "minecraft:stone"));
      }

      c.manualLabelPosition = this.manualLabelPosition == null ? Config.LabelPosition.ABOVE : this.manualLabelPosition;
      c.manualHighlightAlpha = this.manualHighlightAlpha;
      c.manualHighlightColor = this.manualHighlightColor;
      return c;
   }

   public void normalize() {
      if (this.slots == null) {
         this.slots = new ArrayList<>();
      }

      while (this.slots.size() < LoadoutSlots.TARGET_COUNT) {
         this.slots.add(new Config.SlotConfig());
      }

      while (this.slots.size() > LoadoutSlots.TARGET_COUNT) {
         this.slots.remove(this.slots.size() - 1);
      }

      for (int i = 0; i < LoadoutSlots.TARGET_COUNT; i++) {
         if (this.slots.get(i) == null) {
            this.slots.set(i, new Config.SlotConfig());
         }

         if (this.slots.get(i).rules == null) {
            this.slots.get(i).rules = new ArrayList<>();
         }

         for (ItemRule rule : this.slots.get(i).rules) {
            if (rule != null) {
               rule.normalize();
            }
         }
      }

      if (this.mode == null) {
         this.mode = Config.Mode.AUTO;
      }

      if (this.complexity == null) {
         this.complexity = Config.Complexity.COMPLEX;
      }

      if (this.layouts == null) {
         this.layouts = new ArrayList<>();
      }

      if (this.layouts.isEmpty()) {
         this.layouts.add(new Layout("Layout 1", "minecraft:stone"));
      }

      while (this.layouts.size() > 9) {
         this.layouts.remove(this.layouts.size() - 1);
      }

      for (Layout p : this.layouts) {
         if (p != null) {
            p.normalize();
         }
      }

      this.fixActiveLayout();
      if (this.manualLabelPosition == null) {
         this.manualLabelPosition = Config.LabelPosition.ABOVE;
      }

      if (this.manualHighlightAlpha < 0) {
         this.manualHighlightAlpha = 0;
      }

      if (this.manualHighlightAlpha > 255) {
         this.manualHighlightAlpha = 255;
      }
   }

   public enum Complexity {
      COMPLEX,
      SIMPLE;
   }

   public enum LabelPosition {
      ABOVE,
      BELOW,
      OVERLAY;
   }

   public enum Mode {
      AUTO,
      MANUAL;
   }

   public void fixActiveLayout() {
      if (activeLayout >= 0 && activeLayout < layouts.size() && layouts.get(activeLayout) != null) {
         return;
      }
      for (int i = 0; i < layouts.size(); i++) {
         if (layouts.get(i) != null) {
            activeLayout = i;
            return;
         }
      }
      activeLayout = 0;
   }

   public static class SlotConfig {
      public List<ItemRule> rules = new ArrayList<>();

      public Config.SlotConfig copy() {
         Config.SlotConfig s = new Config.SlotConfig();

         for (ItemRule r : this.rules) {
            s.rules.add(r == null ? null : r.copy());
         }

         return s;
      }
   }
}
