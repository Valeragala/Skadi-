package dev.dimasik.client.system.graphics;

import dev.dimasik.client.system.animation.AnimationComponent2;
import dev.dimasik.client.system.config.JsonComponent7;
import dev.dimasik.client.system.visual.CosmeticAssetRecord;
import dev.dimasik.client.system.visual.HatsMode;
import dev.dimasik.client.system.world.WorldMode;

import java.util.Map;
import net.minecraft.resources.Identifier;

public record ResourceData(
   String name,
   String displayName,
   HatsMode category,
   float scale,
   float x,
   float y,
   float z,
   Identifier texture,
   JsonComponent7 model,
   AnimationComponent2 animation,
   WorldMode attach,
   Map<String, AnimationComponent2> clips
) {
   public AnimationComponent2 clip(String var1) {
      if (this.clips != null && !this.clips.isEmpty()) {
         AnimationComponent2 var2 = this.clips.get(var1);
         return var2 != null ? var2 : this.animation;
      } else {
         return this.animation;
      }
   }

   public CosmeticAssetRecord preview() {
      return new CosmeticAssetRecord(this.name, this.displayName, this.texture, this.model);
   }
}
