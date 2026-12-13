package com.skript.autohotbar.client.rule;

import java.util.EnumSet;
import java.util.Set;

public enum WeaponCategory {
   SWORD,
   AXE,
   MACE,
   PICKAXE,
   SHOVEL,
   HOE,
   BOW,
   CROSSBOW,
   TRIDENT,
   SPEAR,
   BLOCK,
   RAIL;

   public Set<WeaponVariant> variants() {
      return switch (this) {
         case SWORD -> EnumSet.of(WeaponVariant.BEST, WeaponVariant.HIGHEST_DURABILITY, WeaponVariant.BEST_MATERIAL);
         case AXE -> EnumSet.of(WeaponVariant.BEST, WeaponVariant.HIGHEST_DURABILITY, WeaponVariant.FASTEST, WeaponVariant.BEST_MATERIAL);
         case MACE -> EnumSet.of(WeaponVariant.BEST, WeaponVariant.BREACH, WeaponVariant.DENSITY);
         case PICKAXE, SHOVEL, HOE -> EnumSet.of(WeaponVariant.BEST, WeaponVariant.FASTEST, WeaponVariant.HIGHEST_DURABILITY, WeaponVariant.BEST_MATERIAL);
         case BOW, CROSSBOW -> EnumSet.of(WeaponVariant.BEST, WeaponVariant.HIGHEST_DURABILITY);
         case TRIDENT -> EnumSet.of(
            WeaponVariant.BEST,
            WeaponVariant.HIGHEST_DURABILITY,
            WeaponVariant.IMPALING,
            WeaponVariant.LOYALTY,
            WeaponVariant.RIPTIDE,
            WeaponVariant.CHANNELING
         );
         case SPEAR -> EnumSet.of(WeaponVariant.BEST, WeaponVariant.HIGHEST_DURABILITY, WeaponVariant.BEST_MATERIAL, WeaponVariant.LUNGE);
         case RAIL -> EnumSet.of(WeaponVariant.ANY_RAIL);
         case BLOCK -> EnumSet.of(
            WeaponVariant.HARDEST, WeaponVariant.SOFTEST, WeaponVariant.MOST_AMOUNT, WeaponVariant.BLAST_RESISTANT, WeaponVariant.LUMINOUS
         );
      };
   }
}
