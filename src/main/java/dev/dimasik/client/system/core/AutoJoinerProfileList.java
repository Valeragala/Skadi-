package dev.dimasik.client.system.core;

import dev.dimasik.client.system.rotation.RotationManager;
import dev.dimasik.client.system.combat.PvComponent3;
import dev.dimasik.client.system.inventory.ArrowSwapComponent;
import dev.dimasik.client.system.inventory.ItemComponent;
import dev.dimasik.client.system.network.PacketComponent;
import dev.dimasik.client.system.ui.KeybindComponent;
import dev.dimasik.client.system.visual.ParticleComponent3;
import dev.dimasik.client.system.world.BlockComponent;
import dev.dimasik.client.system.world.EntityComponent2;
import dev.dimasik.client.system.world.EntityComponent7;
import dev.dimasik.client.system.world.PlayerComponent;

import dev.dimasik.client.DimasikClient;
import java.util.ArrayList;
import lombok.Generated;

public class AutoJoinerProfileList extends ArrayList<AutoJoinerProfile> {
   private final KeybindComponent f_18983 = new KeybindComponent();
   private final ParticleComponent3 f_18984 = new ParticleComponent3();
   private final RotationManager f_18985 = new RotationManager();
   private final ItemComponent f_18986 = new ItemComponent();
   private final PvComponent3 f_18987 = new PvComponent3();
   private final BlockComponent f_18988 = new BlockComponent();
   private final PlayerComponent f_18989 = new PlayerComponent();
   private final ArrowSwapComponent f_18990 = new ArrowSwapComponent();
   private final PacketComponent f_18991 = new PacketComponent();

   @Generated
   public PlayerComponent m_6338() {
      return this.f_18989;
   }

   @Generated
   public KeybindComponent m_6339() {
      return this.f_18983;
   }

   @Generated
   public ItemComponent m_6340() {
      return this.f_18986;
   }

   @Generated
   public ArrowSwapComponent m_6341() {
      return this.f_18990;
   }

   @Generated
   public RotationManager m_6342() {
      return this.f_18985;
   }

   @Generated
   public BlockComponent m_6343() {
      return this.f_18988;
   }

   public AutoJoinerProfileList() {
      this.add(this.f_18983);
      this.add(this.f_18984);
      this.add(this.f_18985);
      this.add(this.f_18986);
      this.add(this.f_18988);
      this.add(this.f_18989);
      this.add(this.f_18990);
      this.add(this.f_18987);
      this.add(this.f_18991);
      this.add(new EntityComponent2());
      this.add(EntityComponent7.m_6445());
      this.add(new AutoJoinerServerProfile());
      this.forEach(var0 -> DimasikClient.m_9057().m_9051().m_9713(var0));
   }

   @Generated
   public PvComponent3 m_6344() {
      return this.f_18987;
   }

   @Generated
   public ParticleComponent3 m_6345() {
      return this.f_18984;
   }

   @Generated
   public PacketComponent m_6347() {
      return this.f_18991;
   }
}
