package dev.dimasik.verification;
import dev.dimasik.client.module.misc.DoubleJoin;
import dev.dimasik.client.system.doublejoin.*;
import dev.dimasik.client.system.bot.client.HeadlessBots;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.entity.player.Input;
import java.net.*;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;
/** Fabric client game test. Bind to loopback only and use the bundled protocol client as the guest. */
public class DoubleJoinSmoke implements FabricClientGameTest {
 static void checkStatus(LanSession lan) throws Exception {
   int port = Integer.parseInt(lan.invite().split(":")[1]);
   try (var waiting = new Socket("127.0.0.1", port);
        var status = new Socket("127.0.0.1", port)) {
     status.setSoTimeout(2500);
     var out = new java.io.DataOutputStream(status.getOutputStream());
     var in = new java.io.DataInputStream(status.getInputStream());
     out.writeByte(15);
     out.writeByte(0);
     out.writeByte(0);
     out.writeByte(9);
     out.writeBytes("127.0.0.1");
     out.writeShort(port);
     out.writeByte(1);
     out.writeByte(1);
     out.writeByte(0);
     out.flush();
     int len = 0;
     for (int shift=0;shift<21;shift+=7) {
       int b=in.readUnsignedByte();
       len |= (b & 127) << shift;
       if (b < 128) break;
     }
     if (!new String(in.readNBytes(len), java.nio.charset.StandardCharsets.UTF_8).contains("26.2"))
         throw new AssertionError("status unavailable");
     out.writeByte(9);
     out.writeByte(1);
     out.writeLong(12345);
     out.flush();
     if(in.readByte()!=9 || in.readByte()!=1 || in.readLong()!=12345) throw new AssertionError("pong");
     System.out.println("DJ STATUS PASS, connected="+lan.connected());
   }
 }
 static void set(String name,Object o) throws Exception {
  var field=DoubleJoin.class.getDeclaredField(name);
  field.setAccessible(true);
  field.set(null,o);
 }
 public void runTest(ClientGameTestContext ctx) {
  try(var world=ctx.worldBuilder().create()){
   ctx.waitTicks(16);
   var mod=ctx.computeOnClient(mc->(DoubleJoin)dev.dimasik.client.DimasikClient.m_9057().m_9049().m_2801().stream().filter(x->x instanceof DoubleJoin).findFirst().orElseThrow());
   var lan=ctx.computeOnClient(mc->{
     var state=((MirrorState.Source)mc.getConnection().getConnection()).doubleJoinState();
     var session=new LanSession(InetAddress.getByName("127.0.0.1"),state,mc.player.getGameProfile(),mc.level.registryAccess());
     set("connection",mc.getConnection());set("session",session);set("world",new MirrorWorld());
     mod.m_790(true);
     return session;
   });
   checkStatus(lan);
   for (boolean vpn : new boolean[]{false,true}) {
     try { System.out.println("DJ address vpn="+vpn+" "+LanSession.address(vpn)); }
     catch (SocketException missing) { System.out.println(missing.getMessage()); }
   }
   // Pause only guest-to-host traffic long enough to cross both old timeouts (5 s and 7 s).
   var pause = new AtomicBoolean();
   var pauseDown = new AtomicBoolean();
   try (var relay = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
    Thread.ofPlatform().daemon().start(() -> {
     try (var guest = relay.accept();
          var host = new Socket("127.0.0.1", Integer.parseInt(lan.invite().split(":")[1]))) {
      Thread.ofPlatform().daemon().start(() -> {
       var down = new byte[8192];
       try {
        for (int n; (n = host.getInputStream().read(down)) >= 0;) {
         while (pauseDown.get()) Thread.sleep(5);
         guest.getOutputStream().write(down, 0, n);
        }
       } catch (IOException | InterruptedException ignored) { }
      });
      var bytes = new byte[8192];
      for (int n; (n = guest.getInputStream().read(bytes)) >= 0;) {
       while (pause.get()) Thread.sleep(25);
       host.getOutputStream().write(bytes, 0, n);
      }
     } catch (IOException | InterruptedException ignored) { }
    });
   var bot=ctx.computeOnClient(mc->HeadlessBots.connect("JoinSmoke","127.0.0.1",relay.getLocalPort()));
   try {
    ctx.waitFor(mc->lan.closed() || bot.isJoined() && bot.getPlayer()!=null && bot.getWorld().getChunkSource().getLoadedChunksCount()>0,260);
    if(lan.closed())throw new AssertionError(lan.error());
    ctx.waitTicks(12);
    checkStatus(lan);
    System.out.println("DJ chunks "+bot.getWorld().getChunkSource().getLoadedChunksCount()+" "+bot.getPlayer().position());
    ctx.runOnClient(mc->{
      if(bot.getPlayer().position().distanceTo(mc.player.position())>2)throw new AssertionError("view position");
      bot.getConnection().send(new ServerboundPlayerLoadedPacket());
      bot.getConnection().send(new ServerboundSetCarriedItemPacket(5));
    });
    ctx.waitFor(mc->lan.loaded(), 80);
    ctx.waitTicks(6);
    var start = ctx.computeOnClient(mc -> mc.player.position());
    ctx.runOnClient(mc->{
      if(mc.player.getInventory().getSelectedSlot()==5)throw new AssertionError("viewer control");
      var swap=DoubleJoin.class.getDeclaredMethod("swap");swap.setAccessible(true);swap.invoke(null);
      bot.getConnection().send(new ServerboundSetCarriedItemPacket(6));
      bot.getConnection().send(new ServerboundPlayerInputPacket(new Input(true,false,false,false,false,false,false)));
    });
    ctx.waitTicks(6);
    ctx.runOnClient(mc->{
      if(mc.player.getInventory().getSelectedSlot()!=6)throw new AssertionError("hotbar");
      if(mc.player.position().subtract(start).horizontalDistance() < 0.05)throw new AssertionError("no movement");
      if(!mc.options.keyUp.isDown())throw new AssertionError("W not held");
      DoubleJoin.reclaim();
      if(mc.options.keyUp.isDown())throw new AssertionError("W stuck");
    });
    pause.set(true);
    long deadline = System.nanoTime() + 9_000_000_000L;
    while (System.nanoTime() < deadline && !lan.closed()) {
      ctx.waitTicks(4);
      Thread.sleep(75);
    }
    if(!lan.connected() || !lan.inputStalled()) throw new AssertionError("viewer did not survive 9s pause");
    pause.set(false);
    ctx.waitFor(mc -> !lan.inputStalled() || lan.closed(), 100);
    if(!lan.connected() || !bot.isJoined()) throw new AssertionError("no recovery");
    System.out.println("DJ PASS after 9s uplink pause");
    String originalAddress = lan.invite();
    Object peer = lan.guestIdentity();
    var firstLevel = bot.getWorld();
    ctx.runOnClient(mc -> lan.pause());
    ctx.waitFor(mc -> lan.connected() && bot.isJoined() && bot.getWorld() != firstLevel && bot.getPlayer() != null, 250);
    if (lan.guestIdentity() != peer || !mod.m_776()) throw new AssertionError("peer lost on reconfiguration");
    System.out.println("DJ PASS reconfiguration");
    // A real link fills the socket buffer with chunks. The next world change must still see the guest's reply.
    for (int round = 0; round < 6; round++) {
      pauseDown.set(true);
      ctx.runOnClient(mc -> {
        var chunk = mc.level.getChunkAt(mc.player.blockPosition());
        for (int i = 0; i < 1500; i++)
          lan.send(new ClientboundLevelChunkWithLightPacket(chunk, mc.level.getChunkSource().getLightEngine(), null, null));
      });
      Thread.sleep(700);
      pauseDown.set(false);
      Thread.sleep(700);
      var before = bot.getWorld();
      long began = System.nanoTime();
      ctx.runOnClient(mc -> lan.pause());
      while (!(lan.connected() && bot.isJoined() && bot.getWorld() != before && bot.getPlayer() != null)) {
        if (lan.closed() || lan.guestIdentity() != peer || System.nanoTime() - began > 8_000_000_000L)
          throw new AssertionError("guest stuck on world change after a full buffer, round " + round + ", " + lan.status());
        ctx.waitTicks(1);
        Thread.sleep(20);
      }
      System.out.println("DJ PASS world change after full buffer " + round + " in " + (System.nanoTime() - began) / 1_000_000 + " ms");
    }
    // Slow host after a world change: reconfigure the guest, then hold back the world login past 30 s.
    ctx.runOnClient(mc -> {
        set("retryAt", System.nanoTime() + 600_000_000_000L);
        lan.pause();
        lan.bind(((MirrorState.Source)mc.getConnection().getConnection()).doubleJoinState(), mc.level.registryAccess());
    });
    long slow = System.nanoTime() + 40_000_000_000L;
    while (System.nanoTime() < slow) {
      ctx.waitTicks(4);
      Thread.sleep(150);
    }
    if (lan.closed() || lan.guestIdentity() != peer) throw new AssertionError("guest dropped while host was loading: " + lan.error());
    ctx.runOnClient(mc -> set("retryAt", 0L));
    ctx.waitFor(mc -> lan.connected() && bot.isJoined() && bot.getPlayer() != null || lan.closed(), 250);
    if (!lan.connected() || lan.guestIdentity() != peer) throw new AssertionError("no world after slow load");
    System.out.println("DJ PASS slow host after world change");
    ctx.runOnClient(mc -> {
        bot.getConnection().send(new ServerboundPlayerLoadedPacket());
    });
    ctx.waitFor(mc -> lan.loaded(), 80);
    ctx.runOnClient(mc -> {
        var swap = DoubleJoin.class.getDeclaredMethod("swap");
        swap.setAccessible(true);
        swap.invoke(null);
        if (!DoubleJoin.blockLocal()) throw new AssertionError("handoff failed");
        HeadlessBots.disconnect(bot.getName());
    });
    ctx.waitFor(mc -> lan.guestIdentity() == null && !DoubleJoin.blockLocal(), 120);
    if (lan.closed() || !mod.m_776() || !originalAddress.equals(lan.invite()))
        throw new AssertionError("port or module lost after disconnect");
    var next = ctx.computeOnClient(mc -> HeadlessBots.connect("JoinAgain","127.0.0.1",Integer.parseInt(originalAddress.split(":")[1])));
    try {
        ctx.waitFor(mc -> next.isJoined() && next.getPlayer() != null && lan.connected(), 240);
        if (DoubleJoin.blockLocal() || lan.guestIdentity() == peer) throw new AssertionError("unexpected controller");
        System.out.println("DJ PASS reconnect on same port as viewer");
    } finally {
        ctx.runOnClient(mc -> HeadlessBots.disconnect(next.getName()));
    }
   } finally {pause.set(false);ctx.runOnClient(mc->{mod.m_777();HeadlessBots.disconnect(bot.getName());});}
   }
  } catch (Exception e) {
    throw new RuntimeException(e);
  } finally {
    // Only this isolated test JVM owns these cache workers.
    ((java.util.concurrent.ExecutorService)baritone.Baritone.getExecutor()).shutdownNow();
  }
      ctx.runOnClient(mc -> {
         var title = new net.minecraft.client.gui.screens.TitleScreen();
         mc.gui.screen = title;
         title.added();
         title.init(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
      });
   }
}
