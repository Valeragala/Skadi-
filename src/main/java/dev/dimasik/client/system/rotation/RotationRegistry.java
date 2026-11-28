package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.rotation.zenith.ZenithRotation;
import dev.dimasik.client.system.rotation.RotationStrategy;
import dev.dimasik.client.system.rotation.FuntimeRotation;
import dev.dimasik.client.system.rotation.HvhRotation;
import dev.dimasik.client.system.rotation.SlothRotation;
import dev.dimasik.client.system.rotation.LegitRotation;
import dev.dimasik.client.system.rotation.BmwRotation;
import dev.dimasik.client.system.rotation.ElytraRotation;
import dev.dimasik.client.system.rotation.SmoothSnapRotation;
import dev.dimasik.client.DimasikClient;


import java.util.ArrayList;
import lombok.Generated;

public class RotationRegistry extends ArrayList<RotationStrategy> {
   private final SmoothSnapRotation smoothSnapRotation = new SmoothSnapRotation(null);
   private final SlothRotation slothRotation = new SlothRotation(null);
   private final FuntimeRotation funtimeRotation = new FuntimeRotation(null);
   private final FuntimeSnapRotation funtimeSnapRotation = new FuntimeSnapRotation(null);
   private final ZenithRotation zenithRotation = new ZenithRotation();
   public ZenithRotation getZenithRotation() { return zenithRotation; }

   private final HolyWorldRotation holyWorldRotation = new HolyWorldRotation();
   public HolyWorldRotation getHolyWorldRotation() { return holyWorldRotation; }

   private final FtTestRotation ftTestRotation = new FtTestRotation();
   private final FtNewRotation ftNewRotation = new FtNewRotation();
   private final LegitRotation legitRotation = new LegitRotation(null);
   private final ElytraRotation elytraRotation = new ElytraRotation(null);
   private final BmwRotation bmwRotation = new BmwRotation(null);
   private final HvhRotation hvhRotation = new HvhRotation(null);
   private final NeuroRotation neuroRotation = new NeuroRotation(null);
   private final NeuroV2Rotation neuroV2Rotation = new NeuroV2Rotation();
   public NeuroV2Rotation getToshibaNeuroRotation() { return neuroV2Rotation; }
   private final MainBLTestRotation mainBLTestRotation = new MainBLTestRotation(null);
   private final ReallyWorldRotation reallyWorldRotation = new ReallyWorldRotation(null);
   private final SpookyRotation spookyRotation = new SpookyRotation(null);
   private final SpookyDuelRotation spookyDuelRotation = new SpookyDuelRotation(null);
   private final SpookyAnkaRotation spookyAnkaRotation = new SpookyAnkaRotation(null);
   private final SpookyTestRotation spookyTestRotation = new SpookyTestRotation(null);
   private final Sp2Rotation sp2Rotation = new Sp2Rotation();
   public Sp2Rotation getSp2Rotation() { return sp2Rotation; }
   private RotationStrategy activeRotation = null;
   private RotationStrategy pendingRotation = null;
   private int priority = 0;
   private int durationTicks = 0;
   private int elapsedTicks = 0;
   private boolean pendingComplete = false;

   @Generated
   public HvhRotation getHvhRotation() {
      return this.hvhRotation;
   }

   @Generated
   public int getElapsedTicks() {
      return this.elapsedTicks;
   }

   public boolean selectRotation(RotationStrategy var1) {
      if (var1 == null && (this.activeRotation == this.neuroV2Rotation || this.pendingRotation == this.neuroV2Rotation)) {
         var manager = DimasikClient.m_9057().m_9052().m_6342();
         if (manager.releaseNeuroV2View(this.neuroV2Rotation)) return true;
      }
      if (this.priority > 0) {
         return false;
      }

      this.activeRotation = var1;
      return true;
   }

   @Generated
   public FuntimeRotation getFuntimeRotation() {
      return this.funtimeRotation;
   }

   public boolean clearRotation(RotationStrategy var1) {
      if (this.activeRotation != var1 && this.pendingRotation != var1) {
         return false;
      }

      this.activeRotation = null;
      this.pendingRotation = null;
      this.priority = 0;
      this.durationTicks = 0;
      this.elapsedTicks = 0;
      this.pendingComplete = false;
      return true;
   }

