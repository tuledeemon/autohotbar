package com.skript.autohotbar.client.rule;

import com.skript.autohotbar.client.LoadoutSlots;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class ItemRule {
   public static final int MISSING_REFERENCE = -1;
   public ItemRule.Kind kind = ItemRule.Kind.SPECIFIC;
   public String itemId = "minecraft:stone";
   public boolean mustBeEnchanted = false;
   public Map<String, Integer> requiredEnchants = new LinkedHashMap<>();
   public WeaponCategory weaponCategory = WeaponCategory.SWORD;
   public WeaponVariant weaponVariant = WeaponVariant.BEST;
   public int condSlot = 0;
   public int condRule = 0;
   public ItemRule.Action thenAction = ItemRule.Action.USE_RULE;
   public int thenSlot = 0;
   public int thenRule = 0;
   public ItemRule.Action elseAction = ItemRule.Action.PROCEED;
   public int elseSlot = 0;
   public int elseRule = 0;
   public boolean allowEquivalentStacks;
   public int mergedKit = -1;
   public boolean kitCore;
   public boolean linkedOnly;
   public int nextRule = -1;

   public static ItemRule specific(String itemId, boolean mustBeEnchanted) {
      ItemRule r = new ItemRule();
      r.kind = ItemRule.Kind.SPECIFIC;
      r.itemId = itemId;
      r.mustBeEnchanted = mustBeEnchanted;
      return r;
   }

   public static ItemRule weapon(WeaponCategory cat, WeaponVariant var) {
      ItemRule r = new ItemRule();
      r.kind = ItemRule.Kind.WEAPON;
      r.weaponCategory = cat;
      r.weaponVariant = var;
      return r;
   }

   public static ItemRule empty() {
      ItemRule r = new ItemRule();
      r.kind = ItemRule.Kind.EMPTY;
      return r;
   }

   public static ItemRule conditional() {
      ItemRule r = new ItemRule();
      r.kind = ItemRule.Kind.CONDITIONAL;
      return r;
   }

   public ItemRule copy() {
      ItemRule r = new ItemRule();
      r.kind = this.kind;
      r.itemId = this.itemId;
      r.mustBeEnchanted = this.mustBeEnchanted;
      r.requiredEnchants = new LinkedHashMap<>(this.requiredEnchants == null ? Map.of() : this.requiredEnchants);
      r.weaponCategory = this.weaponCategory;
      r.weaponVariant = this.weaponVariant;
      r.condSlot = this.condSlot;
      r.condRule = this.condRule;
      r.thenAction = this.thenAction;
      r.thenSlot = this.thenSlot;
      r.thenRule = this.thenRule;
      r.elseAction = this.elseAction;
      r.elseSlot = this.elseSlot;
      r.elseRule = this.elseRule;
      r.allowEquivalentStacks = this.allowEquivalentStacks;
      r.mergedKit = this.mergedKit;
      r.kitCore = this.kitCore;
      r.linkedOnly = this.linkedOnly;
      r.nextRule = this.nextRule;
      return r;
   }

   public void normalize() {
      if (this.kind == null) {
         this.kind = Kind.SPECIFIC;
      }
      if (this.weaponCategory == null) {
         this.weaponCategory = WeaponCategory.SWORD;
      }
      if (this.weaponVariant == null) {
         this.weaponVariant = WeaponVariant.BEST;
      }
      if (this.requiredEnchants == null) {
         this.requiredEnchants = new LinkedHashMap<>();
      }

      if (this.thenAction == null) {
         this.thenAction = ItemRule.Action.PROCEED;
      }

      if (this.elseAction == null) {
         this.elseAction = ItemRule.Action.PROCEED;
      }

      this.condSlot = clamp(this.condSlot, 0, LoadoutSlots.OFFHAND);
      this.thenSlot = clamp(this.thenSlot, 0, LoadoutSlots.OFFHAND);
      this.elseSlot = clamp(this.elseSlot, 0, LoadoutSlots.OFFHAND);
      this.condRule = Math.max(MISSING_REFERENCE, this.condRule);
      this.thenRule = Math.max(MISSING_REFERENCE, this.thenRule);
      this.elseRule = Math.max(MISSING_REFERENCE, this.elseRule);
   }

   private static int clamp(int v, int lo, int hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   public String shortLabel() {
      return switch (this.kind) {
         case SPECIFIC -> {
            String id = this.itemId == null ? "" : this.itemId;
            String name = id.contains(":") ? id.substring(id.indexOf(58) + 1) : id;
            name = name.replace('_', ' ');
            String suffix = "";
            if (this.mustBeEnchanted) {
               suffix = suffix + " ✦";
            }

            if (this.requiredEnchants != null && !this.requiredEnchants.isEmpty()) {
               suffix = suffix + " (+" + this.requiredEnchants.size() + " ench)";
            }

            yield name + suffix;
         }
         case WEAPON -> this.weaponCategory == WeaponCategory.RAIL ? this.weaponVariant.label() : this.weaponCategory.name().toLowerCase(Locale.ROOT) + " — " + this.weaponVariant.label();
         case CONDITIONAL -> "if "
            + LoadoutSlots.label(this.condSlot)
            + " rule "
            + (this.condRule < 0 ? "missing" : this.condRule + 1)
            + " ? "
            + actionLabel(this.thenAction, this.thenSlot, this.thenRule)
            + " : "
            + actionLabel(this.elseAction, this.elseSlot, this.elseRule);
         case EMPTY -> "stop (leave empty)";
      };
   }

   public static String actionLabel(ItemRule.Action a, int slot, int rule) {
      if (a == null) {
         return "?";
      }

      return switch (a) {
         case USE_RULE -> "use " + LoadoutSlots.label(slot) + " R" + (rule + 1);
         case PROCEED -> "next rule";
         case STOP -> "stop";
      };
   }

   public enum Action {
      USE_RULE,
      PROCEED,
      STOP;
   }

   public enum Kind {
      SPECIFIC,
      WEAPON,
      CONDITIONAL,
      EMPTY;
   }
}