   @Generated
   public NeuroRotation getNeuroRotation() {
      return this.neuroRotation;
   }

   public MainBLTestRotation getMainBLTestRotation() {
      return this.mainBLTestRotation;
   }

   public FtTestRotation getFtTestRotation() {
      return this.ftTestRotation;
   }

   public FtNewRotation getFtNewRotation() {
      return this.ftNewRotation;
   }

   public ReallyWorldRotation getReallyWorldRotation() {
      return this.reallyWorldRotation;
   }

   public SpookyRotation getSpookyRotation() {
      return this.spookyRotation;
   }

   public SpookyDuelRotation getSpookyDuelRotation() {
      return this.spookyDuelRotation;
   }

   public SpookyAnkaRotation getSpookyAnkaRotation() {
      return this.spookyAnkaRotation;
   }

   public SpookyTestRotation getSpookyTestRotation() {
      return this.spookyTestRotation;
   }

   @Generated
   public boolean isPendingComplete() {
      return this.pendingComplete;
   }

   public void tick() {
      if (this.pendingRotation != null && !this.pendingComplete && this.activeRotation == this.pendingRotation) {
         if (++this.elapsedTicks > this.durationTicks) {
            this.activeRotation = null;
            this.pendingComplete = true;
         }
      }
   }

   @Generated
   public BmwRotation getBmwRotation() {
      return this.bmwRotation;
   }

   @Generated
   public ElytraRotation getElytraRotation() {
      return this.elytraRotation;
   }

   @Generated
   public SlothRotation getSlothRotation() {
      return this.slothRotation;
   }

   @Generated
   public LegitRotation getLegitRotation() {
      return this.legitRotation;
   }

   public boolean clearCompletedRotation(RotationStrategy var1) {
      if (!this.isCompletedRotation(var1)) {
         return false;
      }

      this.pendingRotation = null;
      this.priority = 0;
      this.durationTicks = 0;
      this.elapsedTicks = 0;
      this.pendingComplete = false;
      return true;
   }

   @Generated
   public int getDurationTicks() {
      return this.durationTicks;
   }

   public boolean isCompletedRotation(RotationStrategy var1) {
      return this.pendingComplete && this.pendingRotation == var1;
   }

   public RotationRegistry() {
      this.add(this.smoothSnapRotation);
      this.add(this.slothRotation);
      this.add(this.bmwRotation);
      this.add(this.funtimeRotation);
      this.add(this.funtimeSnapRotation);
      this.add(this.legitRotation);
      this.add(this.hvhRotation);
      this.add(this.elytraRotation);
      this.add(this.neuroRotation);
      this.add(this.neuroV2Rotation);
      this.add(this.mainBLTestRotation);
      this.add(this.reallyWorldRotation);
      this.add(this.spookyRotation);
      this.add(this.spookyDuelRotation);
      this.add(this.spookyAnkaRotation);
      this.add(this.spookyTestRotation);
      this.add(this.sp2Rotation);
      this.add(this.ftTestRotation);
      this.add(this.ftNewRotation);
      this.add(this.holyWorldRotation);
      this.add(this.zenithRotation);
   }

   public boolean completeRotation(RotationStrategy var1) {
      if (this.activeRotation == var1 && this.pendingRotation == var1) {
         this.activeRotation = null;
         this.pendingComplete = true;
         return true;
      } else {
         return false;
      }
   }

   @Generated
   public FuntimeSnapRotation getFuntimeSnapRotation() {
      return this.funtimeSnapRotation;
   }

   public boolean scheduleRotation(RotationStrategy var1, int var2, int var3) {
      if (this.priority > var3) {
         return false;
      }

      this.activeRotation = var1;
      this.pendingRotation = var1;
      this.priority = var3;
      this.durationTicks = var2;
      this.elapsedTicks = -1;
      this.pendingComplete = false;
      return true;
   }

   @Generated
   public SmoothSnapRotation getSmoothSnapRotation() {
      return this.smoothSnapRotation;
   }

   @Generated
   public int getPriority() {
      return this.priority;
   }

   @Generated
   public RotationStrategy getActiveRotation() {
      return this.activeRotation;
   }

   @Generated
   public RotationStrategy getPendingRotation() {
      return this.pendingRotation;
   }
}
